package com.fp.boot_demo_web;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Smoke tests for the application context under the test profile. */
@SpringBootTest
@ActiveProfiles("test")
class BootDemoWebApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void mainStartsTheApplicationWithAnInMemoryDatabase() {
		BootDemoWebApplication.main(new String[] {
				"--spring.datasource.url=jdbc:h2:mem:producer-main;MODE=PostgreSQL",
				"--spring.datasource.username=sa",
				"--spring.datasource.password=",
				"--spring.jpa.hibernate.ddl-auto=create-drop",
				"--spring.main.web-application-type=none",
				"--spring.main.banner-mode=off"
		});
	}

}
