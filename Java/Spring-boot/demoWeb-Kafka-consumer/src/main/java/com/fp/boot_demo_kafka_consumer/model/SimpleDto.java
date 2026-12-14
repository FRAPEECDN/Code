package com.fp.boot_demo_kafka_consumer.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SimpleDto(
        int id,
        @NotBlank @Size(min = 3, max = 50) String name) {
}
