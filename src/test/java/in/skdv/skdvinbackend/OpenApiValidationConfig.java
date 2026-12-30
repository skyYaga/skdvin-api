package in.skdv.skdvinbackend;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.mockmvc.OpenApiValidationMatchers;
import com.atlassian.oai.validator.report.LevelResolver;
import com.atlassian.oai.validator.report.ValidationReport;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Validates every MockMvc response against the OpenAPI spec, the golden record of the API.
 * <p>
 * Request validation is off, because tests send invalid requests on purpose. Response validation is
 * stricter than the spec itself: every object schema gets {@code additionalProperties: false}, so a
 * field the code returns but the spec doesn't describe fails the test.
 */
@TestConfiguration(proxyBeanMethods = false)
public class OpenApiValidationConfig {

    public static final String SPEC_LOCATION = "static/docs/openapi.yaml";

    private static final OpenApiInteractionValidator VALIDATOR = createValidator();

    @Bean
    MockMvcBuilderCustomizer openApiResponseValidation() {
        return builder -> builder.alwaysExpect(OpenApiValidationMatchers.openApi().isValid(VALIDATOR));
    }

    public static OpenAPI loadStrictSpec() {
        ParseOptions options = new ParseOptions();
        options.setResolve(true);
        options.setResolveFully(true);
        options.setResolveCombinators(true);
        SwaggerParseResult result = new OpenAPIV3Parser().readContents(readSpec(), null, options);
        OpenAPI openApi = result.getOpenAPI();
        if (openApi == null || !result.getMessages().isEmpty()) {
            throw new IllegalStateException("OpenAPI spec " + SPEC_LOCATION + " is invalid: " + result.getMessages());
        }
        Set<Schema<?>> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        openApi.getPaths().values().forEach(path -> path.readOperations().forEach(operation ->
                operation.getResponses().values().forEach(response -> {
                    if (response.getContent() != null) {
                        response.getContent().values().stream()
                                .map(MediaType::getSchema)
                                .forEach(schema -> forbidUnknownProperties(schema, visited));
                    }
                })));
        return openApi;
    }

    public static String readSpec() {
        try (InputStream in = new ClassPathResource(SPEC_LOCATION).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("OpenAPI spec not found: " + SPEC_LOCATION, e);
        }
    }

    private static OpenApiInteractionValidator createValidator() {
        return new OpenApiInteractionValidator.Builder()
                .withApi(loadStrictSpec())
                .withLevelResolver(LevelResolver.create()
                        .withLevel("validation.request", ValidationReport.Level.IGNORE)
                        .build())
                .build();
    }

    @SuppressWarnings("rawtypes")
    private static void forbidUnknownProperties(Schema<?> schema, Set<Schema<?>> visited) {
        if (schema == null || !visited.add(schema)) {
            return;
        }
        Map<String, Schema> properties = schema.getProperties();
        if (properties != null && !properties.isEmpty() && schema.getAdditionalProperties() == null) {
            schema.setAdditionalProperties(false);
        }
        if (properties != null) {
            properties.values().forEach(property -> forbidUnknownProperties(property, visited));
        }
        forbidUnknownProperties(schema.getItems(), visited);
        if (schema.getAdditionalProperties() instanceof Schema<?> additional) {
            forbidUnknownProperties(additional, visited);
        }
    }
}
