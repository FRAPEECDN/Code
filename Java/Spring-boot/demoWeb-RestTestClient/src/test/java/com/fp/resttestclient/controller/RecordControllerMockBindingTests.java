package com.fp.resttestclient.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.web.context.WebApplicationContext;

import com.fp.resttestclient.model.RecordDto;

/**
 * Verifies MVC HTTP behavior with {@link RestTestClient} bound to the
 * application's web context. These tests do not open a network listener.
 */
@SpringBootTest
class RecordControllerMockBindingTests {
    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private RestTestClient client;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM records");
        jdbcTemplate.update("INSERT INTO records (name) VALUES (?)", "apple");
        client = RestTestClient.bindToApplicationContext(applicationContext).build();
    }

    @Test
    void validatesRequestAndReturnsProblemDetail() {
        // Mock binding verifies MVC dispatch and field-validation advice
        // without starting a network listener.
        client.post()
                .uri("/api/records")
                .body(new RecordDto(null, "x"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith("application/problem+json")
                .expectBody()
                .jsonPath("$.title").isEqualTo("Invalid request")
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.errors[0].field").isEqualTo("name");
    }

    @Test
    void returnsProblemDetailForMissingRecord() {
        client.get()
                .uri("/api/records/{id}", Long.MAX_VALUE)
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentTypeCompatibleWith("application/problem+json")
                .expectBody()
                .jsonPath("$.title").isEqualTo("Record not found")
                .jsonPath("$.status").isEqualTo(404);
    }

    @Test
    void createsAndReadsRecordThroughMockMvcBinding() {
        RecordDto created = client.post()
                .uri("/api/records")
                .body(new RecordDto(null, "coconut"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(RecordDto.class)
                .returnResult()
                .getResponseBody();

        assertThat(created).isNotNull();
        assertThat(created.id()).isPositive();

        client.get()
                .uri("/api/records/{id}", created.id())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("coconut");
    }
}
