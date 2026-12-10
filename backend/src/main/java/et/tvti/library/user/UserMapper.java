package et.tvti.library.user;

import et.tvti.library.user.dto.UserResponse;
import org.mapstruct.Mapper;

@Mapper
public interface UserMapper {

  UserResponse toResponse(User user);
}
