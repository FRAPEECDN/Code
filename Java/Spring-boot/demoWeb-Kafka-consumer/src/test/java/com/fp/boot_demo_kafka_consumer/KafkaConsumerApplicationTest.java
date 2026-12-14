package com.fp.boot_demo_kafka_consumer;

import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

class KafkaConsumerApplicationTest {

    @Test
    void mainDelegatesStartupToSpringApplication() {
        String[] args = {"--server.port=0"};

        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            KafkaConsumerApplication.main(args);

            springApplication.verify(() -> SpringApplication.run(KafkaConsumerApplication.class, args));
        }
    }
}
