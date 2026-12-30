package in.skdv.skdvinbackend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.LiteWebJarsResourceResolver;

/**
 * Serves the Swagger UI webjar under {@code /docs/webjars/**}, so the API docs live entirely below
 * {@code /docs}, which {@link SecurityConfig} makes public. The page is {@code static/docs/swagger-ui.html};
 * it shows the static spec {@code static/docs/openapi.yaml}, the golden record of the API.
 */
@Configuration
public class DocsConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/docs/webjars/**")
                .addResourceLocations("classpath:/META-INF/resources/webjars/")
                .resourceChain(true)
                .addResolver(new LiteWebJarsResourceResolver());
    }
}
