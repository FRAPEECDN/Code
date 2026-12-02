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
import com.fp.boot_demo_web.model.dto.StudentDto;
import com.fp.boot_demo_web.model.dto.StudentProfileDto;
import com.fp.boot_demo_web.model.enums.CourseLevel;
import com.fp.boot_demo_web.model.enums.DepartmentType;

/** Exercises student endpoints through a real HTTP server and PostgreSQL. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("it")
class StudentControllerRestTemplateIT {

    private static final String PATH = "/api/students";
    private static final String DEPARTMENTS = "/api/departments";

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
    void managesStudentRegistrationsAndProfileThroughHttp() {
        DepartmentDto department = createDepartment();
        CourseDto course = createCourse(department.id());
        StudentDto student = createStudent();

        ResponseEntity<StudentDto[]> all = restTemplate.getForEntity(url(), StudentDto[].class);
        assertEquals(HttpStatus.OK, all.getStatusCode());
        assertNotNull(all.getBody());
        assertEquals(1, all.getBody().length);

        ResponseEntity<StudentDto> found = restTemplate.getForEntity(
                url() + "/" + student.id(), StudentDto.class);
        assertEquals(HttpStatus.OK, found.getStatusCode());
        assertNotNull(found.getBody());
        assertEquals("Alex Student", found.getBody().name());

        restTemplate.put(url() + "/" + student.id(),
                new StudentDto(student.id(), "Alex Morgan", 2, false, null, Set.of()));
        ResponseEntity<StudentDto> updated = restTemplate.getForEntity(
                url() + "/" + student.id(), StudentDto.class);
        assertNotNull(updated.getBody());
        assertEquals("Alex Morgan", updated.getBody().name());
        assertEquals(2, updated.getBody().academicYear());

        ResponseEntity<StudentDto> registered = restTemplate.postForEntity(
                url() + "/" + student.id() + "/courses/" + course.id(), null, StudentDto.class);
        assertEquals(HttpStatus.OK, registered.getStatusCode());
        assertNotNull(registered.getBody());
        assertEquals(Set.of(course.id()), registered.getBody().courseIds());

        ResponseEntity<CourseDto> registeredCourse = restTemplate.getForEntity(
                departmentsUrl() + "/" + department.id() + "/courses/" + course.id(), CourseDto.class);
        assertNotNull(registeredCourse.getBody());
        assertEquals(Set.of(student.id()), registeredCourse.getBody().studentIds());

        ResponseEntity<StudentProfileDto> createdProfile = restTemplate.postForEntity(
                url() + "/" + student.id() + "/profile",
                new StudentProfileDto(null, "alex@example.test", "555-0100", student.id()),
                StudentProfileDto.class);
        assertEquals(HttpStatus.CREATED, createdProfile.getStatusCode());
        assertNotNull(createdProfile.getBody());
        assertEquals("alex@example.test", createdProfile.getBody().email());
        int profileId = createdProfile.getBody().id();

        ResponseEntity<StudentProfileDto> foundProfile = restTemplate.getForEntity(
                url() + "/" + student.id() + "/profile", StudentProfileDto.class);
        assertNotNull(foundProfile.getBody());
        assertEquals(profileId, foundProfile.getBody().id());

        restTemplate.put(url() + "/" + student.id() + "/profile",
                new StudentProfileDto(profileId, "alex.updated@example.test", null, student.id()));
        ResponseEntity<StudentProfileDto> updatedProfile = restTemplate.getForEntity(
                url() + "/" + student.id() + "/profile", StudentProfileDto.class);
        assertNotNull(updatedProfile.getBody());
        assertEquals("alex.updated@example.test", updatedProfile.getBody().email());

        ResponseEntity<String> deletedProfile = restTemplate.exchange(
                url() + "/" + student.id() + "/profile", HttpMethod.DELETE, null, String.class);
        assertEquals(HttpStatus.NO_CONTENT, deletedProfile.getStatusCode());
        ResponseEntity<StudentDto> deregistered = restTemplate.exchange(
                url() + "/" + student.id() + "/courses/" + course.id(),
                HttpMethod.DELETE, null, StudentDto.class);
        assertEquals(HttpStatus.OK, deregistered.getStatusCode());
        assertNotNull(deregistered.getBody());
        assertEquals(Set.of(), deregistered.getBody().courseIds());

        ResponseEntity<String> deletedStudent = restTemplate.exchange(
                url() + "/" + student.id(), HttpMethod.DELETE, null, String.class);
        assertEquals(HttpStatus.NO_CONTENT, deletedStudent.getStatusCode());
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restTemplate.getForEntity(url() + "/" + student.id(), StudentDto.class));
    }

    @Test
    void missingStudentReturnsNotFound() {
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restTemplate.getForEntity(url() + "/{id}", StudentDto.class, Integer.MAX_VALUE));
    }

    private DepartmentDto createDepartment() {
        ResponseEntity<DepartmentDto> response = restTemplate.postForEntity(
                departmentsUrl(),
                new DepartmentDto(null, "Student Department", DepartmentType.SCIENCE, Set.of()),
                DepartmentDto.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        return response.getBody();
    }

    private CourseDto createCourse(int departmentId) {
        ResponseEntity<CourseDto> response = restTemplate.postForEntity(
                departmentsUrl() + "/" + departmentId + "/courses",
                new CourseDto(null, "STU-101", "Student Foundations", 100.0,
                        true, CourseLevel.INTRODUCTORY, departmentId, Set.of()),
                CourseDto.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        return response.getBody();
    }

    private StudentDto createStudent() {
        ResponseEntity<StudentDto> response = restTemplate.postForEntity(url(),
                new StudentDto(null, "Alex Student", 1, true, null, Set.of()), StudentDto.class);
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
