package in.skdv.skdvinbackend.service.impl;

import com.auth0.client.mgmt.ManagementApi;
import com.auth0.client.mgmt.core.ManagementException;
import com.auth0.client.mgmt.core.OAuthTokenException;
import com.auth0.client.mgmt.core.SyncPagingIterable;
import com.auth0.client.mgmt.types.ListRolesRequestParameters;
import com.auth0.client.mgmt.types.ListUsersOffsetPaginatedResponseContent;
import com.auth0.client.mgmt.types.ListUsersRequestParameters;
import com.auth0.client.mgmt.types.Role;
import com.auth0.client.mgmt.types.UserResponseSchema;
import com.auth0.client.mgmt.users.types.AssignUserRolesRequestContent;
import com.auth0.client.mgmt.users.types.DeleteUserRolesRequestContent;
import com.auth0.client.mgmt.users.types.ListUserRolesRequestParameters;
import in.skdv.skdvinbackend.exception.AuthConnectionException;
import in.skdv.skdvinbackend.model.common.user.UserListResult;
import in.skdv.skdvinbackend.model.dto.RoleDTO;
import in.skdv.skdvinbackend.model.dto.UserDTO;
import in.skdv.skdvinbackend.service.IUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class Auth0UserService implements IUserService {

    private static final String ERROR_RETRIEVING_ROLES = "Error retrieving roles from auth0";

    private final ManagementApi managementApi;

    @Override
    public UserListResult getUsers(int pageNumber, int amountPerPage) {
        UserListResult userListResult = new UserListResult();
        try {
            retrieveUsers(userListResult, pageNumber, amountPerPage);
        } catch (ManagementException | OAuthTokenException e) {
            log.error("Error retrieving users from auth0", e);
            throw new AuthConnectionException("Error retrieving users from auth0", e);
        }
        userListResult.getUsers().forEach(userDTO -> userDTO.setRoles(retrieveRoles(userDTO.getUserId())));
        return userListResult;
    }

    @Override
    public void updateUser(UserDTO user) {
        List<RoleDTO> existingRoles = retrieveRoles(user.getUserId());
        List<RoleDTO> updatedRoles = user.getRoles();

        List<String> roleIdsToRemove = findRolesToRemove(existingRoles, updatedRoles);
        List<String> roleIdsToAdd = findRolesToAdd(existingRoles, updatedRoles);

        try {
            if (!roleIdsToAdd.isEmpty()) {
                managementApi.users().roles().assign(user.getUserId(),
                        AssignUserRolesRequestContent.builder().roles(roleIdsToAdd).build());
            }
            if (!roleIdsToRemove.isEmpty()) {
                managementApi.users().roles().delete(user.getUserId(),
                        DeleteUserRolesRequestContent.builder().roles(roleIdsToRemove).build());
            }
        } catch (ManagementException | OAuthTokenException e) {
            log.error("Error updating roles from auth0", e);
            throw new AuthConnectionException("Error updating roles from auth0", e);
        }
    }

    @Override
    public List<RoleDTO> getRoles() {
        try {
            // first page only (Auth0 default page size), like before
            List<Role> roles = managementApi.roles().list(ListRolesRequestParameters.builder().build()).getItems();
            return toRoleDTOs(roles);
        } catch (ManagementException | OAuthTokenException e) {
            log.error(ERROR_RETRIEVING_ROLES, e);
            throw new AuthConnectionException(ERROR_RETRIEVING_ROLES, e);
        }
    }

    protected List<String> findRolesToAdd(List<RoleDTO> existingRoles, List<RoleDTO> updatedRoles) {
        List<RoleDTO> rolesToAdd = new ArrayList<>(updatedRoles);
        rolesToAdd.removeAll(existingRoles);
        return rolesToAdd.stream().map(RoleDTO::getId).toList();
    }

    protected List<String> findRolesToRemove(List<RoleDTO> existingRoles, List<RoleDTO> updatedRoles) {
        List<RoleDTO> rolesToRemove = new ArrayList<>(existingRoles);
        rolesToRemove.removeAll(updatedRoles);
        return rolesToRemove.stream().map(RoleDTO::getId).toList();
    }

    private void retrieveUsers(UserListResult returnList, int pageNumber, int amountPerPage) {
        ListUsersRequestParameters request = ListUsersRequestParameters.builder()
                .page(pageNumber)
                .perPage(amountPerPage)
                .includeTotals(true)
                .build();
        // getItems() returns only the requested page; iterating the SyncPagingIterable would fetch all pages
        SyncPagingIterable<UserResponseSchema> page = managementApi.users().list(request);

        Optional<ListUsersOffsetPaginatedResponseContent> response = page.getResponse();
        returnList.setStart(response.flatMap(ListUsersOffsetPaginatedResponseContent::getStart).orElse(0d).intValue());
        returnList.setTotal(response.flatMap(ListUsersOffsetPaginatedResponseContent::getTotal).orElse(0d).intValue());
        page.getItems().forEach(user -> {
            UserDTO userDTO = new UserDTO();
            userDTO.setUserId(user.getUserId().orElse(null));
            userDTO.setEmail(user.getEmail().orElse(null));
            returnList.getUsers().add(userDTO);
        });
    }

    private List<RoleDTO> retrieveRoles(String userId) {
        try {
            List<Role> roles = managementApi.users().roles()
                    .list(userId, ListUserRolesRequestParameters.builder().build())
                    .getItems();
            return toRoleDTOs(roles);
        } catch (ManagementException | OAuthTokenException e) {
            log.error(ERROR_RETRIEVING_ROLES, e);
            throw new AuthConnectionException(ERROR_RETRIEVING_ROLES, e);
        }
    }

    private static List<RoleDTO> toRoleDTOs(List<Role> roles) {
        return roles.stream()
                .map(role -> new RoleDTO(role.getId().orElse(null), role.getName().orElse(null)))
                .toList();
    }
}
