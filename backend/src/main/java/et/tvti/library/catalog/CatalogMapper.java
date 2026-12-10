package et.tvti.library.catalog;

import et.tvti.library.catalog.dto.AuthorResponse;
import et.tvti.library.catalog.dto.BookResponse;
import et.tvti.library.catalog.dto.BookSummaryResponse;
import et.tvti.library.catalog.dto.CategoryResponse;
import et.tvti.library.catalog.dto.CopyResponse;
import et.tvti.library.catalog.dto.PublicBookResponse;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface CatalogMapper {

  @Mapping(target = "parentId", source = "parent.id")
  CategoryResponse toResponse(Category category);

  AuthorResponse toResponse(Author author);

  @Mapping(target = "bookId", source = "book.id")
  CopyResponse toResponse(BookCopy copy);

  List<CopyResponse> toCopyResponses(List<BookCopy> copies);

  default List<String> authorNames(Book book) {
    return book.getAuthors().stream().map(Author::getName).toList();
  }

  default BookResponse toResponse(Book book, List<BookCopy> copies, CopyTotals totals) {
    return new BookResponse(
        book.getId(),
        book.getIsbn(),
        book.getTitle(),
        book.getSubtitle(),
        book.getPublisher(),
        book.getPublishYear(),
        book.getEdition(),
        book.getLanguage(),
        book.getCategory() == null ? null : toResponse(book.getCategory()),
        book.getShelfLocation(),
        book.getDescription(),
        book.getCoverUrl(),
        book.getAuthors().stream().map(this::toResponse).toList(),
        toCopyResponses(copies),
        totals.total(),
        totals.available(),
        book.getCreatedAt(),
        book.getUpdatedAt());
  }

  default BookSummaryResponse toSummary(Book book, CopyTotals totals) {
    Category c = book.getCategory();
    return new BookSummaryResponse(
        book.getId(),
        book.getIsbn(),
        book.getTitle(),
        book.getSubtitle(),
        authorNames(book),
        c == null ? null : c.getId(),
        c == null ? null : c.getName(),
        book.getShelfLocation(),
        book.getPublishYear(),
        totals.total(),
        totals.available());
  }

  default PublicBookResponse toPublic(Book book, CopyTotals totals) {
    return new PublicBookResponse(
        book.getId(),
        book.getIsbn(),
        book.getTitle(),
        book.getSubtitle(),
        authorNames(book),
        book.getCategory() == null ? null : book.getCategory().getName(),
        book.getPublisher(),
        book.getPublishYear(),
        book.getEdition(),
        book.getLanguage(),
        book.getShelfLocation(),
        book.getDescription(),
        book.getCoverUrl(),
        totals.total(),
        totals.available());
  }
}
