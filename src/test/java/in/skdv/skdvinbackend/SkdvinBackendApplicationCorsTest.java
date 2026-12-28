package in.skdv.skdvinbackend;

import in.skdv.skdvinbackend.config.ApplicationConfig;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkdvinBackendApplicationCorsTest {

    @Test
    void testCorsMapping() {
        String origin = "http://localhost:8080";
        ApplicationConfig config = new ApplicationConfig();
        ReflectionTestUtils.setField(config, "corsEnabled", true);
        ReflectionTestUtils.setField(config, "corsUrl", origin);

        UrlBasedCorsConfigurationSource source = (UrlBasedCorsConfigurationSource) config.corsConfigurationSource();
        CorsConfiguration corsConfiguration = source.getCorsConfigurations().get("/**");

        assertNotNull(corsConfiguration);
        assertEquals(Collections.singletonList(origin), corsConfiguration.getAllowedOrigins());
        assertEquals(Arrays.asList(HttpMethod.GET.name(),
                        HttpMethod.POST.name(),
                        HttpMethod.PUT.name(),
                        HttpMethod.PATCH.name(),
                        HttpMethod.DELETE.name()),
                corsConfiguration.getAllowedMethods());
        assertEquals(Collections.singletonList(CorsConfiguration.ALL), corsConfiguration.getAllowedHeaders());
        assertEquals(1800L, corsConfiguration.getMaxAge());
    }

    @Test
    void testCorsDisabled() {
        ApplicationConfig config = new ApplicationConfig();
        ReflectionTestUtils.setField(config, "corsEnabled", false);

        UrlBasedCorsConfigurationSource source = (UrlBasedCorsConfigurationSource) config.corsConfigurationSource();

        assertTrue(source.getCorsConfigurations().isEmpty());
    }

}
