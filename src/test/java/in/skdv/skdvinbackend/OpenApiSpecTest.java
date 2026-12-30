package in.skdv.skdvinbackend;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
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

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks that the OpenAPI spec (the golden record) and the controllers describe the same API:
 * the same operations, operation ids, success status codes and required permissions.
 * The response bodies are checked against the spec in every MockMvc test (see {@link OpenApiValidationConfig}).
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
    void specIsValid() {
        SwaggerParseResult result = new OpenAPIV3Parser().readContents(OpenApiValidationConfig.readSpec(), null, null);
        assertNotNull(result.getOpenAPI(), "spec could not be parsed");
        assertEquals(List.of(), result.getMessages(), "spec has errors");
    }

    @Test
    void specAndControllersHaveTheSameOperations() {
        Map<Endpoint, Operation> spec = specOperations();
        Map<Endpoint, HandlerMethod> code = codeOperations();

        assertEquals(new TreeSet<>(names(code.keySet())), new TreeSet<>(names(spec.keySet())),
                "operations in code (expected) vs. spec (actual)");
    }

    @Test
    void operationIdsMatchControllerMethods() {
        Map<Endpoint, Operation> spec = specOperations();
        List<String> mismatches = new ArrayList<>();
        codeOperations().forEach((endpoint, handler) -> {
            Operation operation = spec.get(endpoint);
            if (operation != null && !handler.getMethod().getName().equals(operation.getOperationId())) {
                mismatches.add(endpoint + ": spec " + operation.getOperationId() + ", code " + handler.getMethod().getName());
            }
        });
        assertEquals(List.of(), mismatches);
    }

    @Test
    void successStatusMatchesController() {
        Map<Endpoint, Operation> spec = specOperations();
        List<String> mismatches = new ArrayList<>();
        codeOperations().forEach((endpoint, handler) -> {
            Operation operation = spec.get(endpoint);
            if (operation == null) {
                return;
            }
            ResponseStatus responseStatus = handler.getMethodAnnotation(ResponseStatus.class);
            String expected = String.valueOf(responseStatus != null ? responseStatus.value().value() : HttpStatus.OK.value());
            Set<String> specSuccess = operation.getResponses().keySet().stream()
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
        Map<Endpoint, Operation> spec = specOperations();
        List<String> mismatches = new ArrayList<>();
        codeOperations().forEach((endpoint, handler) -> {
            Operation operation = spec.get(endpoint);
            if (operation == null) {
                return;
            }
            PreAuthorize preAuthorize = handler.getMethodAnnotation(PreAuthorize.class);
            assertNotNull(preAuthorize, endpoint + " has no @PreAuthorize");
            Set<String> codeScopes = scopes(preAuthorize.value());
            boolean codePublic = preAuthorize.value().equals("permitAll");

            Set<String> specScopes = new TreeSet<>(specScopes(operation));
            boolean specPublic = operation.getSecurity() != null && operation.getSecurity().isEmpty();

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
        mockMvc.perform(get("/docs/swagger-ui.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("swagger-ui-bundle.js")));
        mockMvc.perform(get("/docs/webjars/swagger-ui/swagger-ui-bundle.js"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/docs/swagger-initializer.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("openapi.yaml")));
    }

    private Map<Endpoint, Operation> specOperations() {
        OpenAPI openApi = new OpenAPIV3Parser().readContents(OpenApiValidationConfig.readSpec(), null, null).getOpenAPI();
        Map<Endpoint, Operation> operations = new HashMap<>();
        openApi.getPaths().forEach((path, item) ->
                item.readOperationsMap().forEach((method, operation) ->
                        operations.put(new Endpoint(method.name(), path), operation)));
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

    @SuppressWarnings("unchecked")
    private static List<String> specScopes(Operation operation) {
        Object scopes = operation.getExtensions() == null ? null : operation.getExtensions().get("x-required-scopes");
        assertNotNull(scopes, operation.getOperationId() + " has no x-required-scopes");
        return (List<String>) scopes;
    }
}
