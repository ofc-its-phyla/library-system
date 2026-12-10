package et.tvti.library.catalog;

import et.tvti.library.catalog.dto.CategoryResponse;
import et.tvti.library.catalog.dto.PublicBookResponse;
import et.tvti.library.common.PageResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only catalog for guests (no login). Never exposes barcodes or prices. */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicCatalogController {

  private final BookService bookService;

  @GetMapping("/books")
  public PageResponse<PublicBookResponse> search(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) Long categoryId,
      @RequestParam(required = false) Boolean available,
      @PageableDefault(size = 20, sort = "title", direction = Sort.Direction.ASC)
          Pageable pageable) {
    return bookService.publicSearch(new BookSearch(q, categoryId, available), pageable);
  }

  @GetMapping("/books/{id}")
  public PublicBookResponse get(@PathVariable Long id) {
    return bookService.getPublic(id);
  }

  @GetMapping("/categories")
  public List<CategoryResponse> categories() {
    return bookService.categories();
  }
}
