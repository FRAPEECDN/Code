package com.fp.boot_demo_web.exceptions;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;

class ExceptionRestHandlerTest {

    @Test
    void mapsIllegalStateToConflict() {
        var request = new ServletWebRequest(new MockHttpServletRequest());

        var response = new ExceptionRestHandler().handleConflict(new IllegalStateException("invalid state"), request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Internal conflict happened.", response.getBody());
    }
}
