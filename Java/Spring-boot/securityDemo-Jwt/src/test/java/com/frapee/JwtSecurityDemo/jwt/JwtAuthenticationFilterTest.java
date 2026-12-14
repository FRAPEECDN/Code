package com.frapee.JwtSecurityDemo.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.core.userdetails.UserDetailsService;

class JwtAuthenticationFilterTest {

    @Test
    void continuesTheRequestWhenUserLookupFailsAfterTokenValidation() throws IOException, jakarta.servlet.ServletException {
        JwtService jwtService = org.mockito.Mockito.mock(JwtService.class);
        UserDetailsService userDetailsService = org.mockito.Mockito.mock(UserDetailsService.class);
        when(jwtService.validateJwtToken("signed-token")).thenReturn(true);
        when(jwtService.getUserNameFromJwtToken("signed-token")).thenReturn("missing-user");
        when(userDetailsService.loadUserByUsername("missing-user"))
                .thenThrow(new IllegalStateException("user record unavailable"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer signed-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        new JwtAuthenticationFilter(jwtService, userDetailsService).doFilter(request, response, chain);

        assertEquals(request, chain.getRequest());
        verify(userDetailsService).loadUserByUsername("missing-user");
    }
}
