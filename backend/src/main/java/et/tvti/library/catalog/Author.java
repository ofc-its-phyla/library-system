package et.tvti.library.catalog;

import et.tvti.library.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "authors")
@Getter
@Setter
@NoArgsConstructor
public class Author extends BaseEntity {

  @Column(nullable = false, length = 120)
  private String name;

  public Author(String name) {
    this.name = name;
  }
}
