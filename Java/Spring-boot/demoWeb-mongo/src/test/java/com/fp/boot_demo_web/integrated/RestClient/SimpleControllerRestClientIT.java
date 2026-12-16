package com.fp.boot_demo_web.integrated.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import com.fp.boot_demo_web.integrated.TestcontainersConfiguration;
import com.fp.boot_demo_web.model.dto.SimpleDto;
import com.fp.boot_demo_web.model.entities.SimpleEntity;
import com.fp.boot_demo_web.repository.SimpleRepository;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Exercises the running HTTP API and MongoDB persistence with RestClient. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("it")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SimpleControllerRestClientIT {

    private static final String PATH = "/api/simple";
    private static final Gson GSON = new Gson();

    @Autowired
    private SimpleRepository repository;

    private final RestClient restClient = RestClient.builder()
            .requestFactory(new JdkClientHttpRequestFactory())
            .build();

    @LocalServerPort
    private int port;

    @BeforeEach
    void seedDocuments() {
        repository.deleteAll();
        repository.saveAll(List.of(
                new SimpleEntity(null, "apple"),
                new SimpleEntity(null, "banana"),
                new SimpleEntity(null, "grape")));
    }

    @Test
    void getsAllRecords() {
        ResponseEntity<SimpleDto[]> response = restClient.get().uri(url()).retrieve().toEntity(SimpleDto[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).extracting(SimpleDto::name)
                .containsExactlyInAnyOrder("apple", "banana", "grape");
    }

    @Test
    void getsRecordById() {
        String id = findId("banana");

        ResponseEntity<SimpleDto> response = restClient.get().uri(url() + "/" + id).retrieve().toEntity(SimpleDto.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(new SimpleDto(id, "banana"));
    }

    @Test
    void createsRecordAndReadsItBack() {
        ResponseEntity<SimpleDto> created = restClient.post().uri(url())
                .body(new SimpleDto("client-supplied-id", "coconut")).retrieve().toEntity(SimpleDto.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).isNotNull();
        SimpleDto saved = created.getBody();
        assertThat(ObjectId.isValid(saved.id())).isTrue();

        ResponseEntity<SimpleDto> readBack = restClient.get().uri(url() + "/" + saved.id())
                .retrieve().toEntity(SimpleDto.class);
        assertThat(readBack.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(readBack.getBody()).isEqualTo(saved);
        assertThat(repository.count()).isEqualTo(4);
    }

    @Test
    void updatesRecordByPathId() {
        String id = findId("banana");

        restClient.put().uri(url() + "/" + id).body(new SimpleDto("different-id", "coconut"))
                .retrieve().toBodilessEntity();

        ResponseEntity<SimpleDto> updated = restClient.get().uri(url() + "/" + id)
                .retrieve().toEntity(SimpleDto.class);
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updated.getBody()).isEqualTo(new SimpleDto(id, "coconut"));
        assertThat(repository.count()).isEqualTo(3);
    }

    @Test
    void patchesRecordByPathId() {
        String id = findId("banana");

        SimpleDto patched = restClient.patch().uri(url() + "/" + id)
                .body(new SimpleDto("different-id", "coconut")).retrieve().body(SimpleDto.class);

        assertThat(patched).isEqualTo(new SimpleDto(id, "coconut"));
        assertThat(repository.findById(id)).get()
                .extracting(SimpleEntity::getName)
                .isEqualTo("coconut");
    }

    @Test
    void deletesRecord() {
        String id = findId("banana");

        restClient.delete().uri(url() + "/" + id).retrieve().toBodilessEntity();

        assertThat(repository.findById(id)).isEmpty();
        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void searchesRecordsWithPaging() {
        String uri = UriComponentsBuilder.fromUriString(url() + "/search")
                .queryParam("page", 0)
                .queryParam("size", 2)
                .toUriString();

        ResponseEntity<String> response = restClient.get().uri(uri).retrieve().toEntity(String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonObject body = JsonParser.parseString(response.getBody()).getAsJsonObject();
        assertThat(body.getAsJsonArray("content")).hasSize(2);
        assertThat(body.get("totalElements").getAsInt()).isEqualTo(3);
    }

    @Test
    void searchesRecordsWithDefaultPaging() {
        ResponseEntity<String> response = restClient.get().uri(url() + "/search").retrieve().toEntity(String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonObject body = JsonParser.parseString(response.getBody()).getAsJsonObject();
        assertThat(body.getAsJsonArray("content")).hasSize(3);
        assertThat(body.get("totalElements").getAsInt()).isEqualTo(3);
    }

    @Test
    void missingRecordReturnsNotFound() {
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.get().uri(url() + "/{id}", new ObjectId().toHexString())
                        .retrieve().toEntity(SimpleDto.class));
    }

    @Test
    void missingRecordCannotBeUpdated() {
        String id = new ObjectId().toHexString();

        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.put().uri(url() + "/" + id).body(new SimpleDto(id, "coconut"))
                        .retrieve().toBodilessEntity());
    }

    @Test
    void missingRecordCannotBePatched() {
        String id = new ObjectId().toHexString();

        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.patch().uri(url() + "/" + id).body(new SimpleDto(id, "coconut"))
                        .retrieve().body(SimpleDto.class));
    }

    @Test
    void missingRecordCannotBeDeleted() {
        String id = new ObjectId().toHexString();

        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.delete().uri(url() + "/" + id).retrieve().toBodilessEntity());
    }

    @Test
    void rejectsInvalidRecordName() {
        assertThrows(HttpClientErrorException.BadRequest.class,
                () -> restClient.post().uri(url()).body(new SimpleDto(null, "ab"))
                        .retrieve().toEntity(SimpleDto.class));
    }

    private String findId(String name) {
        return repository.findAll().stream()
                .filter(entity -> entity.getName().equals(name))
                .map(SimpleEntity::getId)
                .findFirst()
                .orElseThrow();
    }

    private String url() {
        return "http://localhost:" + port + PATH;
    }
}
