package com.fp.boot_demo_web.integrated.RestTemplate;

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
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.fp.boot_demo_web.integrated.TestcontainersConfiguration;
import com.fp.boot_demo_web.model.dto.CourseDto;
import com.fp.boot_demo_web.model.dto.DepartmentDto;
import com.fp.boot_demo_web.model.enums.CourseLevel;
import com.fp.boot_demo_web.model.enums.DepartmentType;

/** Exercises department and course endpoints through a real HTTP server and PostgreSQL. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("it")
class DepartmentControllerRestTemplateIT {

    private static final String PATH = "/api/departments";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final RestTemplate restTemplate = new RestTemplate(new JdkClientHttpRequestFactory());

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

        ResponseEntity<DepartmentDto[]> all = restTemplate.getForEntity(url(), DepartmentDto[].class);
        assertEquals(HttpStatus.OK, all.getStatusCode());
        assertNotNull(all.getBody());
        assertEquals(2, all.getBody().length);

        ResponseEntity<DepartmentDto> found = restTemplate.getForEntity(
                url() + "/" + source.id(), DepartmentDto.class);
        assertEquals(HttpStatus.OK, found.getStatusCode());
        assertNotNull(found.getBody());
        assertEquals("Source Department", found.getBody().name());

        restTemplate.put(url() + "/" + source.id(),
                new DepartmentDto(source.id(), "Updated Source", DepartmentType.BUSINESS, Set.of()));
        ResponseEntity<DepartmentDto> updated = restTemplate.getForEntity(
                url() + "/" + source.id(), DepartmentDto.class);
        assertNotNull(updated.getBody());
        assertEquals("Updated Source", updated.getBody().name());

        CourseDto course = createCourse(source.id());
        ResponseEntity<CourseDto[]> sourceCourses = restTemplate.getForEntity(
                url() + "/" + source.id() + "/courses", CourseDto[].class);
        assertNotNull(sourceCourses.getBody());
        assertEquals(1, sourceCourses.getBody().length);

        ResponseEntity<CourseDto> createdCourse = restTemplate.getForEntity(
                url() + "/" + source.id() + "/courses/" + course.id(), CourseDto.class);
        assertNotNull(createdCourse.getBody());
        assertEquals("MOVE-101", createdCourse.getBody().code());

        restTemplate.put(url() + "/" + source.id() + "/courses/" + course.id(),
                new CourseDto(course.id(), "MOVE-201", "Moved Course", 200.0,
                        true, CourseLevel.INTERMEDIATE, target.id(), Set.of()));
        ResponseEntity<CourseDto> moved = restTemplate.getForEntity(
                url() + "/" + target.id() + "/courses/" + course.id(), CourseDto.class);
        assertNotNull(moved.getBody());
        assertEquals(target.id(), moved.getBody().departmentId());
        assertEquals("MOVE-201", moved.getBody().code());

        ResponseEntity<String> deleteCourse = restTemplate.exchange(
                url() + "/" + target.id() + "/courses/" + course.id(),
                HttpMethod.DELETE, null, String.class);
        assertEquals(HttpStatus.NO_CONTENT, deleteCourse.getStatusCode());
        restTemplate.delete(url() + "/" + target.id());
        restTemplate.delete(url() + "/" + source.id());
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restTemplate.getForEntity(url() + "/" + source.id(), DepartmentDto.class));
    }

    @Test
    void missingDepartmentReturnsNotFound() {
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restTemplate.getForEntity(url() + "/{id}", DepartmentDto.class, Integer.MAX_VALUE));
    }

    private DepartmentDto createDepartment(String name, DepartmentType type) {
        ResponseEntity<DepartmentDto> response = restTemplate.postForEntity(url(),
                new DepartmentDto(null, name, type, Set.of()), DepartmentDto.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        return response.getBody();
    }

    private CourseDto createCourse(int departmentId) {
        ResponseEntity<CourseDto> response = restTemplate.postForEntity(
                url() + "/" + departmentId + "/courses",
                new CourseDto(null, "MOVE-101", "Course to Move", 100.0,
                        true, CourseLevel.INTRODUCTORY, departmentId, Set.of()),
                CourseDto.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        return response.getBody();
    }

    private String url() {
        return "http://localhost:" + port + PATH;
    }
}
