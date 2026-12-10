package et.tvti.library.user.dto;

import et.tvti.library.user.Role;
import java.time.Instant;

public record UserResponse(
    Long id, String fullName, String email, Role role, boolean active, Instant lastLoginAt) {}
