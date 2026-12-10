package et.tvti.library.catalog;

import et.tvti.library.catalog.dto.BookRequest;
import et.tvti.library.catalog.dto.BookResponse;
import et.tvti.library.catalog.dto.BookSummaryResponse;
import et.tvti.library.catalog.dto.CopyRequest;
import et.tvti.library.catalog.dto.CopyResponse;
import et.tvti.library.catalog.dto.ImportReport;
import et.tvti.library.common.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

  private final BookService bookService;
  private final CopyService copyService;
  private final BookImportService importService;

  @GetMapping
  @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
  public PageResponse<BookSummaryResponse> search(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) Long categoryId,
      @RequestParam(required = false) Boolean available,
      @PageableDefault(size = 20, sort = "title", direction = Sort.Direction.ASC)
          Pageable pageable) {
    return bookService.search(new BookSearch(q, categoryId, available), pageable);
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
  public BookResponse get(@PathVariable Long id) {
    return bookService.get(id);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
  public BookResponse create(@Valid @RequestBody BookRequest request) {
    return bookService.create(request);
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
  public BookResponse update(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
    return bookService.update(id, request);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("hasRole('ADMIN')")
  public void delete(@PathVariable Long id) {
    bookService.delete(id);
  }

  @PostMapping("/{id}/copies")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
  public CopyResponse addCopy(@PathVariable Long id, @Valid @RequestBody CopyRequest request) {
    return copyService.add(id, request);
  }

  @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
  public ImportReport importCsv(@RequestPart("file") MultipartFile file) {
    return importService.importCsv(file);
  }
}
