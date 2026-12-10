package et.tvti.library.user;

import et.tvti.library.common.NotFoundException;
import et.tvti.library.common.PageResponse;
import et.tvti.library.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

  private final UserRepository users;
  private final UserMapper mapper;

  @Transactional(readOnly = true)
  public PageResponse<UserResponse> list(Pageable pageable) {
    return PageResponse.of(users.findAll(pageable), mapper::toResponse);
  }

  @Transactional(readOnly = true)
  public UserResponse get(Long id) {
    return users
        .findById(id)
        .map(mapper::toResponse)
        .orElseThrow(() -> new NotFoundException("User not found."));
  }
}
