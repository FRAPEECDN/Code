package com.fp.kafkaoutbox;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DemoWebKafkaOutboxApplication {

	public static void main(String[] args) {
		SpringApplication.run(DemoWebKafkaOutboxApplication.class, args);
	}

}
