package et.tvti.library.catalog;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.springframework.data.jpa.domain.Specification;

/**
 * Catalog search filters. q matches title, subtitle or author name (ILIKE, which the pg_trgm GIN
 * index on title can serve) or an exact ISBN. All filters are optional and combined with AND.
 */
public record BookSearch(String q, Long categoryId, Boolean availableOnly) {

  private static final char ESCAPE = '\\';

  public Specification<Book> toSpecification() {
    return (root, query, cb) -> {
      HibernateCriteriaBuilder hcb = (HibernateCriteriaBuilder) cb;
      List<Predicate> all = new ArrayList<>();

      String text = q == null ? "" : q.trim();
      if (!text.isEmpty()) {
        String pattern = "%" + escapeLike(text) + "%";

        Subquery<Long> byAuthor = query.subquery(Long.class);
        Root<Book> b = byAuthor.from(Book.class);
        Join<Book, Author> a = b.join("authors");
        byAuthor
            .select(b.get("id"))
            .where(
                cb.equal(b.get("id"), root.get("id")), hcb.ilike(a.get("name"), pattern, ESCAPE));

        List<Predicate> any = new ArrayList<>();
        any.add(hcb.ilike(root.get("title"), pattern, ESCAPE));
        any.add(hcb.ilike(root.get("subtitle"), pattern, ESCAPE));
        any.add(cb.exists(byAuthor));
        String isbn = Isbn.digitsOnly(text);
        if (!isbn.isEmpty()) {
          any.add(cb.equal(root.get("isbn"), isbn));
        }
        all.add(cb.or(any.toArray(Predicate[]::new)));
      }

      if (categoryId != null) {
        all.add(cb.equal(root.get("category").get("id"), categoryId));
      }

      if (Boolean.TRUE.equals(availableOnly)) {
        Subquery<Long> available = query.subquery(Long.class);
        Root<BookCopy> c = available.from(BookCopy.class);
        available
            .select(c.get("id"))
            .where(
                cb.equal(c.get("book").get("id"), root.get("id")),
                cb.equal(c.get("status"), CopyStatus.AVAILABLE));
        all.add(cb.exists(available));
      }
      return cb.and(all.toArray(Predicate[]::new));
    };
  }

  /** User text is data, not a pattern: escape LIKE wildcards. */
  static String escapeLike(String s) {
    return s.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
