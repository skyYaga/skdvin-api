package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.api.model.RoleDto;
import in.skdv.skdvinbackend.api.model.UserDto;
import in.skdv.skdvinbackend.api.model.UserPageDto;
import in.skdv.skdvinbackend.model.common.user.User;
import in.skdv.skdvinbackend.model.common.user.UserListResult;
import in.skdv.skdvinbackend.model.common.user.UserRole;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.NullValueMappingStrategy;

import java.util.List;

@Mapper
public interface UserMapper {

    UserPageDto toDto(UserListResult userListResult);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<RoleDto> toDto(List<UserRole> roles);

    User toUser(UserDto userDto);
}
