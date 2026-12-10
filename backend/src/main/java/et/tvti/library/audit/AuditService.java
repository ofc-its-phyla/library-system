package et.tvti.library.audit;

import et.tvti.library.security.CurrentUser;
import java.time.Clock;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Writes audit_logs rows inside the caller's transaction, so they roll back together. */
@Service
@RequiredArgsConstructor
public class AuditService {

  private final AuditLogRepository repository;
  private final JsonMapper json;
  private final Clock clock;

  @Transactional(propagation = Propagation.MANDATORY)
  public void record(String action, String entity, Long entityId, Map<String, ?> details) {
    repository.save(
        new AuditLog(
            CurrentUser.idOrNull(),
            action,
            entity,
            entityId,
            json.writeValueAsString(details),
            clock.instant()));
  }
}
