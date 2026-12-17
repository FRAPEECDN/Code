package com.fp.resttestclient.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;

import com.fp.resttestclient.model.RecordDto;

/**
 * Verifies the API over a live HTTP server on a random port. This binding
 * includes the embedded server and network client stack.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RecordControllerLiveServerTests {
    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private RestTestClient client;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM records");
        jdbcTemplate.update("INSERT INTO records (name) VALUES (?)", "apple");
        client = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void performsCrudOverLiveHttpServer() {
        RecordDto created = client.post()
                .uri("/api/records")
                .body(new RecordDto(null, "banana"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(RecordDto.class)
                .returnResult()
                .getResponseBody();

        if (created == null) {
            throw new AssertionError("Create response did not contain a record");
        }

        client.put()
                .uri("/api/records/{id}", created.id())
                .body(new RecordDto(created.id(), "blueberry"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("blueberry");

        client.get()
                .uri("/api/records")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.name == 'blueberry')]").exists();

        client.delete()
                .uri("/api/records/{id}", created.id())
                .exchange()
                .expectStatus().isNoContent();

        client.get()
                .uri("/api/records/{id}", created.id())
                .exchange()
                .expectStatus().isNotFound();
    }
}
