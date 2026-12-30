package in.skdv.skdvinbackend;

import com.networknt.schema.Error;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultMatcher;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Checks MockMvc responses against the OpenAPI spec {@code static/docs/openapi.yaml}, the golden record of the API.
 * <p>
 * For a request below {@code /api/} (except CORS preflight requests) it finds the operation of the spec, and fails if
 * <ul>
 *     <li>the path or method is not in the spec,</li>
 *     <li>the response status is not documented for that operation,</li>
 *     <li>a body is sent where the spec documents none, or the other way round,</li>
 *     <li>the body doesn't match the response schema.</li>
 * </ul>
 * The response schema is translated into a self-contained JSON Schema (2020-12): {@code $ref}s are inlined,
 * {@code allOf}s merged, {@code nullable} becomes a {@code "null"} type, and every object gets
 * {@code additionalProperties: false} unless the spec says otherwise. So a field the code returns but the spec
 * doesn't describe fails the test, too. Requests are not validated, because tests send invalid requests on purpose.
 */
public final class OpenApiResponseValidator implements ResultMatcher {

    public static final String SPEC_LOCATION = "static/docs/openapi.yaml";

    private static final Set<String> HTTP_METHODS = Set.of("get", "put", "post", "patch", "delete", "head", "options");
    private static final Set<String> OPENAPI_ONLY_KEYWORDS = Set.of(
            "nullable", "example", "examples", "format", "xml", "externalDocs", "discriminator", "deprecated");
    private static final JsonNodeFactory NODES = JsonNodeFactory.instance;
    private static final ObjectMapper JSON = JsonMapper.builder().build();

    private static final JsonNode SPEC = loadSpec();
    private static final List<PathTemplate> PATHS = pathTemplates(SPEC);
    private static final SchemaRegistry SCHEMAS = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
    private static final Map<String, Schema> COMPILED = new ConcurrentHashMap<>();

    public static final OpenApiResponseValidator INSTANCE = new OpenApiResponseValidator();

    private OpenApiResponseValidator() {
    }

    /** The parsed spec, as a JSON tree. */
    public static JsonNode spec() {
        return SPEC;
    }

    @Override
    public void match(MvcResult result) throws Exception {
        MockHttpServletRequest request = result.getRequest();
        String path = request.getRequestURI();
        // CORS preflight requests are answered by the CORS filter, they aren't API operations
        if (!path.startsWith("/api/") || "OPTIONS".equals(request.getMethod())) {
            return;
        }
        String method = request.getMethod().toLowerCase(Locale.ROOT);
        MockHttpServletResponse response = result.getResponse();
        String where = request.getMethod() + " " + path + " -> " + response.getStatus();

        PathTemplate template = PATHS.stream().filter(t -> t.matches(path)).findFirst()
                .orElseThrow(() -> new AssertionError(where + ": path is not in the OpenAPI spec"));
        JsonNode operation = SPEC.path("paths").path(template.template()).path(method);
        if (operation.isMissingNode()) {
            throw new AssertionError(where + ": method is not in the OpenAPI spec for " + template.template());
        }

        String status = String.valueOf(response.getStatus());
        JsonNode specResponse = operation.path("responses").path(status);
        if (specResponse.isMissingNode()) {
            specResponse = operation.path("responses").path("default");
        }
        if (specResponse.isMissingNode()) {
            throw new AssertionError(where + ": status " + status + " is not documented for "
                    + operation.path("operationId").asString());
        }
        specResponse = resolve(specResponse, 0);

        String body = response.getContentAsString(StandardCharsets.UTF_8);
        JsonNode schemaNode = specResponse.path("content").path("application/json").path("schema");
        if (schemaNode.isMissingNode()) {
            if (!body.isEmpty()) {
                throw new AssertionError(where + ": the spec documents no body, but one was sent: " + body);
            }
            return;
        }
        if (body.isEmpty()) {
            throw new AssertionError(where + ": the spec documents a body, but none was sent");
        }
        String contentType = response.getContentType();
        if (contentType == null || !contentType.startsWith("application/json")) {
            throw new AssertionError(where + ": expected content type application/json, got " + contentType);
        }

        String key = template.template() + " " + method + " " + status;
        Schema schema = COMPILED.computeIfAbsent(key, k -> SCHEMAS.getSchema(toJsonSchema(schemaNode)));
        List<Error> errors = schema.validate(JSON.readTree(body));
        if (!errors.isEmpty()) {
            StringBuilder message = new StringBuilder(where).append(": response doesn't match the OpenAPI spec");
            errors.forEach(error -> message.append("\n  ").append(error));
            message.append("\nbody: ").append(body);
            throw new AssertionError(message.toString());
        }
    }

    /** Translates an OpenAPI 3.0 schema into a self-contained, strict JSON Schema (2020-12). */
    public static ObjectNode toJsonSchema(JsonNode openApiSchema) {
        ObjectNode schema = convert(openApiSchema, 0);
        schema.put("$schema", SpecificationVersion.DRAFT_2020_12.getDialectId());
        return schema;
    }

    private static ObjectNode convert(JsonNode node, int depth) {
        if (depth > 64) {
            throw new IllegalStateException("schema nesting too deep, recursive $ref? " + node);
        }
        JsonNode source = resolve(node, depth);
        ObjectNode merged = NODES.objectNode();
        if (source.has("allOf")) {
            for (JsonNode part : source.get("allOf")) {
                // members are converted fully (nested allOf included); their additionalProperties: false is
                // dropped by mergeInto and decided once for the merged schema
                mergeInto(merged, convert(part, depth + 1));
            }
        }
        ObjectNode own = convertRaw(source, depth);
        own.remove("allOf");
        mergeInto(merged, own);
        applyNullable(merged, source);
        if (merged.has("properties") && !merged.has("additionalProperties")) {
            merged.put("additionalProperties", false);
        }
        return merged;
    }

