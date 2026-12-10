package et.tvti.library.catalog.dto;

import et.tvti.library.catalog.CopyCondition;
import et.tvti.library.catalog.CopyStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CopyResponse(
    Long id,
    Long bookId,
    String barcode,
    CopyStatus status,
    CopyCondition condition,
    LocalDate acquiredOn,
    BigDecimal priceEtb) {}
