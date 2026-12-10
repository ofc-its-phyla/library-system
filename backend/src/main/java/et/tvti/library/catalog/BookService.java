package et.tvti.library.catalog;

import et.tvti.library.audit.AuditService;
import et.tvti.library.catalog.dto.BookRequest;
import et.tvti.library.catalog.dto.BookResponse;
import et.tvti.library.catalog.dto.BookSummaryResponse;
import et.tvti.library.catalog.dto.CategoryResponse;
import et.tvti.library.catalog.dto.PublicBookResponse;
import et.tvti.library.common.BusinessException;
import et.tvti.library.common.ErrorCode;
import et.tvti.library.common.NotFoundException;
import et.tvti.library.common.PageResponse;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookService {

  private final BookRepository books;
  private final BookCopyRepository copies;
  private final AuthorRepository authors;
  private final CategoryRepository categories;
  private final CatalogMapper mapper;
  private final AuditService audit;

  // ------------------------------------------------------------------ reads

  @Transactional(readOnly = true)
  public PageResponse<BookSummaryResponse> search(BookSearch search, Pageable pageable) {
    Page<Book> page = books.findAll(search.toSpecification(), pageable);
    Map<Long, CopyTotals> totals = totalsFor(page.getContent());
    return PageResponse.of(
        page, b -> mapper.toSummary(b, totals.getOrDefault(b.getId(), CopyTotals.NONE)));
  }

  @Transactional(readOnly = true)
  public PageResponse<PublicBookResponse> publicSearch(BookSearch search, Pageable pageable) {
    Page<Book> page = books.findAll(search.toSpecification(), pageable);
    Map<Long, CopyTotals> totals = totalsFor(page.getContent());
    return PageResponse.of(
        page, b -> mapper.toPublic(b, totals.getOrDefault(b.getId(), CopyTotals.NONE)));
  }

  @Transactional(readOnly = true)
  public BookResponse get(Long id) {
    return toResponse(find(id));
  }

  @Transactional(readOnly = true)
  public PublicBookResponse getPublic(Long id) {
    Book book = find(id);
    return mapper.toPublic(book, CopyTotals.of(copies.findByBookIdOrderByBarcodeAsc(id)));
  }

  @Transactional(readOnly = true)
  public List<CategoryResponse> categories() {
    return categories.findAllByOrderByNameAsc().stream().map(mapper::toResponse).toList();
  }

  // ------------------------------------------------------------------ writes

  @Transactional
  public BookResponse create(BookRequest request) {
    String isbn = Isbn.normalise(request.isbn());
    if (isbn != null && books.existsByIsbn(isbn)) {
      throw new BusinessException(
          ErrorCode.DUPLICATE_ISBN, "A book with this ISBN already exists.");
    }
    Book book = new Book();
    apply(book, request, isbn);
    books.save(book);
    log.info("Book {} created", book.getId());
    return toResponse(book);
  }

  @Transactional
  public BookResponse update(Long id, BookRequest request) {
    Book book = find(id);
    String isbn = Isbn.normalise(request.isbn());
    if (isbn != null && books.existsByIsbnAndIdNot(isbn, id)) {
      throw new BusinessException(
          ErrorCode.DUPLICATE_ISBN, "A book with this ISBN already exists.");
    }
    apply(book, request, isbn);
    return toResponse(book);
  }

  /**
   * Hard delete (ADMIN only, checked in the controller). Refused once any copy was ever lent: then
   * copies must be marked REMOVED instead, so loan history stays intact.
   */
  @Transactional
  public void delete(Long id) {
    Book book = find(id);
    if (copies.hasLoanHistory(id)) {
      throw new BusinessException(
          ErrorCode.BOOK_HAS_HISTORY,
          "This book has loan history and cannot be deleted. Mark its copies REMOVED instead.");
    }
    audit.record(
        "BOOK_DELETED",
        "books",
        id,
        Map.of("title", book.getTitle(), "isbn", String.valueOf(book.getIsbn())));
    books.delete(book); // copies and book_authors rows go with it (ON DELETE CASCADE)
    log.info("Book {} deleted", id);
  }

  // ------------------------------------------------------------------ helpers

  Book find(Long id) {
    return books.findById(id).orElseThrow(() -> new NotFoundException("Book not found."));
  }

  private BookResponse toResponse(Book book) {
    List<BookCopy> list =
        book.getId() == null ? List.of() : copies.findByBookIdOrderByBarcodeAsc(book.getId());
    return mapper.toResponse(book, list, CopyTotals.of(list));
  }

  private Map<Long, CopyTotals> totalsFor(List<Book> page) {
    if (page.isEmpty()) {
      return Map.of();
    }
    List<Long> ids = page.stream().map(Book::getId).toList();
    return copies.countByBookIds(ids, CopyStatus.REMOVED, CopyStatus.AVAILABLE).stream()
        .collect(
            Collectors.toMap(
                BookCopyRepository.CopyCounts::getBookId,
                c -> new CopyTotals(c.getTotal(), c.getAvailable())));
  }

  private void apply(Book book, BookRequest r, String isbn) {
    book.setIsbn(isbn);
    book.setTitle(r.title().trim());
    book.setSubtitle(blankToNull(r.subtitle()));
    book.setPublisher(blankToNull(r.publisher()));
    book.setPublishYear(r.publishYear() == null ? null : r.publishYear().shortValue());
    book.setEdition(blankToNull(r.edition()));
    book.setLanguage(blankToNull(r.language()));
    book.setShelfLocation(blankToNull(r.shelfLocation()));
    book.setDescription(blankToNull(r.description()));
    book.setCoverUrl(blankToNull(r.coverUrl()));
    book.setCategory(
        r.categoryId() == null
            ? null
            : categories
                .findById(r.categoryId())
                .orElseThrow(() -> new NotFoundException("Category not found.")));
    book.getAuthors().clear();
    book.getAuthors().addAll(resolveAuthors(r.authors()));
  }

  /** Finds authors by name (case-insensitive) and creates the missing ones. */
  private Set<Author> resolveAuthors(List<String> names) {
    if (names == null) {
      return Set.of();
    }
    Map<String, String> unique = new LinkedHashMap<>();
    for (String n : names) {
      String name = n.trim().replaceAll("\\s+", " ");
      unique.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
    }
    return unique.values().stream()
        .map(name ->
            authors.findFirstByNameIgnoreCase(name).orElseGet(() -> authors.save(new Author(name))))
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  static String blankToNull(String s) {
    return s == null || s.isBlank() ? null : s.trim();
  }
}
