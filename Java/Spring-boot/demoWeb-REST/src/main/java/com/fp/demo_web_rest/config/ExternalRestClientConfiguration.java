package com.fp.demo_web_rest.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
public class ExternalRestClientConfiguration {

	@Bean
	RestClient externalApiRestClient(RestClient.Builder builder, ExternalApiProperties properties) {
		return builder.baseUrl(properties.baseUrl().toString()).build();
	}
}
