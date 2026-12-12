package com.devteria.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.devteria.identity.dto.request.AuthenticationRequest;
import com.devteria.identity.dto.request.IntrospectRequest;
import com.devteria.identity.dto.request.LogoutRequest;
import com.devteria.identity.dto.request.RefreshRequest;
import com.devteria.identity.entity.InvalidatedToken;
import com.devteria.identity.entity.Permission;
import com.devteria.identity.entity.Role;
import com.devteria.identity.entity.User;
import com.devteria.identity.exception.AppException;
import com.devteria.identity.exception.ErrorCode;
import com.devteria.identity.repository.InvalidatedTokenRepository;
import com.devteria.identity.repository.UserRepository;
import com.nimbusds.jwt.SignedJWT;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    // HS512 needs a secret of at least 512 bits
    private static final String SIGNER_KEY = "0123456789012345678901234567890123456789012345678901234567890123456789";

    @Mock
    UserRepository userRepository;

    @Mock
    InvalidatedTokenRepository invalidatedTokenRepository;

    AuthenticationService authenticationService;
    User user;

    @BeforeEach
    void setUp() {
        authenticationService = new AuthenticationService(userRepository, invalidatedTokenRepository);
        ReflectionTestUtils.setField(authenticationService, "signerKey", SIGNER_KEY);

        Role admin = Role.builder()
                .name("ADMIN")
                .permissions(Set.of(Permission.builder().name("USER_DELETE").build()))
                .build();
        user = User.builder()
                .id("u-1")
                .username("john")
                .password(new BCryptPasswordEncoder(10).encode("secret123"))
                .roles(Set.of(admin))
                .build();
    }

    private String loginAndGetToken() {
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        return authenticationService
                .authenticate(new AuthenticationRequest("john", "secret123"))
                .getToken();
    }

    @Test
    void authenticate_validCredentials_returnsSignedJwtWithRolesAndPermissionsInScope() throws Exception {
        String token = loginAndGetToken();

        var claims = SignedJWT.parse(token).getJWTClaimsSet();
        assertThat(claims.getSubject()).isEqualTo("u-1");
        assertThat((String) claims.getClaim("scope")).contains("ROLE_ADMIN").contains("USER_DELETE");
        assertThat(claims.getExpirationTime()).isAfter(claims.getIssueTime());
    }

    @Test
    void authenticate_wrongPassword_throwsUnauthenticated() {
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authenticationService.authenticate(new AuthenticationRequest("john", "wrong")))
                .isInstanceOfSatisfying(
                        AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.UNAUTHENTICATED));
    }

    @Test
    void authenticate_unknownUser_throwsUserNotExisted() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authenticationService.authenticate(new AuthenticationRequest("ghost", "x")))
                .isInstanceOfSatisfying(
                        AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_EXISTED));
    }

    @Test
    void introspect_freshToken_isValid() throws Exception {
        String token = loginAndGetToken();
        when(invalidatedTokenRepository.existsById(anyString())).thenReturn(false);

        assertThat(authenticationService
                        .introspect(new IntrospectRequest(token))
                        .isValid())
                .isTrue();
    }

    @Test
    void introspect_revokedToken_isInvalid() throws Exception {
        String token = loginAndGetToken();
        when(invalidatedTokenRepository.existsById(anyString())).thenReturn(true);

        assertThat(authenticationService
                        .introspect(new IntrospectRequest(token))
                        .isValid())
                .isFalse();
    }

    @Test
    void introspect_tokenSignedWithDifferentKey_isInvalid() throws Exception {
        String token = loginAndGetToken();
        ReflectionTestUtils.setField(authenticationService, "signerKey", SIGNER_KEY.replace('0', '9'));

        assertThat(authenticationService
                        .introspect(new IntrospectRequest(token))
                        .isValid())
                .isFalse();
    }

    @Test
    void logout_validToken_storesItsIdAsInvalidated() throws Exception {
        String token = loginAndGetToken();
        when(invalidatedTokenRepository.existsById(anyString())).thenReturn(false);

        authenticationService.logout(new LogoutRequest(token));

        ArgumentCaptor<InvalidatedToken> saved = ArgumentCaptor.forClass(InvalidatedToken.class);
        verify(invalidatedTokenRepository).save(saved.capture());
        assertThat(saved.getValue().getId())
                .isEqualTo(SignedJWT.parse(token).getJWTClaimsSet().getJWTID());
    }

    @Test
    void logout_revokedToken_throwsUnauthenticated() {
        String token = loginAndGetToken();
        when(invalidatedTokenRepository.existsById(anyString())).thenReturn(true);

        assertThatThrownBy(() -> authenticationService.logout(new LogoutRequest(token)))
                .isInstanceOf(AppException.class);
        verify(invalidatedTokenRepository, never()).save(any());
    }

    @Test
    void refreshToken_validToken_revokesOldAndIssuesNewOne() throws Exception {
        String oldToken = loginAndGetToken();
        when(invalidatedTokenRepository.existsById(anyString())).thenReturn(false);
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.of(user));

        var refreshed = authenticationService.refreshToken(new RefreshRequest(oldToken));

        assertThat(refreshed.getToken()).isNotBlank().isNotEqualTo(oldToken);
        verify(invalidatedTokenRepository).save(any(InvalidatedToken.class));
    }
}
