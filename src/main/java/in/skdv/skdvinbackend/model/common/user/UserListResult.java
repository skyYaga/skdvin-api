package in.skdv.skdvinbackend.model.common.user;


import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class UserListResult {

    private List<User> users = new ArrayList<>();
    private int start;
    private int total;
}
