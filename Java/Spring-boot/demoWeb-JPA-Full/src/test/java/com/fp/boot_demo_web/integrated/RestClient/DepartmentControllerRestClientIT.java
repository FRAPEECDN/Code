package com.fp.boot_demo_web.integrated.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import com.fp.boot_demo_web.integrated.TestcontainersConfiguration;
import com.fp.boot_demo_web.model.dto.CourseDto;
import com.fp.boot_demo_web.model.dto.DepartmentDto;
import com.fp.boot_demo_web.model.enums.CourseLevel;
import com.fp.boot_demo_web.model.enums.DepartmentType;

/** Exercises department and course endpoints through a real HTTP server and PostgreSQL. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("it")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DepartmentControllerRestClientIT {

    private static final String PATH = "/api/departments";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RestClient restClient = RestClient.builder()
            .requestFactory(new JdkClientHttpRequestFactory())
            .build();

    @LocalServerPort
    private int port;

    @BeforeEach
    void clearAcademicTables() {
        jdbcTemplate.update("DELETE FROM student_course");
        jdbcTemplate.update("DELETE FROM student_profile");
        jdbcTemplate.update("DELETE FROM course");
        jdbcTemplate.update("DELETE FROM student");
        jdbcTemplate.update("DELETE FROM department");
    }

    @Test
    void createsUpdatesMovesAndDeletesDepartmentCourses() {
        DepartmentDto source = createDepartment("Source Department", DepartmentType.SCIENCE);
        DepartmentDto target = createDepartment("Target Department", DepartmentType.ARTS);

        ResponseEntity<DepartmentDto[]> all = restClient.get().uri(url()).retrieve().toEntity(DepartmentDto[].class);
        assertEquals(HttpStatus.OK, all.getStatusCode());
        assertNotNull(all.getBody());
        assertEquals(2, all.getBody().length);

        ResponseEntity<DepartmentDto> found = restClient.get().uri(url() + "/" + source.id())
                .retrieve().toEntity(DepartmentDto.class);
        assertEquals(HttpStatus.OK, found.getStatusCode());
        assertNotNull(found.getBody());
        assertEquals("Source Department", found.getBody().name());

        restClient.put().uri(url() + "/" + source.id())
                .body(new DepartmentDto(source.id(), "Updated Source", DepartmentType.BUSINESS, Set.of()))
                .retrieve().toBodilessEntity();
        ResponseEntity<DepartmentDto> updated = restClient.get().uri(url() + "/" + source.id())
                .retrieve().toEntity(DepartmentDto.class);
        assertNotNull(updated.getBody());
        assertEquals("Updated Source", updated.getBody().name());

        CourseDto course = createCourse(source.id());
        ResponseEntity<CourseDto[]> sourceCourses = restClient.get()
                .uri(url() + "/" + source.id() + "/courses")
                .retrieve().toEntity(CourseDto[].class);
        assertNotNull(sourceCourses.getBody());
        assertEquals(1, sourceCourses.getBody().length);

        ResponseEntity<CourseDto> createdCourse = restClient.get()
                .uri(url() + "/" + source.id() + "/courses/" + course.id())
                .retrieve().toEntity(CourseDto.class);
        assertNotNull(createdCourse.getBody());
        assertEquals("MOVE-101", createdCourse.getBody().code());

        restClient.put().uri(url() + "/" + source.id() + "/courses/" + course.id())
                .body(new CourseDto(course.id(), "MOVE-201", "Moved Course", 200.0,
                        true, CourseLevel.INTERMEDIATE, target.id(), Set.of()))
                .retrieve().toBodilessEntity();
        ResponseEntity<CourseDto> moved = restClient.get()
                .uri(url() + "/" + target.id() + "/courses/" + course.id())
                .retrieve().toEntity(CourseDto.class);
        assertNotNull(moved.getBody());
        assertEquals(target.id(), moved.getBody().departmentId());
        assertEquals("MOVE-201", moved.getBody().code());

        ResponseEntity<String> deleteCourse = restClient.delete()
                .uri(url() + "/" + target.id() + "/courses/" + course.id())
                .retrieve().toEntity(String.class);
        assertEquals(HttpStatus.NO_CONTENT, deleteCourse.getStatusCode());
        restClient.delete().uri(url() + "/" + target.id()).retrieve().toBodilessEntity();
        restClient.delete().uri(url() + "/" + source.id()).retrieve().toBodilessEntity();
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.get().uri(url() + "/" + source.id())
                        .retrieve().toEntity(DepartmentDto.class));
    }

    @Test
    void missingDepartmentReturnsNotFound() {
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.get().uri(url() + "/{id}", Integer.MAX_VALUE)
                        .retrieve().toEntity(DepartmentDto.class));
    }

    private DepartmentDto createDepartment(String name, DepartmentType type) {
        ResponseEntity<DepartmentDto> response = restClient.post().uri(url())
                .body(new DepartmentDto(null, name, type, Set.of()))
                .retrieve().toEntity(DepartmentDto.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        return response.getBody();
    }

    private CourseDto createCourse(int departmentId) {
        ResponseEntity<CourseDto> response = restClient.post()
                .uri(url() + "/" + departmentId + "/courses")
                .body(
                new CourseDto(null, "MOVE-101", "Course to Move", 100.0,
                        true, CourseLevel.INTRODUCTORY, departmentId, Set.of()))
                .retrieve().toEntity(CourseDto.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        return response.getBody();
    }

    private String url() {
        return "http://localhost:" + port + PATH;
    }
}
