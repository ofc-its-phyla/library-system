package et.tvti.library.catalog;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal RFC 4180 CSV reader: commas, "quoted, fields", doubled "" quotes and line breaks inside
 * quotes. Values are only ever read as text, never executed.
 */
final class CsvParser {

  private CsvParser() {}

  /** Each record with its 1-based starting line number. */
  record Row(int line, List<String> values) {}

  static List<Row> parse(String text) {
    if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
      text = text.substring(1); // Excel adds a byte-order mark
    }
    List<Row> rows = new ArrayList<>();
    List<String> values = new ArrayList<>();
    StringBuilder field = new StringBuilder();
    boolean inQuotes = false;
    int line = 1;
    int rowStart = 1;

    for (int i = 0; i < text.length(); i++) {
      char ch = text.charAt(i);
      if (inQuotes) {
        if (ch == '"') {
          if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
            field.append('"');
            i++;
          } else {
            inQuotes = false;
          }
        } else {
          if (ch == '\n') line++;
          field.append(ch);
        }
      } else if (ch == '"' && field.isEmpty()) {
        inQuotes = true;
      } else if (ch == ',') {
        values.add(field.toString());
        field.setLength(0);
      } else if (ch == '\r' || ch == '\n') {
        if (ch == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
          i++;
        }
        values.add(field.toString());
        field.setLength(0);
        rows.add(new Row(rowStart, values));
        values = new ArrayList<>();
        line++;
        rowStart = line;
      } else {
        field.append(ch);
      }
    }
    if (!field.isEmpty() || !values.isEmpty()) {
      values.add(field.toString());
      rows.add(new Row(rowStart, values));
    }
    return rows;
  }
}
