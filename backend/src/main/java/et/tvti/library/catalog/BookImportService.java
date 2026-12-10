package et.tvti.library.catalog;

import et.tvti.library.audit.AuditService;
import et.tvti.library.catalog.dto.BookRequest;
import et.tvti.library.catalog.dto.CopyRequest;
import et.tvti.library.catalog.dto.ImportReport;
import et.tvti.library.catalog.dto.ImportReport.RowError;
import et.tvti.library.common.BusinessException;
import et.tvti.library.common.ErrorCode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

/**
 * Bulk import of the books already on the shelves (CLAUDE.md section 11: 5 MB max, every row
 * validated, per-row error report). Each row is its own transaction: good rows are saved, bad rows
 * are reported and skipped.
 *
 * <p>Columns (header row required, any order, case-insensitive): title (required), subtitle, isbn,
 * authors (separated by ;), category (must already exist), publisher, publish_year, edition,
 * language, shelf_location, barcodes (separated by ;, one copy per barcode).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookImportService {

  static final long MAX_BYTES = 5L * 1024 * 1024;
  static final List<String> COLUMNS =
      List.of(
          "title",
          "subtitle",
          "isbn",
          "authors",
          "category",
          "publisher",
          "publish_year",
          "edition",
          "language",
          "shelf_location",
          "barcodes");

  private final BookService bookService;
  private final CopyService copyService;
  private final BookRepository books;
  private final BookCopyRepository copies;
  private final CategoryRepository categories;
  private final Validator validator;
  private final PlatformTransactionManager txManager;
  private final AuditService audit;

  public ImportReport importCsv(MultipartFile file) {
    List<CsvParser.Row> rows = CsvParser.parse(read(file));
    if (rows.isEmpty()) {
      throw invalid("The file is empty.");
    }
    Map<String, Integer> header = header(rows.getFirst().values());

    TransactionTemplate tx = new TransactionTemplate(txManager);
    List<RowError> errors = new ArrayList<>();
    Set<String> isbnsInFile = new HashSet<>();
    Set<String> barcodesInFile = new HashSet<>();
    int total = 0;
    int imported = 0;

    for (CsvParser.Row row : rows.subList(1, rows.size())) {
      if (row.values().stream().allMatch(String::isBlank)) {
        continue;
      }
      total++;
      Map<String, String> v = values(header, row.values());
      try {
        ParsedRow parsed = validate(v, isbnsInFile, barcodesInFile);
        tx.executeWithoutResult(status -> {
          Long bookId = bookService.create(parsed.book()).id();
          for (String barcode : parsed.barcodes()) {
            copyService.add(bookId, new CopyRequest(barcode, null, null, null));
          }
        });
        imported++;
      } catch (BusinessException e) {
        errors.add(new RowError(row.line(), e.getMessage()));
      } catch (DataIntegrityViolationException e) {
        errors.add(new RowError(row.line(), "Duplicate ISBN or barcode."));
      }
    }

    ImportReport report = new ImportReport(total, imported, errors.size(), errors);
    tx.executeWithoutResult(s ->
        audit.record(
            "BOOKS_IMPORTED",
            "books",
            null,
            Map.of(
                "file",
                String.valueOf(file.getOriginalFilename()),
                "rows",
                report.totalRows(),
                "imported",
                report.imported(),
                "failed",
                report.failed())));
    log.info("CSV import: {} rows, {} imported, {} failed", total, imported, errors.size());
    return report;
  }

  private record ParsedRow(BookRequest book, List<String> barcodes) {}

  private ParsedRow validate(
      Map<String, String> v, Set<String> isbnsInFile, Set<String> barcodesInFile) {
    List<String> problems = new ArrayList<>();

    String isbn = null;
    try {
      isbn = Isbn.normalise(v.get("isbn"));
      if (isbn != null && (books.existsByIsbn(isbn) || !isbnsInFile.add(isbn))) {
        throw new BusinessException(ErrorCode.DUPLICATE_ISBN, "Duplicate ISBN " + isbn + ".");
      }
    } catch (BusinessException e) {
      problems.add(e.getMessage());
    }

    Integer year = null;
    String yearText = v.get("publish_year");
    if (yearText != null && !yearText.isBlank()) {
      try {
        year = Integer.valueOf(yearText.trim());
      } catch (NumberFormatException e) {
        problems.add("publish_year must be a number.");
      }
    }

    Long categoryId = null;
    String categoryName = v.get("category");
    if (categoryName != null && !categoryName.isBlank()) {
      categoryId =
          categories.findByNameIgnoreCase(categoryName.trim()).map(Category::getId).orElse(null);
      if (categoryId == null) {
        problems.add("Unknown category \"" + categoryName.trim() + "\".");
      }
    }

    List<String> barcodes = split(v.get("barcodes"));
    for (String barcode : barcodes) {
      if (barcode.length() > 40) {
        problems.add("Barcode " + barcode + " is longer than 40 characters.");
      } else if (copies.existsByBarcode(barcode) || !barcodesInFile.add(barcode)) {
        problems.add("Duplicate barcode " + barcode + ".");
      }
    }

    BookRequest request =
        new BookRequest(
            isbn,
            v.get("title"),
            v.get("subtitle"),
            v.get("publisher"),
            year,
            v.get("edition"),
            v.get("language"),
            categoryId,
            v.get("shelf_location"),
            null,
            null,
            split(v.get("authors")));
    for (ConstraintViolation<BookRequest> violation : validator.validate(request)) {
      problems.add(violation.getPropertyPath() + " " + violation.getMessage() + ".");
    }

    if (!problems.isEmpty()) {
      throw invalid(problems.stream().sorted().collect(Collectors.joining(" ")));
    }
    return new ParsedRow(request, barcodes);
  }

  private static String read(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw invalid("Choose a CSV file to import.");
    }
    if (file.getSize() > MAX_BYTES) {
      throw invalid("The file is larger than 5 MB.");
    }
    try {
      return StandardCharsets.UTF_8
          .newDecoder()
          .onMalformedInput(CodingErrorAction.REPORT)
          .decode(ByteBuffer.wrap(file.getBytes()))
          .toString();
    } catch (CharacterCodingException e) {
      throw invalid("The file must be saved as UTF-8 CSV.");
    } catch (IOException e) {
      throw invalid("The file could not be read.");
    }
  }

  private static Map<String, Integer> header(List<String> names) {
    Map<String, Integer> index = new HashMap<>();
    for (int i = 0; i < names.size(); i++) {
      String name = names.get(i).trim().toLowerCase(Locale.ROOT).replace(' ', '_');
      if (COLUMNS.contains(name)) {
        index.putIfAbsent(name, i);
      }
    }
    if (!index.containsKey("title")) {
      throw invalid("The first row must be a header with at least a \"title\" column.");
    }
    return index;
  }

  private static Map<String, String> values(Map<String, Integer> header, List<String> cells) {
    Map<String, String> v = new HashMap<>();
    header.forEach((name, i) -> v.put(name, i < cells.size() ? cells.get(i).trim() : null));
    return v;
  }

  private static List<String> split(String s) {
    if (s == null || s.isBlank()) {
      return List.of();
    }
    return Arrays.stream(s.split(";")).map(String::trim).filter(x -> !x.isEmpty()).toList();
  }

  private static BusinessException invalid(String message) {
    return new BusinessException(ErrorCode.VALIDATION_FAILED, message);
  }
}
