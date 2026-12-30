package in.skdv.skdvinbackend.service.impl;

import com.auth0.client.mgmt.ManagementApi;
import com.github.tomakehurst.wiremock.client.WireMock;
import in.skdv.skdvinbackend.AbstractSkdvinTest;
import in.skdv.skdvinbackend.exception.AuthConnectionException;
import in.skdv.skdvinbackend.model.common.user.UserListResult;
import in.skdv.skdvinbackend.model.common.user.UserRole;
import in.skdv.skdvinbackend.model.common.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;


@SpringBootTest
class Auth0UserServiceTest extends AbstractSkdvinTest {

    private static final String AUTH0_ERROR = """
            {"statusCode":403,"error":"Forbidden","message":"Insufficient scope","errorCode":"insufficient_scope"}""";

    @Autowired
    private Auth0UserService auth0UserService;

    @Value("${auth0.management.url}")
    private String managementUrl;

    @BeforeEach
    void setupStubs() {
        WireMock.reset();
        initTokenStub();
    }

    @Test
    void testGetUsers() {
        // Arrange
        initUsersStub();
        initUser1Stub();
        initUser2Stub();

        // Act
        UserListResult userListResult = auth0UserService.getUsers(0, 5);
        var users = userListResult.getUsers();

        // Assert
        assertNotNull(users);
        assertEquals(0, userListResult.getStart());
        assertEquals(2, userListResult.getTotal());
        assertEquals(2, users.size());
        assertEquals("1", users.get(0).getUserId());
        assertEquals("foo@bar.com", users.get(0).getEmail());
        assertEquals(2, users.get(0).getRoles().size());
        assertEquals(new UserRole("3", "ROLE_TANDEMMASTER"), users.get(0).getRoles().get(0));
        assertEquals("2", users.get(1).getUserId());
        assertEquals("baz@bar.com", users.get(1).getEmail());
        assertEquals(1, users.get(1).getRoles().size());

        // only the requested page is fetched, with totals, using the client credentials token
        verify(1, getRequestedFor(urlPathEqualTo("/api/v2/users"))
                .withQueryParam("page", equalTo("0"))
                .withQueryParam("per_page", equalTo("5"))
                .withQueryParam("include_totals", equalTo("true"))
                .withHeader("Authorization", equalTo("Bearer foo")));
    }

    @Test
    void testGetUsers_ExceptionRetrievingRoles() {
        // Arrange
        initUsersStub();
        stubFor(get(urlPathEqualTo("/api/v2/users/1/roles"))
                .willReturn(forbidden()));

        // Act
        AuthConnectionException exception = assertThrows(AuthConnectionException.class, () -> auth0UserService.getUsers(0, 5));

        // Assert
        assertEquals("Error retrieving roles from auth0", exception.getMessage());
    }

    @Test
    void testGetUsers_ExceptionRetrievingUsers() {
        // Arrange
        stubFor(get(urlPathEqualTo("/api/v2/users"))
                .willReturn(forbidden()));

        // Act
        AuthConnectionException exception = assertThrows(AuthConnectionException.class, () -> auth0UserService.getUsers(0, 5));

        // Assert
        assertEquals("Error retrieving users from auth0", exception.getMessage());
    }

    @Test
    void testUpdateUser() {
        // Arrange: user 1 has roles 3 (TANDEMMASTER) and 4 (VIDEOFLYER)
        initUser1Stub();
        User newDTO = new User("1", "foo@example.com",
                new ArrayList<>(Arrays.asList(
                        new UserRole("3", "ROLE_TANDEMMASTER"),
                        new UserRole("2", "ROLE_MODERATOR"))
                )
        );

        // Act
        auth0UserService.updateUser(newDTO);

        // Assert
        verify(postRequestedFor(urlEqualTo("/api/v2/users/1/roles"))
                .withRequestBody(equalToJson("{\"roles\":[\"2\"]}")));
        verify(deleteRequestedFor(urlEqualTo("/api/v2/users/1/roles"))
                .withRequestBody(equalToJson("{\"roles\":[\"4\"]}")));
    }

    @Test
    void testUpdateUser_NoChanges() {
        // Arrange
        initUser1Stub();
        User newDTO = new User("1", "foo@example.com",
                new ArrayList<>(Arrays.asList(
                        new UserRole("3", "ROLE_TANDEMMASTER"),
                        new UserRole("4", "ROLE_VIDEOFLYER"))
                )
        );

        // Act
        auth0UserService.updateUser(newDTO);

        // Assert
        verify(0, postRequestedFor(urlEqualTo("/api/v2/users/1/roles")));
        verify(0, deleteRequestedFor(urlEqualTo("/api/v2/users/1/roles")));
    }


    @Test
    void testUpdateUser_ExceptionUpdatingRoles() {
        // Arrange
        initUser1Stub();
        stubFor(post(urlPathEqualTo("/api/v2/users/1/roles"))
                .willReturn(forbidden()));
        User newDTO = new User("1", "foo@example.com",
                new ArrayList<>(Arrays.asList(
                        new UserRole("2", "VIDEOFLYER"),
                        new UserRole("3", "MANIFEST"))
                )
        );

        // Act
        AuthConnectionException exception = assertThrows(AuthConnectionException.class, () -> auth0UserService.updateUser(newDTO));

        // Assert
        assertEquals("Error updating roles from auth0", exception.getMessage());
    }

