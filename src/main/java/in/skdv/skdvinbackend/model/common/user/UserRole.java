package in.skdv.skdvinbackend.model.common.user;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** An Auth0 role. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserRole {
    private String id;
    private String name;
}
