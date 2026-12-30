package in.skdv.skdvinbackend.model.common.user;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** An Auth0 user with its roles, as the user service reads and updates it. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    private String userId;
    private String email;
    private List<UserRole> roles;
}
