package com.nexusapi.gateway.controller;

import com.nexusapi.gateway.service.GatewayService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GatewayController {
    private final GatewayService gateway;

    public GatewayController(GatewayService gateway) {
        this.gateway = gateway;
    }

    @RequestMapping(value = "/gateway/**", method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT,
            RequestMethod.PATCH, RequestMethod.DELETE, RequestMethod.HEAD, RequestMethod.OPTIONS})
    public ResponseEntity<byte[]> proxy(HttpServletRequest request, @RequestBody(required = false) byte[] body) {
        GatewayService.ProxyResponse response = gateway.execute(request, body == null ? new byte[0] : body);
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_TYPE, response.contentType());
        headers.add("X-Nexus-Latency-Ms", String.valueOf(response.latencyMs()));
        if (response.apiId() != null) headers.add("X-Nexus-Api-Id", response.apiId().toString());
        if (response.apiVersionId() != null) headers.add("X-Nexus-Api-Version-Id", response.apiVersionId().toString());
        return ResponseEntity.status(response.status()).headers(headers).body(response.body());
    }
}
