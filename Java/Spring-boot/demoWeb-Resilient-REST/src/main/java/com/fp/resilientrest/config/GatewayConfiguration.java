package com.fp.resilientrest.config;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@Profile("gateway")
public class GatewayConfiguration {
    @Bean
    RestClient resilientUpstreamRestClient(
            RestClient.Builder builder,
            @Value("${resilience-demo.upstream.base-url}") String baseUrl,
            @Value("${resilience-demo.upstream.connect-timeout}") Duration connectTimeout,
            @Value("${resilience-demo.upstream.read-timeout}") Duration readTimeout) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(readTimeout);
        return builder.baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }
}
