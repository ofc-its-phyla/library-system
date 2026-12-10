package et.tvti.library.user;

import et.tvti.library.common.PageResponse;
import et.tvti.library.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** User management (ADMIN only). Create / edit / reset-password come in Phase 1. */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;

  @GetMapping
  @PreAuthorize("hasRole('ADMIN')")
  public PageResponse<UserResponse> list(
      @PageableDefault(size = 20, sort = "fullName", direction = Sort.Direction.ASC)
          Pageable pageable) {
    return userService.list(pageable);
  }
}
