package et.tvti.library.catalog.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Create or edit a book. Authors are names; unknown names are created. */
public record BookRequest(
    @Size(max = 20) String isbn,
    @NotBlank @Size(max = 255) String title,
    @Size(max = 255) String subtitle,
    @Size(max = 120) String publisher,
    @Min(1400) @Max(2200) Integer publishYear,
    @Size(max = 30) String edition,
    @Size(max = 30) String language,
    Long categoryId,
    @Size(max = 30) String shelfLocation,
    @Size(max = 5000) String description,
    @Size(max = 255)
        @Pattern(regexp = "^https?://.+", message = "must start with http:// or https://")
        String coverUrl,
    @Size(max = 20) List<@NotBlank @Size(max = 120) String> authors) {}
