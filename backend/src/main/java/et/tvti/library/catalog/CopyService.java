package et.tvti.library.catalog;

import et.tvti.library.audit.AuditService;
import et.tvti.library.catalog.dto.CopyRequest;
import et.tvti.library.catalog.dto.CopyResponse;
import et.tvti.library.catalog.dto.CopyStatusRequest;
import et.tvti.library.common.BusinessException;
import et.tvti.library.common.ErrorCode;
import et.tvti.library.common.NotFoundException;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CopyService {

  /** Statuses staff may set by hand. BORROWED / RESERVED only come from circulation. */
  static final Set<CopyStatus> MANUAL_STATUSES =
      EnumSet.of(CopyStatus.AVAILABLE, CopyStatus.LOST, CopyStatus.DAMAGED, CopyStatus.REMOVED);

  private final BookCopyRepository copies;
  private final BookService bookService;
  private final CatalogMapper mapper;
  private final AuditService audit;

  @Transactional
  public CopyResponse add(Long bookId, CopyRequest request) {
    Book book = bookService.find(bookId);
    String barcode = request.barcode().trim();
    if (copies.existsByBarcode(barcode)) {
      throw duplicateBarcode();
    }
    BookCopy copy = new BookCopy();
    copy.setBook(book);
    copy.setBarcode(barcode);
    applyDetails(copy, request);
    copies.save(copy);
    log.info("Copy {} added to book {}", copy.getId(), bookId);
    return mapper.toResponse(copy);
  }

  @Transactional
  public CopyResponse update(Long copyId, CopyRequest request) {
    BookCopy copy = find(copyId);
    String barcode = request.barcode().trim();
    if (copies.existsByBarcodeAndIdNot(barcode, copyId)) {
      throw duplicateBarcode();
    }
    copy.setBarcode(barcode);
    applyDetails(copy, request);
    return mapper.toResponse(copy);
  }

  /** Mark LOST / DAMAGED / REMOVED, or back to AVAILABLE. A copy on loan must go through return. */
  @Transactional
  public CopyResponse changeStatus(Long copyId, CopyStatusRequest request) {
    BookCopy copy = find(copyId);
    CopyStatus from = copy.getStatus();
    CopyStatus to = request.status();
    if (!MANUAL_STATUSES.contains(to)) {
      throw new BusinessException(
          ErrorCode.VALIDATION_FAILED, "Status " + to + " is set by circulation, not by hand.");
    }
    if (from == CopyStatus.BORROWED) {
      throw new BusinessException(
          ErrorCode.COPY_NOT_AVAILABLE,
          "This copy is on loan. Return it (or mark the loan lost) first.");
    }
    if (from != to) {
      copy.setStatus(to);
      Map<String, Object> details = new HashMap<>();
      details.put("barcode", copy.getBarcode());
      details.put("from", from.name());
      details.put("to", to.name());
      if (request.reason() != null && !request.reason().isBlank()) {
        details.put("reason", request.reason().trim());
      }
      audit.record("COPY_STATUS_CHANGED", "book_copies", copyId, details);
    }
    return mapper.toResponse(copy);
  }

  private BookCopy find(Long id) {
    return copies.findById(id).orElseThrow(() -> new NotFoundException("Copy not found."));
  }

  private static void applyDetails(BookCopy copy, CopyRequest r) {
    copy.setCondition(r.condition() == null ? CopyCondition.GOOD : r.condition());
    copy.setAcquiredOn(r.acquiredOn());
    copy.setPriceEtb(r.priceEtb());
  }

  private static BusinessException duplicateBarcode() {
    return new BusinessException(
        ErrorCode.DUPLICATE_BARCODE, "A copy with this barcode already exists.");
  }
}
