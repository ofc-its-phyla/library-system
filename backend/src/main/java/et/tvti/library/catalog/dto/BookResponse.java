package et.tvti.library.catalog.dto;

import java.time.Instant;
import java.util.List;

/** Full staff view of a book, with its copies. */
public record BookResponse(
    Long id,
    String isbn,
    String title,
    String subtitle,
    String publisher,
    Short publishYear,
    String edition,
    String language,
    CategoryResponse category,
    String shelfLocation,
    String description,
    String coverUrl,
    List<AuthorResponse> authors,
    List<CopyResponse> copies,
    long totalCopies,
    long availableCopies,
    Instant createdAt,
    Instant updatedAt) {}
