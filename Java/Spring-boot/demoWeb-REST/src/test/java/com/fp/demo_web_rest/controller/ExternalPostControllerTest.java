package com.fp.demo_web_rest.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fp.demo_web_rest.client.ExternalPostClient;
import com.fp.demo_web_rest.exceptions.ExternalPostNotFoundException;
import com.fp.demo_web_rest.exceptions.ExternalServiceException;
import com.fp.demo_web_rest.model.ExternalPost;

@WebMvcTest(ExternalPostController.class)
class ExternalPostControllerTest {

	@MockitoBean
	private ExternalPostClient externalPostClient;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void getPostReturnsJson() throws Exception {
		when(externalPostClient.getPost(42))
				.thenReturn(new ExternalPost(7, 42, "A demo post", "A response from the external service."));

		mockMvc.perform(get("/api/posts/42"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(42))
				.andExpect(jsonPath("$.userId").value(7))
				.andExpect(jsonPath("$.title").value("A demo post"));
	}

	@Test
	void getPostMapsUpstreamNotFound() throws Exception {
		when(externalPostClient.getPost(404)).thenThrow(new ExternalPostNotFoundException(404));

		mockMvc.perform(get("/api/posts/404"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("External post not found"));
	}

	@Test
	void getPostMapsUpstreamFailureToBadGateway() throws Exception {
		when(externalPostClient.getPost(42)).thenThrow(new ExternalServiceException("The external posts service returned an error."));

		mockMvc.perform(get("/api/posts/42"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.title").value("External service error"));
	}

	@Test
	void getPostRequiresPositiveId() throws Exception {
		mockMvc.perform(get("/api/posts/0"))
				.andExpect(status().isBadRequest());
	}
}
