package in.skdv.skdvinbackend.model.mapper;

import in.skdv.skdvinbackend.api.model.RoleDto;
import in.skdv.skdvinbackend.api.model.UserDto;
import in.skdv.skdvinbackend.api.model.UserPageDto;
import in.skdv.skdvinbackend.model.common.user.User;
import in.skdv.skdvinbackend.model.common.user.UserListResult;
import in.skdv.skdvinbackend.model.common.user.UserRole;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserMapperTest {

    private final UserMapper mapper = new UserMapperImpl();

    @Test
    void toDto_UserPage() {
        UserListResult page = new UserListResult();
        page.setStart(5);
        page.setTotal(12);
        page.setUsers(List.of(new User("auth0|1", "foo@example.com", List.of(new UserRole("rol_1", "Tandemmaster")))));

        UserPageDto dto = mapper.toDto(page);

        assertEquals(5, dto.getStart());
        assertEquals(12, dto.getTotal());
        assertEquals("auth0|1", dto.getUsers().getFirst().getUserId());
        assertEquals("foo@example.com", dto.getUsers().getFirst().getEmail());
        assertEquals("rol_1", dto.getUsers().getFirst().getRoles().getFirst().getId());
        assertEquals("Tandemmaster", dto.getUsers().getFirst().getRoles().getFirst().getName());
    }

    @Test
    void toDto_Roles() {
        List<RoleDto> roles = mapper.toDto(List.of(new UserRole("rol_1", "Admin")));
        assertEquals("Admin", roles.getFirst().getName());
        assertEquals(0, mapper.toDto((List<UserRole>) null).size());
    }

    @Test
    void toUser() {
        UserDto dto = new UserDto().userId("auth0|1").email("foo@example.com")
                .roles(List.of(new RoleDto().id("rol_1").name("Admin")));

        User user = mapper.toUser(dto);

        assertEquals(new User("auth0|1", "foo@example.com", List.of(new UserRole("rol_1", "Admin"))), user);
        assertNull(mapper.toUser(null));
    }
}
