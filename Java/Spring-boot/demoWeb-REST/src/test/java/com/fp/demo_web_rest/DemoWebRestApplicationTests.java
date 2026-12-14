package com.fp.demo_web_rest;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DemoWebRestApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void mainStartsTheApplicationWithoutAnEmbeddedServer() {
		DemoWebRestApplication.main(new String[] {
				"--spring.main.web-application-type=none",
				"--spring.main.banner-mode=off"
		});
	}
}
