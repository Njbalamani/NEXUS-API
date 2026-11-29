package com.nexusapi.catalog.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusapi.catalog.dto.EndpointResponse;
import com.nexusapi.common.ApiException;
import org.springframework.stereotype.Service;
import org.yaml.snakeyaml.Yaml;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class OpenApiSpecService {
    private static final List<String> HTTP_METHODS = List.of("get", "post", "put", "patch", "delete", "head", "options");
    private final ObjectMapper objectMapper;

    public OpenApiSpecService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode parse(String spec) {
        if (spec == null || spec.isBlank()) throw ApiException.badRequest("OpenAPI specification is required");
        try {
            String trimmed = spec.trim();
            Object source = trimmed.startsWith("{") || trimmed.startsWith("[")
                    ? objectMapper.readValue(trimmed, Object.class)
                    : new Yaml().load(trimmed);
            JsonNode root = objectMapper.valueToTree(source);
            if (!root.isObject()) throw ApiException.badRequest("OpenAPI specification must be an object");
            if (root.get("openapi") == null && root.get("swagger") == null)
                throw ApiException.badRequest("Specification must declare 'openapi' or 'swagger'");
            if (root.get("paths") == null || !root.get("paths").isObject())
                throw ApiException.badRequest("Specification must contain a 'paths' object");
            return root;
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw ApiException.badRequest("Unable to parse OpenAPI specification: " + e.getMessage());
        }
    }

    public List<EndpointResponse> endpoints(String spec) {
        JsonNode paths = parse(spec).get("paths");
        List<EndpointResponse> endpoints = new ArrayList<>();
        Iterator<Map.Entry<String, JsonNode>> fields = paths.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            JsonNode pathItem = entry.getValue();
            if (!pathItem.isObject()) continue;
            for (String method : HTTP_METHODS) {
                JsonNode operation = pathItem.get(method);
                if (operation == null || !operation.isObject()) continue;
                JsonNode summary = operation.get("summary");
                endpoints.add(new EndpointResponse(method.toUpperCase(Locale.ROOT), entry.getKey(),
                        summary == null ? null : summary.asText()));
            }
        }
        return endpoints;
    }

    public String normalize(String spec) {
        try {
            return objectMapper.writeValueAsString(parse(spec));
        } catch (Exception e) {
            throw ApiException.badRequest("Unable to normalize specification");
        }
    }
}
