package com.frapee.securitydemo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SecuritydemoApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void mainStartsTheApplicationWithoutAnEmbeddedServer() {
		SecuritydemoApplication.main(new String[] {
				"--spring.main.web-application-type=none",
				"--spring.main.banner-mode=off"
		});
	}

}
