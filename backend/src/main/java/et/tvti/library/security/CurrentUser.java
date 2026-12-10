package et.tvti.library.security;

import et.tvti.library.common.BusinessException;
import et.tvti.library.common.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Reads the logged-in user from the security context. */
public final class CurrentUser {

  private CurrentUser() {}

  public static AuthUser get() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth != null && auth.getPrincipal() instanceof AuthUser user) {
      return user;
    }
    throw new BusinessException(ErrorCode.UNAUTHORIZED, "Please log in.");
  }

  /** The logged-in user's id, or null for system jobs / anonymous calls. */
  public static Long idOrNull() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    return auth != null && auth.getPrincipal() instanceof AuthUser user ? user.id() : null;
  }
}
