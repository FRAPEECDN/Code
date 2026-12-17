package com.fp.amqp10;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.amqp.listener.auto-startup=false")
class DemoWebAmqp10ApplicationTests {

	@Test
	void contextLoads() {
	}

}
