package et.tvti.library.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Insert-only history of important actions. @Immutable: Hibernate never updates a row. */
@Entity
@Immutable
@Table(name = "audit_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditLog {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** NULL = system job. */
  @Column(name = "user_id")
  private Long userId;

  @Column(nullable = false, length = 40)
  private String action;

  @Column(length = 40)
  private String entity;

  @Column(name = "entity_id")
  private Long entityId;

  /** JSON text stored in a JSONB column. */
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(columnDefinition = "jsonb")
  private String details;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  AuditLog(
      Long userId, String action, String entity, Long entityId, String details, Instant createdAt) {
    this.userId = userId;
    this.action = action;
    this.entity = entity;
    this.entityId = entityId;
    this.details = details;
    this.createdAt = createdAt;
  }
}
