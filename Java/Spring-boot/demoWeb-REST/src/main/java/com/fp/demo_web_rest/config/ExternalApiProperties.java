package com.fp.demo_web_rest.config;

import java.net.URI;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "demo.external-api")
public record ExternalApiProperties(URI baseUrl) {
}
