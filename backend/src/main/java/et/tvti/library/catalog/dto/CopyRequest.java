package et.tvti.library.catalog.dto;

import et.tvti.library.catalog.CopyCondition;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Add or edit a copy. Status is changed separately with PATCH /copies/{id}/status. */
public record CopyRequest(
    @NotBlank @Size(max = 40) String barcode,
    CopyCondition condition,
    LocalDate acquiredOn,
    @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal priceEtb) {}
