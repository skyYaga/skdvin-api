package in.skdv.skdvinbackend.service;

import in.skdv.skdvinbackend.model.common.user.UserListResult;
import in.skdv.skdvinbackend.model.common.user.User;
import in.skdv.skdvinbackend.model.common.user.UserRole;

import java.util.List;

public interface IUserService {
    UserListResult getUsers(int pageNumber, int amountPerPage);

    void updateUser(User user);

    List<UserRole> getRoles();
}
