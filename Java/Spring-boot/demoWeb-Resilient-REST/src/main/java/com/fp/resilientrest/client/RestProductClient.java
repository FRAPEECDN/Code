package com.fp.resilientrest.client;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

import org.springframework.http.HttpStatusCode;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClientException;

import com.fp.resilientrest.exception.ProductNotFoundException;
import com.fp.resilientrest.exception.UpstreamFailureException;
import com.fp.resilientrest.model.ProductResponse;
import com.fp.resilientrest.model.Scenario;

@Component
@Profile("gateway")
public class RestProductClient implements ProductClient {
    private final RestClient restClient;

    public RestProductClient(RestClient resilientUpstreamRestClient) {
        this.restClient = resilientUpstreamRestClient;
    }

    @Override
    public ProductResponse findById(long id, Scenario scenario) {
        try {
            return restClient.get()
                    .uri("/internal/products/{id}?scenario={scenario}", id, scenario.name().toLowerCase())
                    .retrieve()
                    .body(ProductResponse.class);
        } catch (RestClientResponseException exception) {
            HttpStatusCode status = exception.getStatusCode();
            if (status.value() == 404) {
                throw new ProductNotFoundException(id);
            }
            int statusCode = status.value();
            boolean transientServerError = statusCode == 500 || statusCode == 502
                    || statusCode == 503 || statusCode == 504;
            throw new UpstreamFailureException(
                    "Upstream returned HTTP " + statusCode,
                    transientServerError,
                    false,
                    exception);
        } catch (ResourceAccessException exception) {
            boolean timedOut = hasTimeoutCause(exception);
            throw new UpstreamFailureException(
                    timedOut ? "Upstream request timed out" : "Could not connect to upstream",
                    true,
                    timedOut,
                    exception);
        } catch (RestClientException exception) {
            throw new UpstreamFailureException(
                    "Upstream returned an invalid response",
                    false,
                    false,
                    exception);
        }
    }

    private boolean hasTimeoutCause(Throwable throwable) {
        for (Throwable cause = throwable; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
                return true;
            }
        }
        return false;
    }
}
