package com.fp.demo_web_rest.client;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.fp.demo_web_rest.exceptions.ExternalPostNotFoundException;
import com.fp.demo_web_rest.exceptions.ExternalServiceException;
import com.fp.demo_web_rest.model.ExternalPost;

class ExternalPostClientTest {

	private static final String BASE_URL = "https://jsonplaceholder.typicode.com";
	private MockRestServiceServer server;
	private ExternalPostClient externalPostClient;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		externalPostClient = new ExternalPostClient(
				builder.baseUrl(BASE_URL).build());
	}

	@Test
	void getPostReturnsExternalResponse() {
		server.expect(requestTo(BASE_URL + "/posts/42"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{"userId":7,"id":42,"title":"A demo post","body":"A response from the external service."}
						""", MediaType.APPLICATION_JSON));

		ExternalPost post = externalPostClient.getPost(42);

		assertEquals(new ExternalPost(7, 42, "A demo post", "A response from the external service."), post);
		server.verify();
	}

	@Test
	void getPostMapsExternalNotFound() {
		server.expect(requestTo(BASE_URL + "/posts/404"))
				.andRespond(withStatus(HttpStatus.NOT_FOUND));

		assertThrows(ExternalPostNotFoundException.class, () -> externalPostClient.getPost(404));
		server.verify();
	}

	@Test
	void getPostMapsExternalServerError() {
		server.expect(requestTo(BASE_URL + "/posts/42"))
				.andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

		assertThrows(ExternalServiceException.class, () -> externalPostClient.getPost(42));
		server.verify();
	}

	@Test
	void getPostMapsAnEmptyExternalResponse() {
		server.expect(requestTo(BASE_URL + "/posts/42"))
				.andRespond(withSuccess("", MediaType.APPLICATION_JSON));

		ExternalServiceException exception = assertThrows(ExternalServiceException.class,
				() -> externalPostClient.getPost(42));

		assertTrue(exception.getMessage().contains("empty response"));
		server.verify();
	}

	@Test
	void getPostMapsConnectionFailures() {
		server.expect(requestTo(BASE_URL + "/posts/42"))
				.andRespond(request -> {
					throw new IOException("connection refused");
				});

		ExternalServiceException exception = assertThrows(ExternalServiceException.class,
				() -> externalPostClient.getPost(42));

		assertTrue(exception.getMessage().contains("could not be reached"));
		server.verify();
	}
}
