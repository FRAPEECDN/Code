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
import com.fp.boot_demo_web.model.enums.CourseLevel;
import com.fp.boot_demo_web.model.enums.DepartmentType;
import com.google.gson.Gson;

/** Exercises department and course routes with MockMvc and PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("it")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DepartmentControllerMockMvcIT {

    private static final String PATH = "/api/departments";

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
    void createsUpdatesMovesAndDeletesDepartmentCourses() throws Exception {
        DepartmentDto source = createDepartment("Source Department", DepartmentType.SCIENCE);
        DepartmentDto target = createDepartment("Target Department", DepartmentType.ARTS);

        mockMvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", equalTo(2)));
        mockMvc.perform(get(PATH + "/{departmentId}", source.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", equalTo("Source Department")));

        mockMvc.perform(put(PATH + "/{departmentId}", source.id())
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(new DepartmentDto(source.id(), "Updated Source",
                        DepartmentType.BUSINESS, Set.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", equalTo("Updated Source")))
                .andExpect(jsonPath("$.type", equalTo("BUSINESS")));

        CourseDto course = createCourse(source.id(), "MOVE-101");
        mockMvc.perform(get(PATH + "/{departmentId}/courses", source.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", equalTo(1)));
        mockMvc.perform(get(PATH + "/{departmentId}/courses/{courseId}", source.id(), course.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", equalTo("MOVE-101")));

        mockMvc.perform(put(PATH + "/{departmentId}/courses/{courseId}", source.id(), course.id())
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(new CourseDto(course.id(), "MOVE-201", "Moved Course",
                        200.0, true, CourseLevel.INTERMEDIATE, target.id(), Set.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.departmentId", equalTo(target.id())))
                .andExpect(jsonPath("$.code", equalTo("MOVE-201")));

        mockMvc.perform(get(PATH + "/{departmentId}/courses", source.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", equalTo(0)));
        mockMvc.perform(get(PATH + "/{departmentId}", target.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courseIds[0]", equalTo(course.id())));
        mockMvc.perform(delete(PATH + "/{departmentId}", target.id()))
                .andExpect(status().isConflict());

        mockMvc.perform(delete(PATH + "/{departmentId}/courses/{courseId}", target.id(), course.id()))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete(PATH + "/{departmentId}", target.id()))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete(PATH + "/{departmentId}", source.id()))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(PATH + "/{departmentId}", source.id()))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsCoursesWithMismatchedDepartmentAndUnknownDepartments() throws Exception {
        DepartmentDto department = createDepartment("Course Owner", DepartmentType.SCIENCE);
        DepartmentDto otherDepartment = createDepartment("Other Department", DepartmentType.ARTS);

        mockMvc.perform(post(PATH + "/{departmentId}/courses", department.id())
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(new CourseDto(null, "BAD-101", "Mismatched Course",
                        100.0, true, CourseLevel.INTRODUCTORY, otherDepartment.id(), Set.of()))))
                .andExpect(status().isConflict());

        mockMvc.perform(get(PATH + "/{departmentId}", Integer.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    private DepartmentDto createDepartment(String name, DepartmentType type) throws Exception {
        String response = mockMvc.perform(post(PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(new DepartmentDto(null, name, type, Set.of()))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return gson.fromJson(response, DepartmentDto.class);
    }

    private CourseDto createCourse(int departmentId, String code) throws Exception {
        String response = mockMvc.perform(post(PATH + "/{departmentId}/courses", departmentId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(gson.toJson(new CourseDto(null, code, code + " Foundations",
                        100.0, true, CourseLevel.INTRODUCTORY, departmentId, Set.of()))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return gson.fromJson(response, CourseDto.class);
    }
}
