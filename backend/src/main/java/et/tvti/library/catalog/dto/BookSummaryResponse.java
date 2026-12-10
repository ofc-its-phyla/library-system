package et.tvti.library.catalog.dto;

import java.util.List;

/** One row of the staff books table. Total excludes REMOVED copies. */
public record BookSummaryResponse(
    Long id,
    String isbn,
    String title,
    String subtitle,
    List<String> authors,
    Long categoryId,
    String category,
    String shelfLocation,
    Short publishYear,
    long totalCopies,
    long availableCopies) {}
