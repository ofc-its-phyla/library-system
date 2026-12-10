package et.tvti.library.catalog;

import et.tvti.library.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One physical book on the shelf, identified by its barcode sticker. */
@Entity
@Table(name = "book_copies")
@Getter
@Setter
@NoArgsConstructor
public class BookCopy extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "book_id", nullable = false)
  private Book book;

  @Column(nullable = false, unique = true, length = 40)
  private String barcode;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private CopyStatus status = CopyStatus.AVAILABLE;

  @Enumerated(EnumType.STRING)
  @Column(name = "condition", nullable = false, length = 20)
  private CopyCondition condition = CopyCondition.GOOD;

  @Column(name = "acquired_on")
  private LocalDate acquiredOn;

  /** ETB, used for the lost-book fee. Never float/double for money. */
  @Column(name = "price_etb", precision = 10, scale = 2)
  private BigDecimal priceEtb;
}
