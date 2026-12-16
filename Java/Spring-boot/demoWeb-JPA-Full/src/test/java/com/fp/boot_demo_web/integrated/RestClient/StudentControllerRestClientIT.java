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
import com.fp.boot_demo_web.model.dto.StudentDto;
import com.fp.boot_demo_web.model.dto.StudentProfileDto;
import com.fp.boot_demo_web.model.enums.CourseLevel;
import com.fp.boot_demo_web.model.enums.DepartmentType;

/** Exercises student endpoints through a real HTTP server and PostgreSQL. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("it")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class StudentControllerRestClientIT {

    private static final String PATH = "/api/students";
    private static final String DEPARTMENTS = "/api/departments";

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
    void managesStudentRegistrationsAndProfileThroughHttp() {
        DepartmentDto department = createDepartment();
        CourseDto course = createCourse(department.id());
        StudentDto student = createStudent();

        ResponseEntity<StudentDto[]> all = restClient.get().uri(url()).retrieve().toEntity(StudentDto[].class);
        assertEquals(HttpStatus.OK, all.getStatusCode());
        assertNotNull(all.getBody());
        assertEquals(1, all.getBody().length);

        ResponseEntity<StudentDto> found = restClient.get().uri(url() + "/" + student.id())
                .retrieve().toEntity(StudentDto.class);
        assertEquals(HttpStatus.OK, found.getStatusCode());
        assertNotNull(found.getBody());
        assertEquals("Alex Student", found.getBody().name());

        restClient.put().uri(url() + "/" + student.id())
                .body(new StudentDto(student.id(), "Alex Morgan", 2, false, null, Set.of()))
                .retrieve().toBodilessEntity();
        ResponseEntity<StudentDto> updated = restClient.get().uri(url() + "/" + student.id())
                .retrieve().toEntity(StudentDto.class);
        assertNotNull(updated.getBody());
        assertEquals("Alex Morgan", updated.getBody().name());
        assertEquals(2, updated.getBody().academicYear());

        ResponseEntity<StudentDto> registered = restClient.post()
                .uri(url() + "/" + student.id() + "/courses/" + course.id())
                .retrieve().toEntity(StudentDto.class);
        assertEquals(HttpStatus.OK, registered.getStatusCode());
        assertNotNull(registered.getBody());
        assertEquals(Set.of(course.id()), registered.getBody().courseIds());

        ResponseEntity<CourseDto> registeredCourse = restClient.get()
                .uri(departmentsUrl() + "/" + department.id() + "/courses/" + course.id())
                .retrieve().toEntity(CourseDto.class);
        assertNotNull(registeredCourse.getBody());
        assertEquals(Set.of(student.id()), registeredCourse.getBody().studentIds());

        ResponseEntity<StudentProfileDto> createdProfile = restClient.post()
                .uri(url() + "/" + student.id() + "/profile")
                .body(new StudentProfileDto(null, "alex@example.test", "555-0100", student.id()))
                .retrieve().toEntity(StudentProfileDto.class);
        assertEquals(HttpStatus.CREATED, createdProfile.getStatusCode());
        assertNotNull(createdProfile.getBody());
        assertEquals("alex@example.test", createdProfile.getBody().email());
        int profileId = createdProfile.getBody().id();

        ResponseEntity<StudentProfileDto> foundProfile = restClient.get()
                .uri(url() + "/" + student.id() + "/profile")
                .retrieve().toEntity(StudentProfileDto.class);
        assertNotNull(foundProfile.getBody());
        assertEquals(profileId, foundProfile.getBody().id());

        restClient.put().uri(url() + "/" + student.id() + "/profile")
                .body(new StudentProfileDto(profileId, "alex.updated@example.test", null, student.id()))
                .retrieve().toBodilessEntity();
        ResponseEntity<StudentProfileDto> updatedProfile = restClient.get()
                .uri(url() + "/" + student.id() + "/profile")
                .retrieve().toEntity(StudentProfileDto.class);
        assertNotNull(updatedProfile.getBody());
        assertEquals("alex.updated@example.test", updatedProfile.getBody().email());

        ResponseEntity<String> deletedProfile = restClient.delete()
                .uri(url() + "/" + student.id() + "/profile").retrieve().toEntity(String.class);
        assertEquals(HttpStatus.NO_CONTENT, deletedProfile.getStatusCode());
        ResponseEntity<StudentDto> deregistered = restClient.delete()
                .uri(url() + "/" + student.id() + "/courses/" + course.id())
                .retrieve().toEntity(StudentDto.class);
        assertEquals(HttpStatus.OK, deregistered.getStatusCode());
        assertNotNull(deregistered.getBody());
        assertEquals(Set.of(), deregistered.getBody().courseIds());

        ResponseEntity<String> deletedStudent = restClient.delete()
                .uri(url() + "/" + student.id()).retrieve().toEntity(String.class);
        assertEquals(HttpStatus.NO_CONTENT, deletedStudent.getStatusCode());
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.get().uri(url() + "/" + student.id()).retrieve().toEntity(StudentDto.class));
    }

    @Test
    void missingStudentReturnsNotFound() {
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restClient.get().uri(url() + "/{id}", Integer.MAX_VALUE)
                        .retrieve().toEntity(StudentDto.class));
    }

    private DepartmentDto createDepartment() {
        ResponseEntity<DepartmentDto> response = restClient.post().uri(departmentsUrl())
                .body(new DepartmentDto(null, "Student Department", DepartmentType.SCIENCE, Set.of()))
                .retrieve().toEntity(DepartmentDto.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        return response.getBody();
    }

    private CourseDto createCourse(int departmentId) {
        ResponseEntity<CourseDto> response = restClient.post()
                .uri(departmentsUrl() + "/" + departmentId + "/courses")
                .body(new CourseDto(null, "STU-101", "Student Foundations", 100.0,
                        true, CourseLevel.INTRODUCTORY, departmentId, Set.of()))
                .retrieve().toEntity(CourseDto.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        return response.getBody();
    }

    private StudentDto createStudent() {
        ResponseEntity<StudentDto> response = restClient.post().uri(url())
                .body(new StudentDto(null, "Alex Student", 1, true, null, Set.of()))
                .retrieve().toEntity(StudentDto.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        return response.getBody();
    }

    private String url() {
        return "http://localhost:" + port + PATH;
    }

    private String departmentsUrl() {
        return "http://localhost:" + port + DEPARTMENTS;
    }
}
