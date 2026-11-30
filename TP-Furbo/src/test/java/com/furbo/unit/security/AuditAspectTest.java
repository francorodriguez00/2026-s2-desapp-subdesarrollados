package com.furbo.unit.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.furbo.security.AuditAspect;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.MockitoAnnotations;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AuditAspectTest {

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private AuditAspect auditAspect;

    private AutoCloseable closeable;

    @BeforeEach
    void setUp() {
        closeable = MockitoAnnotations.openMocks(this);
    }

    @AfterEach
    void tearDown() throws Exception {
        SecurityContextHolder.clearContext();
        if (closeable != null) {
            closeable.close();
        }
    }

    @Test
    void testAuditAspectSuccess() throws Throwable {
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        when(signature.getDeclaringType()).thenReturn((Class) AuditAspectTest.class);
        when(signature.getName()).thenReturn("testMethod");
        when(pjp.getSignature()).thenReturn(signature);
        when(pjp.getArgs()).thenReturn(new Object[]{Map.of("password", "secret123", "token", "jwt-xyz", "email", "test@test.com")});
        when(pjp.proceed()).thenReturn("OK");

        Object result = auditAspect.auditControllerCall(pjp);

        assertThat(result).isEqualTo("OK");
    }

    @Test
    void testAuditAspectRethrowsExceptionWithoutAlteration() throws Throwable {
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        when(signature.getDeclaringType()).thenReturn((Class) AuditAspectTest.class);
        when(signature.getName()).thenReturn("testMethod");
        when(pjp.getSignature()).thenReturn(signature);
        when(pjp.getArgs()).thenReturn(new Object[]{});
        RuntimeException ex = new RuntimeException("Original error");
        when(pjp.proceed()).thenThrow(ex);

        assertThatThrownBy(() -> auditAspect.auditControllerCall(pjp))
                .isSameAs(ex)
                .hasMessage("Original error");
    }
}
