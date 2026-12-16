package com.fp.boot_demo_web.integrated.Mcv;

import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import com.fp.boot_demo_web.integrated.TestcontainersConfiguration;
import com.fp.boot_demo_web.model.dto.CourseDto;
import com.fp.boot_demo_web.model.dto.DepartmentDto;
import com.fp.boot_demo_web.model.dto.StudentDto;
import com.fp.boot_demo_web.model.dto.StudentProfileDto;
import com.fp.boot_demo_web.model.enums.CourseLevel;
import com.fp.boot_demo_web.model.enums.DepartmentType;
import com.google.gson.Gson;

/** Exercises student, registration, and profile routes with MockMvc and PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("it")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class StudentControllerMockMvcIT {

    private static final String PATH = "/api/students";
    private static final String DEPARTMENTS = "/api/departments";

    private final Gson gson = new Gson();

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void clearAcademicTables() {
        jdbcTemplate.update("DELETE FROM student_course");
        jdbcTemplate.update("DELETE FROM student_profile");
        jdbcTemplate.update("DELETE FROM course");
        jdbcTemplate.update("DELETE FROM student");
        jdbcTemplate.update("DELETE FROM department");
    }

    @Test
    void managesStudentRegistrationsAndProfileThroughHttp() throws Exception {
        DepartmentDto department = createDepartment();
        CourseDto course = createCourse(department.id());
        StudentDto student = createStudent();

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", equalTo(1)));
        mockMvc.perform(get(PATH + "/{studentId}", student.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", equalTo("Alex Student")))
                .andExpect(jsonPath("$.academicYear", equalTo(1)));

        mockMvc.perform(put(PATH + "/{studentId}", student.id())
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(new StudentDto(student.id(), "Alex Morgan", 2, false,
                        null, Set.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", equalTo("Alex Morgan")))
                .andExpect(jsonPath("$.academicYear", equalTo(2)));

        mockMvc.perform(post(PATH + "/{studentId}/courses/{courseId}", student.id(), course.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseIds[0]", equalTo(course.id())));
        mockMvc.perform(get(DEPARTMENTS + "/{departmentId}/courses/{courseId}",
                department.id(), course.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentIds[0]", equalTo(student.id())));

        StudentProfileDto profile = new StudentProfileDto(null, "alex@example.test", "555-0100", student.id());
        String profileJson = mockMvc.perform(post(PATH + "/{studentId}/profile", student.id())
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(profile)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email", equalTo("alex@example.test")))
                .andReturn()
                .getResponse()
                .getContentAsString();
        StudentProfileDto createdProfile = gson.fromJson(profileJson, StudentProfileDto.class);

        mockMvc.perform(get(PATH + "/{studentId}/profile", student.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", equalTo(createdProfile.id())));
        mockMvc.perform(put(PATH + "/{studentId}/profile", student.id())
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(new StudentProfileDto(createdProfile.id(),
                        "alex.updated@example.test", null, student.id()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", equalTo("alex.updated@example.test")));
        mockMvc.perform(delete(PATH + "/{studentId}/profile", student.id()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete(PATH + "/{studentId}/courses/{courseId}", student.id(), course.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseIds").isEmpty());
        mockMvc.perform(delete(PATH + "/{studentId}", student.id()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(PATH + "/{studentId}", student.id()))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsProfileOwnedByAnotherStudentAndUnknownStudent() throws Exception {
        StudentDto student = createStudent();

        mockMvc.perform(post(PATH + "/{studentId}/profile", student.id())
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(new StudentProfileDto(null, "wrong@example.test",
                        null, student.id() + 1))))
                .andExpect(status().isConflict());

        mockMvc.perform(get(PATH + "/{studentId}", Integer.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    private DepartmentDto createDepartment() throws Exception {
        String response = mockMvc.perform(post(DEPARTMENTS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(new DepartmentDto(null, "Student Department",
                        DepartmentType.SCIENCE, Set.of()))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return gson.fromJson(response, DepartmentDto.class);
    }

    private CourseDto createCourse(int departmentId) throws Exception {
        String response = mockMvc.perform(post(DEPARTMENTS + "/{departmentId}/courses", departmentId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(new CourseDto(null, "STU-101", "Student Foundations",
                        100.0, true, CourseLevel.INTRODUCTORY, departmentId, Set.of()))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return gson.fromJson(response, CourseDto.class);
    }

    private StudentDto createStudent() throws Exception {
        String response = mockMvc.perform(post(PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(new StudentDto(null, "Alex Student", 1, true,
                        null, Set.of()))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return gson.fromJson(response, StudentDto.class);
    }
}
