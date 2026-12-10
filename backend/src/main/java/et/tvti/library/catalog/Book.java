package et.tvti.library.catalog;

import et.tvti.library.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One title. Physical copies are BookCopy rows. */
@Entity
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
public class Book extends BaseEntity {

  /** Normalised: digits (and a final X) only. NULL for old books without one. */
  @Column(unique = true, length = 20)
  private String isbn;

  @Column(nullable = false)
  private String title;

  private String subtitle;

  @Column(length = 120)
  private String publisher;

  @Column(name = "publish_year")
  private Short publishYear;

  @Column(length = 30)
  private String edition;

  @Column(length = 30)
  private String language;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "category_id")
  private Category category;

  @Column(name = "shelf_location", length = 30)
  private String shelfLocation;

  @Column(columnDefinition = "text")
  private String description;

  @Column(name = "cover_url")
  private String coverUrl;

  @ManyToMany
  @JoinTable(
      name = "book_authors",
      joinColumns = @JoinColumn(name = "book_id"),
      inverseJoinColumns = @JoinColumn(name = "author_id"))
  @OrderBy("name")
  private Set<Author> authors = new LinkedHashSet<>();
}
