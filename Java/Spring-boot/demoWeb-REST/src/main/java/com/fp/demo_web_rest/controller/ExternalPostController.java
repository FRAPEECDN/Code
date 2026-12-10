package com.fp.demo_web_rest.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fp.demo_web_rest.client.ExternalPostClient;
import com.fp.demo_web_rest.model.ExternalPost;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/posts")
@Tag(name = "External posts", description = "Read posts from the configured external REST API")
public class ExternalPostController {

	private final ExternalPostClient externalPostClient;

	public ExternalPostController(ExternalPostClient externalPostClient) {
		this.externalPostClient = externalPostClient;
	}

	@GetMapping("/{id}")
	@Operation(summary = "Get a post from the external service")
	public ExternalPost getPost(@PathVariable @Positive int id) {
		return externalPostClient.getPost(id);
	}
}
