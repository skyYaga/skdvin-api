package in.skdv.skdvinbackend;

import in.skdv.skdvinbackend.config.ApplicationConfig;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    @Test
    void testAllowedOriginsAreTrimmedAndTrailingSlashRemoved() {
        CorsConfiguration cors = corsConfiguration(" https://a.example.com/ , https://b.example.com,,");

        assertEquals(List.of("https://a.example.com", "https://b.example.com"), cors.getAllowedOrigins());
        assertNull(cors.getAllowedOriginPatterns());
        assertNull(cors.checkOrigin("https://mail.example.com"));
    }

    @Test
    void testBlankAllowedOriginsFallBackToBaseurl() {
        CorsConfiguration cors = corsConfiguration("  ");

        assertEquals(List.of("https://mail.example.com"), cors.getAllowedOrigins());
    }

    @Test
    void testPatternEntries() {
        CorsConfiguration cors = corsConfiguration(
                "https://uat.example.com,https://*-skdvin-webapp-uat.andreas-mueller-384.workers.dev");

        assertEquals(List.of("https://uat.example.com"), cors.getAllowedOrigins());
        assertEquals(List.of("https://*-skdvin-webapp-uat.andreas-mueller-384.workers.dev"),
                cors.getAllowedOriginPatterns());
        assertNotNull(cors.checkOrigin("https://pr-12-skdvin-webapp-uat.andreas-mueller-384.workers.dev"));
        assertNotNull(cors.checkOrigin("https://uat.example.com"));
        assertNull(cors.checkOrigin("https://evil.workers.dev"));
    }

    @Test
    void testBareWildcardIsRejected() {
        assertThrows(IllegalStateException.class, () -> corsConfiguration("*"));
        assertThrows(IllegalStateException.class, () -> corsConfiguration("https://a.example.com, *"));
    }

    @Test
    void testBareWildcardIgnoredWhenCorsDisabled() {
        ApplicationConfig config = new ApplicationConfig();
        ReflectionTestUtils.setField(config, "corsEnabled", false);
        ReflectionTestUtils.setField(config, "allowedOrigins", "*");

        assertDoesNotThrow(config::corsConfigurationSource);
    }

    private static CorsConfiguration corsConfiguration(String allowedOrigins) {
        ApplicationConfig config = new ApplicationConfig();
        ReflectionTestUtils.setField(config, "corsEnabled", true);
        ReflectionTestUtils.setField(config, "corsUrl", "https://mail.example.com");
        ReflectionTestUtils.setField(config, "allowedOrigins", allowedOrigins);
        UrlBasedCorsConfigurationSource source = (UrlBasedCorsConfigurationSource) config.corsConfigurationSource();
        return source.getCorsConfigurations().get("/**");
    }
}
