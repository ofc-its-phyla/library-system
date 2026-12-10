package et.tvti.library.catalog;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorRepository extends JpaRepository<Author, Long> {

  Optional<Author> findFirstByNameIgnoreCase(String name);
}
