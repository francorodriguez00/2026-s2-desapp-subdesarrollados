package com.furbo.unit.security;

import com.furbo.security.CorrelationIdFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void testValidCorrelationIdIsPreserved() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Correlation-Id", "my-custom-id-123");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {
            assertThat(MDC.get("correlationId")).isEqualTo("my-custom-id-123");
        };

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("X-Correlation-Id")).isEqualTo("my-custom-id-123");
    }

    @Test
    void testInvalidCorrelationIdIsDiscardedAndNewGenerated() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Correlation-Id", "invalid/id/with/special/chars!!");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {
            String corrId = MDC.get("correlationId");
            assertThat(corrId).isNotNull();
            assertThat(corrId).isNotEqualTo("invalid/id/with/special/chars!!");
        };

        filter.doFilter(request, response, chain);

        String respHeader = response.getHeader("X-Correlation-Id");
        assertThat(respHeader).isNotNull();
        assertThat(respHeader).isNotEqualTo("invalid/id/with/special/chars!!");
    }

    @Test
    void testMissingCorrelationIdGeneratesNew() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {
            assertThat(MDC.get("correlationId")).isNotNull();
        };

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("X-Correlation-Id")).isNotNull();
    }
}
