package et.tvti.library.audit;

import org.springframework.data.repository.Repository;

/** Only save: there is deliberately no update or delete method. */
public interface AuditLogRepository extends Repository<AuditLog, Long> {

  AuditLog save(AuditLog log);
}
