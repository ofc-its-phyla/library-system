package et.tvti.library.catalog;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookCopyRepository extends JpaRepository<BookCopy, Long> {

  List<BookCopy> findByBookIdOrderByBarcodeAsc(Long bookId);

  boolean existsByBarcode(String barcode);

  boolean existsByBarcodeAndIdNot(String barcode, Long id);

  /** Copy totals per book for a page of results, in one query (no N+1). */
  interface CopyCounts {
    Long getBookId();

    Long getTotal();

    Long getAvailable();
  }

  @Query(
      """
      select c.book.id as bookId,
             sum(case when c.status <> :removed then 1 else 0 end) as total,
             sum(case when c.status = :available then 1 else 0 end) as available
      from BookCopy c
      where c.book.id in :bookIds
      group by c.book.id
      """)
  List<CopyCounts> countByBookIds(
      @Param("bookIds") Collection<Long> bookIds,
      @Param("removed") CopyStatus removed,
      @Param("available") CopyStatus available);

  /** True if any copy of the book was ever lent (open or returned loan). */
  @Query(
      value =
          "SELECT EXISTS (SELECT 1 FROM loans l JOIN book_copies c ON c.id = l.copy_id"
              + " WHERE c.book_id = :bookId)",
      nativeQuery = true)
  boolean hasLoanHistory(@Param("bookId") Long bookId);
}
