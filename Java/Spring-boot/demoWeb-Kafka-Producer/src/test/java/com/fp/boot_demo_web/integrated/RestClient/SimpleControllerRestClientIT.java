package com.fp.boot_demo_web.integrated.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import com.fp.boot_demo_web.integrated.TestcontainersConfiguration;
import com.fp.boot_demo_web.messaging.SimpleEvent;
import com.fp.boot_demo_web.model.dto.SimpleDto;

/** Exercises HTTP endpoints through a real server and PostgreSQL container. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("it")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SimpleControllerRestClientIT {

    private static final String PATH = "/api/simple";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private KafkaTemplate<String, SimpleEvent> kafkaTemplate;

    private final RestClient restClient = RestClient.builder()
            .requestFactory(new JdkClientHttpRequestFactory())
            .build();

    @LocalServerPort
    private int port;

    /** Seeds the database with records used by the HTTP tests. */
    @BeforeEach
    void setupBaseData() {
        jdbcTemplate.update("DELETE FROM simple");
        jdbcTemplate.update("INSERT INTO simple (name) VALUES (?)", "apple");
        jdbcTemplate.update("INSERT INTO simple (name) VALUES (?)", "banana");
        when(kafkaTemplate.send(anyString(), anyString(), any(SimpleEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
    }

    @Test
    void getsAllRecords() {
        ResponseEntity<SimpleDto[]> response = restClient.get()
                .uri(url())
                .retrieve()
                .toEntity(SimpleDto[].class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().length);
    }

    @Test
    void getsRecordById() {
        Integer id = jdbcTemplate.queryForObject("SELECT id FROM simple WHERE name = ?", Integer.class, "banana");

        ResponseEntity<SimpleDto> response = restClient.get()
                .uri(url() + "/" + id)
                .retrieve()
                .toEntity(SimpleDto.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("banana", response.getBody().name());
    }

    @Test
    void createsRecordAndReadsItBack() {
        ResponseEntity<SimpleDto> created = restClient.post()
                .uri(url())
                .body(new SimpleDto(0, "coconut"))
                .retrieve()
                .toEntity(SimpleDto.class);

        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertNotNull(created.getBody());
        SimpleDto saved = created.getBody();

        ResponseEntity<SimpleDto> readBack = restClient.get()
                .uri(url() + "/" + saved.id())
                .retrieve()
                .toEntity(SimpleDto.class);
        assertEquals(HttpStatus.OK, readBack.getStatusCode());
        assertEquals(saved, readBack.getBody());
    }

    @Test
    void updatesRecord() {
        Integer id = jdbcTemplate.queryForObject("SELECT id FROM simple WHERE name = ?", Integer.class, "banana");
        restClient.put()
                .uri(url() + "/" + id)
                .body(new SimpleDto(id, "coconut"))
                .retrieve()
                .toBodilessEntity();

        ResponseEntity<SimpleDto> updated = restClient.get()
                .uri(url() + "/" + id)
                .retrieve()
                .toEntity(SimpleDto.class);
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertNotNull(updated.getBody());
        assertEquals("coconut", updated.getBody().name());
    }

    @Test
    void deletesRecord() {
        Integer id = jdbcTemplate.queryForObject("SELECT id FROM simple WHERE name = ?", Integer.class, "banana");
        restClient.delete()
                .uri(url() + "/" + id)
                .retrieve()
                .toBodilessEntity();
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM simple WHERE id = ?", Integer.class, id));
    }

    @Test
    void patchesRecord() {
        Integer id = jdbcTemplate.queryForObject("SELECT id FROM simple WHERE name = ?", Integer.class, "banana");
        restClient.patch()
                .uri(url() + "/" + id)
                .body(new SimpleDto(id, "coconut"))
                .retrieve()
                .body(SimpleDto.class);

        assertEquals("coconut", jdbcTemplate.queryForObject(
                "SELECT name FROM simple WHERE id = ?", String.class, id));
    }

    @Test
    void searchesRecordsWithPaging() {
        String uri = UriComponentsBuilder.fromUriString(url() + "/search")
                .queryParam("page", 0)
                .queryParam("size", 1)
                .toUriString();

        ResponseEntity<String> response = restClient.get()
                .uri(uri)
                .retrieve()
                .toEntity(String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        com.google.gson.JsonObject body = com.google.gson.JsonParser.parseString(response.getBody())
                .getAsJsonObject();
        assertEquals(1, body.getAsJsonArray("content").size());
        assertEquals(2, body.get("totalElements").getAsInt());
    }

    @Test
    void searchesRecordsWithDefaultPaging() {
        ResponseEntity<String> response = restClient.get()
                .uri(url() + "/search")
                .retrieve()
                .toEntity(String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        com.google.gson.JsonObject body = com.google.gson.JsonParser.parseString(response.getBody())
                .getAsJsonObject();
        assertEquals(2, body.getAsJsonArray("content").size());
        assertEquals(2, body.get("totalElements").getAsInt());
    }

    @Test
    void missingRecordReturnsNotFound() {
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.get()
                        .uri(url() + "/{id}", Integer.MAX_VALUE)
                        .retrieve()
                        .toEntity(SimpleDto.class));
    }

    @Test
    void missingRecordCannotBeUpdated() {
        int missingId = Integer.MAX_VALUE;
        SimpleDto value = new SimpleDto(missingId, "coconut");

        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.put()
                        .uri(url() + "/" + missingId)
                        .body(value)
                        .retrieve()
                        .toBodilessEntity());
    }

    @Test
    void missingRecordCannotBePatched() {
        int missingId = Integer.MAX_VALUE;
        SimpleDto value = new SimpleDto(missingId, "coconut");

        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.patch()
                        .uri(url() + "/" + missingId)
                        .body(value)
                        .retrieve()
                        .body(SimpleDto.class));
    }

    @Test
    void missingRecordCannotBeDeleted() {
        int missingId = Integer.MAX_VALUE;

        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.delete()
                        .uri(url() + "/" + missingId)
                        .retrieve()
                        .toBodilessEntity());
    }

    private String url() {
        return "http://localhost:" + port + PATH;
    }
}
