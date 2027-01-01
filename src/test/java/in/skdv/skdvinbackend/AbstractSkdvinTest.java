package in.skdv.skdvinbackend;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.context.annotation.Import;
import org.mockito.Mockito;
import org.mockito.stubbing.Answer;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.utility.DockerImageName;
import org.wiremock.spring.EnableWireMock;

import java.time.ZoneId;

/**
 * Abstract Base Class for tests that sets default settings.
 */
@TestPropertySource(properties = {
        "auth0.audience=https://api.skdv.example",
        "auth0.management.domain=localhost",
        "auth0.management.audience=https://localhost/api/v2/",
        // Auth0 Management API (incl. /oauth/token) is served by WireMock
        "auth0.management.url=http://localhost:${wiremock.server.port}/api/v2",
        "auth0.management.client-id=foo",
        "auth0.management.client-secret=foo",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://example.com",
        // tests call the tasks directly; background runs would race with them
        "skdvin.scheduling.enabled=false"
})
@EnableWireMock
@Import(OpenApiValidationConfig.class)
public abstract class AbstractSkdvinTest {

    protected final ZoneId zoneId = ZoneId.of("Europe/Berlin");

    @MockitoBean
    protected JwtDecoder jwtDecoder;

    /**
     * Singleton container: started once per test JVM and shared by all test classes, so that cached Spring
     * contexts keep pointing at a running MongoDB (Ryuk removes it when the JVM exits).
     */
    @ServiceConnection
    static final MongoDBContainer mongoDb = new MongoDBContainer(DockerImageName.parse("mongo:8.0")).withReplicaSet();

    static {
        mongoDb.start();
    }

    @BeforeEach
    void setupMocks() {
        Mockito.when(jwtDecoder.decode(Mockito.anyString()))
                .thenAnswer((Answer<Jwt>) invocation -> MockJwtDecoder.decode(invocation.getArgument(0)));
    }

}