    @Test
    void testFindRolesToAdd() {
        ArrayList<UserRole> updatedRoles = new ArrayList<>(Arrays.asList(
                new UserRole("1", "TANDEMMASTER"),
                new UserRole("2", "VIDEOFLYER"))
        );
        ArrayList<UserRole> currentRoles = new ArrayList<>(Collections.singletonList(new UserRole("1", "TANDEMMASTER")));

        List<String> roleIdsToAdd = auth0UserService.findRolesToAdd(currentRoles, updatedRoles);

        assertEquals(2, updatedRoles.size());
        assertEquals(1, currentRoles.size());
        assertEquals("TANDEMMASTER", currentRoles.get(0).getName());
        assertEquals(1, roleIdsToAdd.size());
        assertEquals("2", roleIdsToAdd.get(0));
    }

    @Test
    void testFindRolesToRemove() {
        ArrayList<UserRole> updatedRoles = new ArrayList<>(Collections.singletonList(new UserRole("1", "TANDEMMASTER")));
        ArrayList<UserRole> currentRoles = new ArrayList<>(Arrays.asList(
                new UserRole("1", "TANDEMMASTER"),
                new UserRole("2", "VIDEOFLYER"))
        );

        List<String> roleIdsToRemove = auth0UserService.findRolesToRemove(currentRoles, updatedRoles);

        assertEquals(1, updatedRoles.size());
        assertEquals(2, currentRoles.size());
        assertEquals("TANDEMMASTER", updatedRoles.get(0).getName());
        assertEquals(1, roleIdsToRemove.size());
        assertEquals("2", roleIdsToRemove.get(0));
    }

    @Test
    void testGetRoles() {
        // Arrange
        initRolesStub();

        // Act
        List<UserRole> roles = auth0UserService.getRoles();

        // Assert
        assertNotNull(roles);
        assertEquals(4, roles.size());
        assertEquals("1", roles.get(0).getId());
        assertEquals("ROLE_ADMIN", roles.get(0).getName());
        assertEquals("2", roles.get(1).getId());
        assertEquals("ROLE_MODERATOR", roles.get(1).getName());
    }

    @Test
    void testGetRoles_ExceptionRetrievingRoles() {
        // Arrange
        stubFor(get(urlPathEqualTo("/api/v2/roles"))
                .willReturn(forbidden()));

        // Act
        AuthConnectionException exception = assertThrows(AuthConnectionException.class, () -> auth0UserService.getRoles());

        // Assert
        assertEquals("Error retrieving roles from auth0", exception.getMessage());
    }

    @Test
    void testTokenIsRequestedWithClientCredentials() {
        // Arrange: fresh client, the shared bean may already have cached its token
        Auth0UserService service = new Auth0UserService(newManagementApi());
        initRolesStub();

        // Act
        service.getRoles();
        service.getRoles();

        // Assert: token fetched once with the configured credentials and audience, then reused
        verify(1, postRequestedFor(urlEqualTo("/oauth/token"))
                .withRequestBody(matchingJsonPath("$.grant_type", equalTo("client_credentials")))
                .withRequestBody(matchingJsonPath("$.client_id", equalTo("foo")))
                .withRequestBody(matchingJsonPath("$.client_secret", equalTo("foo")))
                .withRequestBody(matchingJsonPath("$.audience", equalTo("https://localhost/api/v2/"))));
        verify(2, getRequestedFor(urlPathEqualTo("/api/v2/roles"))
                .withHeader("Authorization", equalTo("Bearer foo")));
    }

    @Test
    void testTokenRequestFails() {
        // Arrange: fresh client, the shared bean may already have cached its token
        Auth0UserService service = new Auth0UserService(newManagementApi());
        stubFor(post(urlEqualTo("/oauth/token"))
                .willReturn(unauthorized()));
        initRolesStub();

        // Act
        AuthConnectionException exception = assertThrows(AuthConnectionException.class, service::getRoles);

        // Assert
        assertEquals("Error retrieving roles from auth0", exception.getMessage());
        verify(0, getRequestedFor(urlPathEqualTo("/api/v2/roles")));
    }

    private ManagementApi newManagementApi() {
        return ManagementApi.builder()
                .url(managementUrl)
                .clientCredentials("foo", "foo")
                .audience("https://localhost/api/v2/")
                .build();
    }

    private static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder forbidden() {
        return aResponse()
                .withStatus(403)
                .withHeader("Content-Type", "application/json")
                .withBody(AUTH0_ERROR);
    }

    private static void initTokenStub() {
        stubFor(post(urlEqualTo("/oauth/token"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("token.json")));
    }

    private static void initUser2Stub() {
        stubFor(get(urlPathEqualTo("/api/v2/users/2/roles"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("user2.json")));
    }

    private static void initUser1Stub() {
        stubFor(get(urlPathEqualTo("/api/v2/users/1/roles"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("user1.json")));
        stubFor(post(urlPathEqualTo("/api/v2/users/1/roles"))
                .willReturn(aResponse().withStatus(204)));
        stubFor(delete(urlPathEqualTo("/api/v2/users/1/roles"))
                .willReturn(aResponse().withStatus(204)));
    }

    private static void initRolesStub() {
        stubFor(get(urlPathEqualTo("/api/v2/roles"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("roles.json")));
    }

    private static void initUsersStub() {
        stubFor(get(urlPathEqualTo("/api/v2/users"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("users.json")));
    }
}
