package com.fp.demo_web_rest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DemoWebRestApplication {

	public static void main(String[] args) {
		SpringApplication.run(DemoWebRestApplication.class, args);
	}
}
