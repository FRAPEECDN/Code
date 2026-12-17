package com.fp.kafkaoutbox.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecordDto(
        Long id,
        @NotBlank @Size(min = 3, max = 50) String name
) {
}
