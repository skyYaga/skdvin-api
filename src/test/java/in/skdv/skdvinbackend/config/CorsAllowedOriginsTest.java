package in.skdv.skdvinbackend.config;

import in.skdv.skdvinbackend.AbstractSkdvinTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "skdvin.cors.enabled=true",
        "skdvin.baseurl=https://mail.example.com",
        "skdvin.cors.allowed-origins=https://a.example.com/, https://b.example.com, "
                + "https://*-skdvin-webapp-uat.sub.workers.dev"
})
@AutoConfigureMockMvc
class CorsAllowedOriginsTest extends AbstractSkdvinTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {
            "https://a.example.com", // configured with a trailing slash
            "https://b.example.com",
            "https://pr-12-skdvin-webapp-uat.sub.workers.dev"
    })
    void preflightFromConfiguredOriginIsAllowed(String origin) throws Exception {
        mockMvc.perform(options("/api/jumpday/2026-12-31")
                        .header(HttpHeaders.ORIGIN, origin)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PUT"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://c.example.com",
            "https://mail.example.com", // the baseurl: the list replaces the default
            "https://evil.workers.dev"
    })
    void preflightFromOtherOriginIsRejected(String origin) throws Exception {
        mockMvc.perform(options("/api/jumpday/2026-12-31")
                        .header(HttpHeaders.ORIGIN, origin)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PUT"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void unauthorizedResponseCarriesCorsHeaders() throws Exception {
        mockMvc.perform(get("/api/jumpday")
                        .header(HttpHeaders.ORIGIN, "https://b.example.com"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://b.example.com"));
    }
}
