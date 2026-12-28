package in.skdv.skdvinbackend.config;

import com.auth0.client.mgmt.ManagementApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Auth0Config {

    /**
     * Management API base URL, defaults to https://{domain}/api/v2. The OAuth token endpoint is derived from it
     * (same host, /oauth/token).
     */
    @Value("${auth0.management.url}")
    private String url;

    @Value("${auth0.management.client-id}")
    private String clientId;

    @Value("${auth0.management.client-secret}")
    private String clientSecret;

    @Value("${auth0.management.audience}")
    private String audience;

    @Value("${auth0.management.timeout-seconds:10}")
    private int timeoutSeconds;

    /**
     * Uses the client credentials flow: the SDK fetches the Management API token on first use, caches it and
     * renews it before it expires.
     */
    @Bean
    public ManagementApi managementApi() {
        return ManagementApi.builder()
                .url(url)
                .clientCredentials(clientId, clientSecret)
                .audience(audience)
                .timeout(timeoutSeconds)
                .build();
    }
}
