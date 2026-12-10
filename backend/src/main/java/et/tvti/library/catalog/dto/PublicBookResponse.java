package et.tvti.library.catalog.dto;

import java.util.List;

/** Public (no login) view: no barcodes, prices or internal ids of copies. */
public record PublicBookResponse(
    Long id,
    String isbn,
    String title,
    String subtitle,
    List<String> authors,
    String category,
    String publisher,
    Short publishYear,
    String edition,
    String language,
    String shelfLocation,
    String description,
    String coverUrl,
    long totalCopies,
    long availableCopies) {}
