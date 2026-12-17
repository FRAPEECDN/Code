package com.fp.resttestclient.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request and response representation for a simple record.
 *
 * @param id the generated record identifier, or {@code null} for create requests
 * @param name the record name, which must contain 3 to 50 characters
 */
public record RecordDto(
        Long id,
        @NotBlank(message = "Name cannot be blank")
        @Size(min = 3, max = 50, message = "Name must contain 3 to 50 characters")
        String name
) {
}
