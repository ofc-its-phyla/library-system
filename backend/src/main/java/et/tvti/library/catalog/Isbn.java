package et.tvti.library.catalog;

import et.tvti.library.common.BusinessException;
import et.tvti.library.common.ErrorCode;
import java.util.Locale;

/** ISBNs are stored without hyphens or spaces so "978-99944-0-123-4" and "9789994401234" match. */
final class Isbn {

  private Isbn() {}

  /** Null for blank input; otherwise 10 or 13 characters, or VALIDATION_FAILED. */
  static String normalise(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    String s = raw.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    if (!s.matches("\\d{9}[\\dX]|\\d{13}")) {
      throw new BusinessException(
          ErrorCode.VALIDATION_FAILED, "ISBN must have 10 or 13 digits (hyphens are allowed).");
    }
    return s;
  }

  /** Search helper: the text as an ISBN if it looks like one, else "". */
  static String digitsOnly(String text) {
    String s = text.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    return s.matches("\\d{9}[\\dX]|\\d{13}") ? s : "";
  }
}
