package in.skdv.skdvinbackend.controller.api;

import in.skdv.skdvinbackend.api.UsersApi;
import in.skdv.skdvinbackend.api.model.ResultDto;
import in.skdv.skdvinbackend.api.model.RoleListResultDto;
import in.skdv.skdvinbackend.api.model.UserDto;
import in.skdv.skdvinbackend.api.model.UserPageResultDto;
import in.skdv.skdvinbackend.model.mapper.UserMapper;
import in.skdv.skdvinbackend.service.IUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class UserController implements UsersApi {

    private final IUserService userService;
    private final UserMapper userMapper;

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:users')")
    public UserPageResultDto getAllUsers(Integer page, Integer perPage) {
        log.info("Getting users page {}, perPage: {}", page, perPage);
        return new UserPageResultDto().success(true).payload(userMapper.toDto(userService.getUsers(page, perPage)));
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_update:users')")
    public ResultDto updateUser(UserDto input) {
        userService.updateUser(userMapper.toUser(input));
        return new ResultDto().success(true);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_read:users')")
    public RoleListResultDto getRoles() {
        log.info("Getting roles");
        return new RoleListResultDto().success(true).payload(userMapper.toDto(userService.getRoles()));
    }
}
