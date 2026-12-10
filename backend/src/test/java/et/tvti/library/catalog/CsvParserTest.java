package et.tvti.library.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class CsvParserTest {

  @Test
  void parses_quotes_commas_doubled_quotes_and_line_breaks_inside_quotes() {
    String csv =
        "\uFEFFtitle,authors\r\n\"Circuits, Vol 1\",\"A \"\"B\"\" C\"\n\"Line\nBreak\",x\n";

    List<CsvParser.Row> rows = CsvParser.parse(csv);

    assertThat(rows).hasSize(3);
    assertThat(rows.get(0).values()).containsExactly("title", "authors");
    assertThat(rows.get(1).values()).containsExactly("Circuits, Vol 1", "A \"B\" C");
    assertThat(rows.get(1).line()).isEqualTo(2);
    assertThat(rows.get(2).values()).containsExactly("Line\nBreak", "x");
    assertThat(rows.get(2).line()).isEqualTo(3);
  }

  @Test
  void last_row_without_newline_and_empty_fields_are_kept() {
    assertThat(CsvParser.parse("a,,c").getFirst().values()).containsExactly("a", "", "c");
  }

  @Test
  void like_wildcards_in_search_text_are_escaped() {
    assertThat(BookSearch.escapeLike("50%_Off\\")).isEqualTo("50\\%\\_off\\\\");
  }
}
