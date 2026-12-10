package et.tvti.library.security;

import et.tvti.library.user.Role;

/** The logged-in user, stored as the Spring Security principal. */
public record AuthUser(Long id, String email, Role role) {}
