package com.fp.demo_web_rest.client;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.fp.demo_web_rest.exceptions.ExternalPostNotFoundException;
import com.fp.demo_web_rest.exceptions.ExternalServiceException;
import com.fp.demo_web_rest.model.ExternalPost;

@Component
public class ExternalPostClient {

	private final RestClient restClient;

	public ExternalPostClient(RestClient externalApiRestClient) {
		this.restClient = externalApiRestClient;
	}

	public ExternalPost getPost(int id) {
		try {
			ExternalPost post = restClient.get()
					.uri("/posts/{id}", id)
					.retrieve()
					.body(ExternalPost.class);
			if (post == null) {
				throw new ExternalServiceException("The external posts service returned an empty response.");
			}
			return post;
		} catch (RestClientResponseException exception) {
			if (exception.getStatusCode() == HttpStatus.NOT_FOUND) {
				throw new ExternalPostNotFoundException(id);
			}
			throw new ExternalServiceException("The external posts service returned an error.", exception);
		} catch (RestClientException exception) {
			throw new ExternalServiceException("The external posts service could not be reached.", exception);
		}
	}
}
