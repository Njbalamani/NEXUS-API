package com.nexusapi.catalog.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexusapi.catalog.dto.EndpointResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OpenApiSpecServiceTest {
    private final OpenApiSpecService service = new OpenApiSpecService(new ObjectMapper());

    @Test
    void extractsEndpointsFromYamlSpec() {
        String spec = """
                openapi: 3.0.3
                info:
                  title: Test
                  version: 1.0.0
                paths:
                  /payments:
                    get:
                      summary: List payments
                    post:
                      summary: Create payment
                """;
        List<EndpointResponse> endpoints = service.endpoints(spec);
        assertEquals(2, endpoints.size());
        assertEquals("GET", endpoints.get(0).method());
        assertEquals("/payments", endpoints.get(0).path());
        assertEquals("Create payment", endpoints.get(1).summary());
    }

    @Test
    void parsesJsonSpec() {
        String spec = "{\"openapi\":\"3.0.3\",\"paths\":{\"/health\":{\"get\":{\"summary\":\"Healthy\"}}}}";
        assertEquals(1, service.endpoints(spec).size());
    }

    @Test
    void rejectsSpecWithoutOpenApiDeclaration() {
        assertThrows(RuntimeException.class, () -> service.parse("{\"paths\":{}}"));
    }
}
