package in.skdv.skdvinbackend;

import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import tools.jackson.databind.JsonNode;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks that the OpenAPI spec (the golden record) and the controllers describe the same API:
 * the same operations, operation ids, success status codes and required permissions.
 * The response bodies are checked against the spec in every MockMvc test (see {@link OpenApiResponseValidator}).
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiSpecTest extends AbstractSkdvinTest {

    private static final Pattern AUTHORITY = Pattern.compile("hasAuthority\\('SCOPE_([^']+)'\\)");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Autowired
    private MockMvc mockMvc;

    private record Endpoint(String method, String path) {
        @Override
        public String toString() {
            return method + " " + path;
        }
    }

    @Test
    void allRefsResolveAndResponseSchemasCompile() {
        JsonNode spec = OpenApiResponseValidator.spec();
        assertEquals("3.0.3", spec.path("openapi").asString());
        List<String> problems = new ArrayList<>();
        collectRefs(spec, problems);
        spec.path("paths").properties().forEach(path ->
                OpenApiResponseValidator.methods(path.getValue()).forEach(method ->
                        path.getValue().path(method).path("responses").properties().forEach(response -> {
                            String where = method.toUpperCase(Locale.ROOT) + " " + path.getKey() + " " + response.getKey();
                            try {
                                JsonNode schema = OpenApiResponseValidator.resolve(response.getValue(), 0)
                                        .path("content").path("application/json").path("schema");
                                if (!schema.isMissingNode()) {
                                    SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
                                            .getSchema(OpenApiResponseValidator.toJsonSchema(schema));
                                }
                            } catch (RuntimeException e) {
                                problems.add(where + ": " + e.getMessage());
                            }
                        })));
        assertEquals(List.of(), problems);
    }

    @Test
    void specAndControllersHaveTheSameOperations() {
        Map<Endpoint, JsonNode> spec = specOperations();
        Map<Endpoint, HandlerMethod> code = codeOperations();

        assertEquals(new TreeSet<>(names(code.keySet())), new TreeSet<>(names(spec.keySet())),
                "operations in code (expected) vs. spec (actual)");
    }

    @Test
    void operationIdsMatchControllerMethods() {
        Map<Endpoint, JsonNode> spec = specOperations();
        List<String> mismatches = new ArrayList<>();
        codeOperations().forEach((endpoint, handler) -> {
            JsonNode operation = spec.get(endpoint);
            if (operation != null && !handler.getMethod().getName().equals(operation.path("operationId").asString())) {
                mismatches.add(endpoint + ": spec " + operation.path("operationId").asString() + ", code " + handler.getMethod().getName());
            }
        });
        assertEquals(List.of(), mismatches);
    }

    @Test
    void successStatusMatchesController() {
        Map<Endpoint, JsonNode> spec = specOperations();
        List<String> mismatches = new ArrayList<>();
        codeOperations().forEach((endpoint, handler) -> {
            JsonNode operation = spec.get(endpoint);
            if (operation == null) {
                return;
            }
            ResponseStatus responseStatus = handler.getMethodAnnotation(ResponseStatus.class);
            String expected = String.valueOf(responseStatus != null ? responseStatus.value().value() : HttpStatus.OK.value());
            Set<String> specSuccess = operation.path("responses").propertyNames().stream()
                    .filter(code -> code.startsWith("2"))
                    .collect(Collectors.toSet());
            if (!specSuccess.equals(Set.of(expected))) {
                mismatches.add(endpoint + ": spec " + specSuccess + ", code " + expected);
            }
        });
        assertEquals(List.of(), mismatches);
    }

    @Test
    void requiredScopesMatchPreAuthorize() {
        Map<Endpoint, JsonNode> spec = specOperations();
        List<String> mismatches = new ArrayList<>();
        codeOperations().forEach((endpoint, handler) -> {
            JsonNode operation = spec.get(endpoint);
            if (operation == null) {
                return;
            }
            PreAuthorize preAuthorize = handler.getMethodAnnotation(PreAuthorize.class);
            assertNotNull(preAuthorize, endpoint + " has no @PreAuthorize");
            Set<String> codeScopes = scopes(preAuthorize.value());
            boolean codePublic = preAuthorize.value().equals("permitAll");

            Set<String> specScopes = new TreeSet<>(specScopes(operation));
            boolean specPublic = operation.has("security") && operation.get("security").isEmpty();

            if (!codeScopes.equals(specScopes) || codePublic != specPublic) {
                mismatches.add(endpoint + ": spec " + (specPublic ? "public " : "") + specScopes
                        + ", code " + (codePublic ? "public " : "") + codeScopes);
            }
        });
        assertEquals(List.of(), mismatches);
    }

    @Test
    void docsAreServed() throws Exception {
        mockMvc.perform(get("/docs/openapi.yaml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("openapi: 3.0.3")));
        // springdoc's Swagger UI shows the static spec, not a code-derived one
        mockMvc.perform(get("/docs/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url", is("/docs/openapi.yaml")));
        mockMvc.perform(get("/docs/swagger-ui/swagger-initializer.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/docs/openapi.yaml")));
        mockMvc.perform(get("/docs/swagger-ui.html"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "/docs/swagger-ui/index.html"));
    }

    private Map<Endpoint, JsonNode> specOperations() {
        Map<Endpoint, JsonNode> operations = new HashMap<>();
        OpenApiResponseValidator.spec().path("paths").properties().forEach(path ->
                OpenApiResponseValidator.methods(path.getValue()).forEach(method ->
                        operations.put(new Endpoint(method.toUpperCase(Locale.ROOT), path.getKey()), path.getValue().path(method))));
        return operations;
    }

    private Map<Endpoint, HandlerMethod> codeOperations() {
        Map<Endpoint, HandlerMethod> operations = new HashMap<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMapping.getHandlerMethods().entrySet()) {
            RequestMappingInfo info = entry.getKey();
            for (String path : info.getPatternValues()) {
                if (!path.startsWith("/api/")) {
                    continue;
                }
                for (RequestMethod method : info.getMethodsCondition().getMethods()) {
                    operations.put(new Endpoint(method.name(), path), entry.getValue());
                }
            }
        }
        assertFalse(operations.isEmpty(), "no controller operations found");
        return operations;
    }

    private static Set<String> names(Set<Endpoint> endpoints) {
        return endpoints.stream().map(Endpoint::toString).collect(Collectors.toSet());
    }

    private static Set<String> scopes(String expression) {
        Set<String> scopes = new TreeSet<>();
        Matcher matcher = AUTHORITY.matcher(expression);
        while (matcher.find()) {
            scopes.add(matcher.group(1));
        }
        return scopes;
    }

    private static List<String> specScopes(JsonNode operation) {
        JsonNode scopes = operation.get("x-required-scopes");
        assertNotNull(scopes, operation.path("operationId").asString() + " has no x-required-scopes");
        List<String> result = new ArrayList<>();
        scopes.forEach(scope -> result.add(scope.asString()));
        return result;
    }

    private static void collectRefs(JsonNode node, List<String> problems) {
        if (node.isObject()) {
            if (node.has("$ref")) {
                try {
                    OpenApiResponseValidator.resolve(node, 0);
                } catch (RuntimeException e) {
                    problems.add(e.getMessage());
                }
            }
            node.properties().forEach(entry -> collectRefs(entry.getValue(), problems));
        } else if (node.isArray()) {
            node.forEach(child -> collectRefs(child, problems));
        }
    }
}
