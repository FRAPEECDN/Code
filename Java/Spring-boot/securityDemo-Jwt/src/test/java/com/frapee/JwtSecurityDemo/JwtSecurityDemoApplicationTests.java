package com.frapee.JwtSecurityDemo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class JwtSecurityDemoApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void mainStartsTheApplicationWithoutAnEmbeddedServer() {
		JwtSecurityDemoApplication.main(new String[] {
				"--spring.main.web-application-type=none",
				"--spring.main.banner-mode=off"
		});
	}

}
