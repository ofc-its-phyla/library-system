package et.tvti.library.catalog;

import java.util.Collection;

/** Copies of one book: total (not REMOVED) and AVAILABLE. */
public record CopyTotals(long total, long available) {

  public static final CopyTotals NONE = new CopyTotals(0, 0);

  public static CopyTotals of(Collection<BookCopy> copies) {
    long total = copies.stream().filter(c -> c.getStatus() != CopyStatus.REMOVED).count();
    long available = copies.stream().filter(c -> c.getStatus() == CopyStatus.AVAILABLE).count();
    return new CopyTotals(total, available);
  }
}
