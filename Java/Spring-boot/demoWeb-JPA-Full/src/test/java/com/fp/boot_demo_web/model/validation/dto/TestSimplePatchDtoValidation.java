package com.fp.boot_demo_web.model.validation.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.fp.boot_demo_web.model.dto.SimplePatchDto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

class TestSimplePatchDtoValidation {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validatesReplacementNameForPatchRequests() {
        assertThat(validator.validate(new SimplePatchDto("Updated name"))).isEmpty();
        assertThat(validator.validate(new SimplePatchDto(" ")))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name");
        assertThat(validator.validate(new SimplePatchDto("x".repeat(51))))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name");
    }
}
