package et.tvti.library.config;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Starts a real PostgreSQL (embedded binaries) for the dev profile and tests, so no Docker or local
 * PostgreSQL install is needed. Never active in prod: prod uses spring.datasource.* (DB_URL).
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
@Profile({"dev", "test"})
public class EmbeddedPostgresConfig {

  @Bean(destroyMethod = "close")
  EmbeddedPostgres embeddedPostgres(
      @Value("${app.embedded-postgres.data-dir:}") String dataDir,
      @Value("${app.embedded-postgres.port:0}") int port)
      throws IOException {
    EmbeddedPostgres.Builder builder = EmbeddedPostgres.builder();
    if (port > 0) {
      builder.setPort(port);
    }
    if (!dataDir.isBlank()) {
      Path dir = Path.of(dataDir).toAbsolutePath();
      // Keep existing data so it survives restarts.
      builder.setDataDirectory(dir).setCleanDataDirectory(false);
      log.info("Starting embedded PostgreSQL with data in {}", dir);
    } else {
      log.info("Starting embedded PostgreSQL in a temporary folder");
    }
    return builder.start();
  }

  @Bean
  DataSource dataSource(
      EmbeddedPostgres postgres, @Value("${app.embedded-postgres.database:library}") String db)
      throws SQLException {
    if (!db.matches("[a-z_][a-z0-9_]{0,62}")) {
      throw new IllegalArgumentException("Invalid embedded database name: " + db);
    }
    try (Connection c = postgres.getPostgresDatabase().getConnection();
        PreparedStatement check =
            c.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?")) {
      check.setString(1, db);
      try (ResultSet rs = check.executeQuery()) {
        if (!rs.next()) {
          // CREATE DATABASE cannot take a bind parameter; the name is validated above.
          try (Statement st = c.createStatement()) {
            st.execute("CREATE DATABASE " + db);
          }
          log.info("Created embedded database '{}'", db);
        }
      }
    }
    return postgres.getDatabase("postgres", db);
  }
}
