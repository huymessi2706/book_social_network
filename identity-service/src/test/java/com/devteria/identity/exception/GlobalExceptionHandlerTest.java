package com.devteria.identity.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void appException_isMappedToItsErrorCodeAndHttpStatus() {
        var response = handler.handlingAppException(new AppException(ErrorCode.USER_NOT_EXISTED));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().getCode()).isEqualTo(1005);
        assertThat(response.getBody().getMessage()).isEqualTo("User not existed");
    }

    @Test
    void unexpectedException_isMappedToUncategorizedError() {
        var response = handler.handlingRuntimeException(new RuntimeException("boom"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getCode()).isEqualTo(9999);
    }

    @Test
    void accessDenied_isMappedToForbidden() {
        var response = handler.handlingAccessDeniedException(new AccessDeniedException("no"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().getCode()).isEqualTo(1007);
    }
}
