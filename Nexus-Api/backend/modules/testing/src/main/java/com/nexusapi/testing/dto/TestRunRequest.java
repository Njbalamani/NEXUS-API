package com.nexusapi.testing.dto;

import java.util.Map;
import java.util.UUID;

public record TestRunRequest(UUID apiVersionId, String method, String path, Map<String, String> headers,
                             String body, Integer expectedStatus, String expectedBodyContains, String baseUrl) {}
