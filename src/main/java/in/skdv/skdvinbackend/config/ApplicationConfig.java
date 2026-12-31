package in.skdv.skdvinbackend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.time.Duration;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Configuration
public class ApplicationConfig {

    @Value("${skdvin.cors.enabled:false}")
    private boolean corsEnabled;

    @Value("${skdvin.baseurl:}")
    private String corsUrl;

    @Value("${skdvin.cors.allowed-origins:}")
    private String allowedOrigins;

    @Value("${skdvin.timezone}")
    private String timezone;

    @Bean
    public ZoneId zoneId() {
        return ZoneId.of(timezone);
    }

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        resolver.setDefaultLocale(Locale.GERMANY);
        return resolver;
    }

    @Bean
    public MessageSource messageSource() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("i18n/messages");
        messageSource.setDefaultEncoding("ISO-8859-1");
        return messageSource;
    }

    /**
     * Picked up by Spring Security ({@code http.cors(withDefaults())}), so that CORS headers are
     * also present on responses produced by the security filter chain, e.g. 401.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        if (corsEnabled) {
            CorsConfiguration config = new CorsConfiguration();
            List<String> origins = parseOrigins(
                    allowedOrigins == null || allowedOrigins.isBlank() ? corsUrl : allowedOrigins);
            config.setAllowedOrigins(origins.stream().filter(o -> !o.contains("*")).toList());
            List<String> patterns = origins.stream().filter(o -> o.contains("*")).toList();
            if (!patterns.isEmpty()) {
                config.setAllowedOriginPatterns(patterns);
            }
            config.setAllowedMethods(List.of(
                    HttpMethod.GET.name(),
                    HttpMethod.POST.name(),
                    HttpMethod.PUT.name(),
                    HttpMethod.PATCH.name(),
                    HttpMethod.DELETE.name()
            ));
            // same defaults as CorsRegistry: all request headers, max age 30 min
            config.setAllowedHeaders(List.of(CorsConfiguration.ALL));
            config.setMaxAge(Duration.ofMinutes(30));
            source.registerCorsConfiguration("/**", config);
        }
        return source;
    }

    /**
     * Splits a comma-separated origin list: entries are trimmed, empty ones dropped and a trailing
     * {@code /} removed, because browsers send the origin without one. A bare {@code *} is rejected.
     */
    private static List<String> parseOrigins(String value) {
        if (value == null) {
            return List.of();
        }
        List<String> origins = Arrays.stream(value.split(","))
                .map(String::trim)
                .map(o -> o.endsWith("/") ? o.substring(0, o.length() - 1) : o)
                .filter(o -> !o.isEmpty())
                .toList();
        if (origins.contains(CorsConfiguration.ALL)) {
            throw new IllegalStateException("skdvin.cors.allowed-origins must not contain a bare '*'; "
                    + "list the origins or use a pattern such as https://*.example.com");
        }
        return origins;
    }
}
