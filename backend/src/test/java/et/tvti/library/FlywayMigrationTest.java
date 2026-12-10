package et.tvti.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/** Runs all migrations on a real (embedded) PostgreSQL and checks the resulting schema. */
@SpringBootTest
@ActiveProfiles("test")
class FlywayMigrationTest {

  @Autowired JdbcTemplate jdbc;

  @Test
  void migrations_create_all_17_tables() {
    List<String> tables =
        jdbc.queryForList(
            "SELECT table_name FROM information_schema.tables"
                + " WHERE table_schema = 'public' AND table_type = 'BASE TABLE'"
                + " AND table_name <> 'flyway_schema_history' ORDER BY table_name",
            String.class);

    assertThat(tables)
        .containsExactlyInAnyOrder(
            "users",
            "members",
            "categories",
            "authors",
            "books",
            "book_authors",
            "book_copies",
            "loans",
            "reservations",
            "fines",
            "zones",
            "devices",
            "door_events",
            "zone_snapshots",
            "occupancy_hourly",
            "settings",
            "audit_logs");
  }

  @Test
  void pg_trgm_extension_and_title_index_exist() {
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM pg_extension WHERE extname = 'pg_trgm'", Integer.class))
        .isEqualTo(1);
    assertThat(
            jdbc.queryForObject(
                "SELECT count(*) FROM pg_indexes WHERE indexname = 'idx_books_title_trgm'",
                Integer.class))
        .isEqualTo(1);
  }

  @Test
  void default_settings_are_seeded() {
    assertThat(jdbc.queryForObject("SELECT count(*) FROM settings", Integer.class)).isEqualTo(13);
    assertThat(
            jdbc.queryForObject(
                "SELECT value FROM settings WHERE key = 'max_loans_staff'", String.class))
        .isEqualTo("5");
    assertThat(
            jdbc.queryForObject(
                "SELECT value FROM settings WHERE key = 'fines_enabled'", String.class))
        .isEqualTo("false");
  }

  @Test
  void second_open_loan_for_same_copy_is_rejected() {
    Long userId =
        jdbc.queryForObject(
            "INSERT INTO users (full_name, email, password_hash, role)"
                + " VALUES ('T', 'mig-test@tvti.local', 'x', 'LIBRARIAN') RETURNING id",
            Long.class);
    Long memberId =
        jdbc.queryForObject(
            "INSERT INTO members (member_code, full_name, member_type, max_loans, valid_until)"
                + " VALUES ('MIG-1', 'M', 'TRAINEE', 3, DATE '2030-01-01') RETURNING id",
            Long.class);
    Long bookId =
        jdbc.queryForObject("INSERT INTO books (title) VALUES ('B') RETURNING id", Long.class);
    Long copyId =
        jdbc.queryForObject(
            "INSERT INTO book_copies (book_id, barcode) VALUES (?, 'MIG-BC-1') RETURNING id",
            Long.class,
            bookId);
    String insertLoan =
        "INSERT INTO loans (copy_id, member_id, issued_by, issued_at, due_at)"
            + " VALUES (?, ?, ?, now(), now() + interval '7 days')";

    jdbc.update(insertLoan, copyId, memberId, userId);

    assertThatThrownBy(() -> jdbc.update(insertLoan, copyId, memberId, userId))
        .isInstanceOf(DataIntegrityViolationException.class);
  }
}
