package et.tvti.library.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import et.tvti.library.support.TestSupportConfig;
import et.tvti.library.support.TestTokens;
import et.tvti.library.user.Role;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Catalog rules and role checks against real embedded PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestSupportConfig.class)
class CatalogIntegrationTest {

  @Autowired MockMvc mvc;
  @Autowired TestTokens tokens;
  @Autowired JdbcTemplate jdbc;

  String admin;
  String librarian;

  /** Unique per test so tests never clash on ISBN, barcode or title. */
  String tag;

  @BeforeEach
  void setUp() {
    admin = tokens.bearer(Role.ADMIN);
    librarian = tokens.bearer(Role.LIBRARIAN);
    tag = UUID.randomUUID().toString().substring(0, 8);
    jdbc.update("INSERT INTO categories (name) VALUES ('Test ICT') ON CONFLICT (name) DO NOTHING");
  }

  // ---------------------------------------------------------------- helpers

  static String randomIsbn13() {
    StringBuilder sb = new StringBuilder("979");
    for (int i = 0; i < 10; i++) {
      sb.append(ThreadLocalRandom.current().nextInt(10));
    }
    return sb.toString();
  }

  Long categoryId() {
    return jdbc.queryForObject("SELECT id FROM categories WHERE name = 'Test ICT'", Long.class);
  }

  String bookJson(String title, String isbn, String... authors) {
    String authorList = authors.length == 0 ? "[]" : "[\"" + String.join("\",\"", authors) + "\"]";
    return """
    {"title":"%s","isbn":%s,"authors":%s,"categoryId":%d,"publishYear":2020,"shelfLocation":"B-03"}
    """
        .formatted(title, isbn == null ? "null" : "\"" + isbn + "\"", authorList, categoryId());
  }

