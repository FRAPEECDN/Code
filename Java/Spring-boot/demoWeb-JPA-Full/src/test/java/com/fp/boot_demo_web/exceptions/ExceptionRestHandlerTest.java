package com.fp.boot_demo_web.exceptions;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;

class ExceptionRestHandlerTest {

    @Test
    void mapsServiceFailuresToInternalServerError() {
        var response = new ExceptionRestHandler().handleServiceError(
                new GeneralServiceException(), new ServletWebRequest(new MockHttpServletRequest()));

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody()).isEqualTo("Server error");
    }
}