    /** Converts the keywords of one schema without its {@code allOf}, recursing into sub-schemas. */
    private static ObjectNode convertRaw(JsonNode source, int depth) {
        ObjectNode target = NODES.objectNode();
        for (Map.Entry<String, JsonNode> entry : source.properties()) {
            String keyword = entry.getKey();
            JsonNode value = entry.getValue();
            if (OPENAPI_ONLY_KEYWORDS.contains(keyword) || keyword.startsWith("x-") || keyword.equals("allOf")) {
                continue;
            }
            switch (keyword) {
                case "properties" -> {
                    ObjectNode properties = NODES.objectNode();
                    value.properties().forEach(p -> properties.set(p.getKey(), convert(p.getValue(), depth + 1)));
                    target.set(keyword, properties);
                }
                case "items" -> target.set(keyword, convert(value, depth + 1));
                case "additionalProperties" -> target.set(keyword,
                        value.isBoolean() ? value : convert(value, depth + 1));
                case "oneOf", "anyOf" -> {
                    ArrayNode alternatives = NODES.arrayNode();
                    value.forEach(alternative -> alternatives.add(convert(alternative, depth + 1)));
                    target.set(keyword, alternatives);
                }
                case "not" -> target.set(keyword, convert(value, depth + 1));
                default -> target.set(keyword, value.deepCopy());
            }
        }
        applyNullable(target, source);
        return target;
    }

    private static void mergeInto(ObjectNode target, ObjectNode part) {
        for (Map.Entry<String, JsonNode> entry : part.properties()) {
            String keyword = entry.getKey();
            JsonNode value = entry.getValue();
            if (keyword.equals("properties") && target.has("properties")) {
                ((ObjectNode) target.get("properties")).setAll((ObjectNode) value);
            } else if (keyword.equals("required") && target.has("required")) {
                Set<String> required = new LinkedHashSet<>();
                target.get("required").forEach(r -> required.add(r.asString()));
                value.forEach(r -> required.add(r.asString()));
                ArrayNode array = NODES.arrayNode();
                required.forEach(array::add);
                target.set("required", array);
            } else if (keyword.equals("additionalProperties") && value.isBoolean() && !value.asBoolean()) {
                // decided after merging
            } else {
                target.set(keyword, value.deepCopy());
            }
        }
    }

    private static void applyNullable(ObjectNode target, JsonNode source) {
        if (!source.path("nullable").asBoolean(false)) {
            return;
        }
        JsonNode type = target.get("type");
        if (type != null && type.isString()) {
            ArrayNode types = NODES.arrayNode().add(type.asString()).add("null");
            target.set("type", types);
        }
        JsonNode values = target.get("enum");
        if (values instanceof ArrayNode enumValues) {
            boolean hasNull = false;
            for (JsonNode value : enumValues) {
                hasNull |= value.isNull();
            }
            if (!hasNull) {
                enumValues.addNull();
            }
        }
    }

    /** Follows local {@code $ref}s ({@code #/components/...}) until a non-reference node is reached. */
    public static JsonNode resolve(JsonNode node, int depth) {
        JsonNode current = node;
        int hops = 0;
        while (current.has("$ref")) {
            String ref = current.get("$ref").asString();
            if (!ref.startsWith("#/")) {
                throw new IllegalStateException("only local $refs are supported: " + ref);
            }
            JsonNode target = SPEC.at(ref.substring(1));
            if (target.isMissingNode()) {
                throw new IllegalStateException("unresolvable $ref: " + ref);
            }
            current = target;
            if (++hops + depth > 64) {
                throw new IllegalStateException("$ref chain too long: " + ref);
            }
        }
        return current;
    }

    private static JsonNode loadSpec() {
        try (InputStream in = new ClassPathResource(SPEC_LOCATION).getInputStream()) {
            return YAMLMapper.builder().build().readTree(in);
        } catch (IOException e) {
            throw new UncheckedIOException("OpenAPI spec not found: " + SPEC_LOCATION, e);
        }
    }

    private static List<PathTemplate> pathTemplates(JsonNode spec) {
        List<PathTemplate> templates = new ArrayList<>();
        spec.path("paths").propertyNames().forEach(path -> templates.add(PathTemplate.of(path)));
        // literal segments win over parameters: /api/jumpday/overview before /api/jumpday/{jumpdayDate}
        templates.sort(Comparator.comparingInt(PathTemplate::parameterCount)
                .thenComparing(Comparator.comparingInt((PathTemplate t) -> t.template().length()).reversed()));
        return templates;
    }

    /** The HTTP methods the spec documents for a path. */
    public static Set<String> methods(JsonNode pathItem) {
        Set<String> methods = new TreeSet<>();
        pathItem.propertyNames().forEach(name -> {
            if (HTTP_METHODS.contains(name)) {
                methods.add(name);
            }
        });
        return methods;
    }

    private record PathTemplate(String template, Pattern pattern, int parameterCount) {

        static PathTemplate of(String template) {
            StringBuilder regex = new StringBuilder("^");
            int parameters = 0;
            for (String segment : template.substring(1).split("/")) {
                regex.append('/');
                if (segment.startsWith("{") && segment.endsWith("}")) {
                    regex.append("[^/]+");
                    parameters++;
                } else {
                    regex.append(Pattern.quote(segment));
                }
            }
            return new PathTemplate(template, Pattern.compile(regex.append('$').toString()), parameters);
        }

        boolean matches(String path) {
            return pattern.matcher(path).matches();
        }
    }
}