  ResultActions createBook(String token, String json) throws Exception {
    return mvc.perform(
        post("/api/books")
            .header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json));
  }

  long createBookId(String title, String isbn, String... authors) throws Exception {
    String body =
        createBook(librarian, bookJson(title, isbn, authors))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return ((Number) JsonPath.read(body, "$.id")).longValue();
  }

  ResultActions addCopy(long bookId, String barcode) throws Exception {
    return mvc.perform(
        post("/api/books/" + bookId + "/copies")
            .header("Authorization", librarian)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                "{\"barcode\":\"" + barcode + "\",\"condition\":\"NEW\",\"priceEtb\":450.50}"));
  }

  long addCopyId(long bookId, String barcode) throws Exception {
    String body =
        addCopy(bookId, barcode)
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return ((Number) JsonPath.read(body, "$.id")).longValue();
  }

  ResultActions setStatus(long copyId, String status) throws Exception {
    return mvc.perform(
        patch("/api/copies/" + copyId + "/status")
            .header("Authorization", librarian)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"status\":\"" + status + "\",\"reason\":\"test\"}"));
  }

  // ---------------------------------------------------------------- create / edit

  @Test
  void librarian_creates_a_book_with_authors_and_isbn_is_normalised() throws Exception {
    createBook(
            librarian,
            bookJson("Networks " + tag, "978-0-13-468599-1", "Ada Lovelace", "ada lovelace"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.isbn").value("9780134685991"))
        .andExpect(jsonPath("$.authors.length()").value(1))
        .andExpect(jsonPath("$.category.name").value("Test ICT"))
        .andExpect(jsonPath("$.totalCopies").value(0));
  }

  @Test
  void create_fails_with_duplicate_isbn_even_when_written_differently() throws Exception {
    String isbn = randomIsbn13();
    createBookId("First " + tag, isbn);

    String hyphenated = isbn.substring(0, 3) + "-" + isbn.substring(3);
    createBook(librarian, bookJson("Second " + tag, hyphenated))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("DUPLICATE_ISBN"));
  }

  @Test
  void update_fails_when_isbn_belongs_to_another_book() throws Exception {
    String isbn = randomIsbn13();
    createBookId("Owner " + tag, isbn);
    long other = createBookId("Other " + tag, null);

    mvc.perform(
            put("/api/books/" + other)
                .header("Authorization", librarian)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("Other " + tag, isbn)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("DUPLICATE_ISBN"));
  }

  @Test
  void create_fails_validation_without_a_title_or_with_a_bad_isbn() throws Exception {
    createBook(librarian, "{\"title\":\"\"}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    createBook(librarian, bookJson("Bad ISBN " + tag, "12345"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void cover_url_must_be_http() throws Exception {
    createBook(librarian, "{\"title\":\"X " + tag + "\",\"coverUrl\":\"javascript:alert(1)\"}")
        .andExpect(status().isBadRequest());
  }

  // ---------------------------------------------------------------- copies

  @Test
  void add_copy_fails_with_duplicate_barcode() throws Exception {
    long book = createBookId("Copies " + tag, null);
    addCopyId(book, "BC-" + tag);

    addCopy(book, "BC-" + tag)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("DUPLICATE_BARCODE"));
  }

  @Test
  void copy_status_can_be_set_to_lost_and_back_but_never_to_borrowed() throws Exception {
    long copy = addCopyId(createBookId("Status " + tag, null), "ST-" + tag);

    setStatus(copy, "LOST")
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("LOST"));
    setStatus(copy, "AVAILABLE").andExpect(status().isOk());
    setStatus(copy, "BORROWED")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

    Integer audits =
        jdbc.queryForObject(
            "SELECT count(*) FROM audit_logs WHERE action = 'COPY_STATUS_CHANGED' AND entity_id = ?",
            Integer.class,
            copy);
    assertThat(audits).isEqualTo(2);
  }

  @Test
  void a_copy_on_loan_cannot_have_its_status_changed_by_hand() throws Exception {
    long copy = addCopyId(createBookId("On loan " + tag, null), "OL-" + tag);
    jdbc.update("UPDATE book_copies SET status = 'BORROWED' WHERE id = ?", copy);

    setStatus(copy, "LOST")
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("COPY_NOT_AVAILABLE"));
  }

  // ---------------------------------------------------------------- delete

  @Test
  void librarian_cannot_delete_a_book() throws Exception {
    long book = createBookId("No delete " + tag, null);

    mvc.perform(delete("/api/books/" + book).header("Authorization", librarian))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value("FORBIDDEN"));
  }

  @Test
  void admin_deletes_a_book_without_history_and_its_copies_go_too() throws Exception {
    long book = createBookId("Delete me " + tag, null);
    long copy = addCopyId(book, "DEL-" + tag);

    mvc.perform(delete("/api/books/" + book).header("Authorization", admin))
        .andExpect(status().isNoContent());

    mvc.perform(get("/api/books/" + book).header("Authorization", admin))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM book_copies WHERE id = ?", Integer.class, copy))
        .isZero();
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM audit_logs WHERE action = 'BOOK_DELETED' AND entity_id = ?",
                Integer.class,
                book))
        .isEqualTo(1);
  }

  @Test
  void delete_is_refused_when_the_book_has_loan_history() throws Exception {
    long book = createBookId("Has history " + tag, null);
    long copy = addCopyId(book, "HIS-" + tag);
    Long member =
        jdbc.queryForObject(
            "INSERT INTO members (member_code, full_name, member_type, max_loans, valid_until)"
                + " VALUES (?, 'M', 'TRAINEE', 3, DATE '2030-01-01') RETURNING id",
            Long.class,
            "M-" + tag);
    Long user = jdbc.queryForObject("SELECT id FROM users LIMIT 1", Long.class);
    jdbc.update(
        "INSERT INTO loans (copy_id, member_id, issued_by, issued_at, due_at, returned_at, status)"
            + " VALUES (?, ?, ?, now() - interval '10 days', now() - interval '3 days',"
            + " now() - interval '4 days', 'RETURNED')",
        copy,
        member,
        user);

    mvc.perform(delete("/api/books/" + book).header("Authorization", admin))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("BOOK_HAS_HISTORY"));
  }

  // ---------------------------------------------------------------- roles

  @Test
  void anonymous_cannot_use_staff_catalog_endpoints() throws Exception {
    mvc.perform(get("/api/books")).andExpect(status().isUnauthorized());
    createBook("", bookJson("Anon " + tag, null)).andExpect(status().isUnauthorized());
  }

  // ---------------------------------------------------------------- search

  @Test
  void public_search_finds_by_title_fragment_author_and_isbn_without_login() throws Exception {
    String isbn = randomIsbn13();
    createBookId("Zebra Welding Atlas " + tag, isbn, "Yohannes Searchable" + tag);

    for (String q : new String[] {"welding atlas " + tag, "searchable" + tag, isbn}) {
      mvc.perform(get("/api/public/books").param("q", q))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.totalElements").value(1))
          .andExpect(jsonPath("$.content[0].title").value("Zebra Welding Atlas " + tag));
    }
  }

  @Test
  void public_book_detail_shows_counts_but_no_barcodes_or_prices() throws Exception {
    long book = createBookId("Public detail " + tag, null);
    addCopyId(book, "PUB-" + tag);

    mvc.perform(get("/api/public/books/" + book))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalCopies").value(1))
        .andExpect(jsonPath("$.availableCopies").value(1))
        .andExpect(jsonPath("$.copies").doesNotExist())
        .andExpect(jsonPath("$.barcode").doesNotExist());
  }

  @Test
  void available_only_hides_books_with_no_available_copy() throws Exception {
    long lostBook = createBookId("Avail " + tag + " lost", null);
    long copy = addCopyId(lostBook, "AV1-" + tag);
    setStatus(copy, "LOST").andExpect(status().isOk());
    long okBook = createBookId("Avail " + tag + " ok", null);
    addCopyId(okBook, "AV2-" + tag);

    mvc.perform(get("/api/public/books").param("q", "Avail " + tag).param("available", "true"))
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].title").value("Avail " + tag + " ok"));
    mvc.perform(get("/api/books").header("Authorization", librarian).param("q", "Avail " + tag))
        .andExpect(jsonPath("$.totalElements").value(2))
        .andExpect(jsonPath("$.content[0].availableCopies").value(0))
        .andExpect(jsonPath("$.content[0].totalCopies").value(1));
  }

  @Test
  void search_filters_by_category_and_treats_percent_as_text() throws Exception {
    createBookId("Cat filter " + tag, null);

    mvc.perform(
            get("/api/books")
                .header("Authorization", librarian)
                .param("q", "Cat filter " + tag)
                .param("categoryId", String.valueOf(categoryId())))
        .andExpect(jsonPath("$.totalElements").value(1));
    mvc.perform(get("/api/public/books").param("q", "%"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[*].title", not(hasItem("Cat filter " + tag))));
  }

  @Test
  void unknown_sort_field_returns_validation_failed() throws Exception {
    mvc.perform(get("/api/public/books").param("sort", "nope,asc"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  @Test
  void public_categories_are_listed_without_login() throws Exception {
    mvc.perform(get("/api/public/categories"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*].name", hasItem("Test ICT")));
  }

  // ---------------------------------------------------------------- CSV import

  @Test
  void csv_import_saves_good_rows_and_reports_bad_rows_by_line() throws Exception {
    String isbn = randomIsbn13();
    String csv =
        String.join(
            "\n",
            "Title,ISBN,Authors,Category,Publish Year,Barcodes",
            "\"Imported, One "
                + tag
                + "\","
                + isbn
                + ",Abebe Kebede;Sara Lee,Test ICT,2019,IMP1-"
                + tag
                + ";IMP2-"
                + tag,
            ",,,,,", // blank row: skipped, not counted
            "Missing category " + tag + ",,,No Such Category,2019,",
            "Duplicate isbn " + tag + "," + isbn + ",,,2019,",
            "Bad year " + tag + ",,,,nineteen,",
            ",,Someone,Test ICT,2019,",
            "Dup barcode " + tag + ",,,,2019,IMP1-" + tag);

    mvc.perform(
            multipart("/api/books/import")
                .file(
                    new MockMultipartFile(
                        "file", "books.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                .header("Authorization", librarian))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalRows").value(6))
        .andExpect(jsonPath("$.imported").value(1))
        .andExpect(jsonPath("$.failed").value(5))
        .andExpect(jsonPath("$.errors[0].row").value(4))
        .andExpect(jsonPath("$.errors[0].message").value("Unknown category \"No Such Category\"."))
        .andExpect(jsonPath("$.errors[1].row").value(5))
        .andExpect(jsonPath("$.errors[2].row").value(6))
        .andExpect(jsonPath("$.errors[3].row").value(7))
        .andExpect(jsonPath("$.errors[4].row").value(8));

    mvc.perform(
            get("/api/books").header("Authorization", librarian).param("q", "Imported, One " + tag))
        .andExpect(jsonPath("$.content[0].totalCopies").value(2))
        .andExpect(jsonPath("$.content[0].authors.length()").value(2));
  }

  @Test
  void csv_import_rejects_a_file_over_5_mb() throws Exception {
    byte[] big = new byte[5 * 1024 * 1024 + 1];
    java.util.Arrays.fill(big, (byte) 'a');

    mvc.perform(
            multipart("/api/books/import")
                .file(new MockMultipartFile("file", "big.csv", "text/csv", big))
                .header("Authorization", librarian))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("The file is larger than 5 MB."));
  }

  @Test
  void csv_import_needs_a_title_header() throws Exception {
    mvc.perform(
            multipart("/api/books/import")
                .file(
                    new MockMultipartFile(
                        "file",
                        "x.csv",
                        "text/csv",
                        "name,isbn\nA,1".getBytes(StandardCharsets.UTF_8)))
                .header("Authorization", librarian))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }
}
