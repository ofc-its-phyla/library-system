package et.tvti.library.catalog.dto;

import java.util.List;

/** Result of a CSV import. Row numbers count the header as row 1, like a spreadsheet. */
public record ImportReport(int totalRows, int imported, int failed, List<RowError> errors) {

  public record RowError(int row, String message) {}
}
