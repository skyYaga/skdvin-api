package in.skdv.skdvinbackend;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;

/**
 * Validates every MockMvc response against the OpenAPI spec, the golden record of the API
 * (see {@link OpenApiResponseValidator}). Imported by {@link AbstractSkdvinTest}.
 */
@TestConfiguration(proxyBeanMethods = false)
public class OpenApiValidationConfig {

    @Bean
    MockMvcBuilderCustomizer openApiResponseValidation() {
        return builder -> builder.alwaysExpect(OpenApiResponseValidator.INSTANCE);
    }
}
