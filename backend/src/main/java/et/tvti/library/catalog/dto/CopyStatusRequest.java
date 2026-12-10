package et.tvti.library.catalog.dto;

import et.tvti.library.catalog.CopyStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CopyStatusRequest(@NotNull CopyStatus status, @Size(max = 500) String reason) {}
