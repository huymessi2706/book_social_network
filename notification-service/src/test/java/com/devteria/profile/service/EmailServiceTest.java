package com.devteria.profile.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.devteria.profile.dto.request.EmailRequest;
import com.devteria.profile.dto.request.Recipient;
import com.devteria.profile.dto.request.SendEmailRequest;
import com.devteria.profile.dto.response.EmailResponse;
import com.devteria.profile.exception.AppException;
import com.devteria.profile.exception.ErrorCode;
import com.devteria.profile.repository.httpClient.EmailClient;

import feign.FeignException;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {
    @Mock
    EmailClient emailClient;

    EmailService emailService;
    SendEmailRequest request;

    @BeforeEach
    void setUp() {
        emailService = new EmailService(emailClient);
        ReflectionTestUtils.setField(emailService, "brevoKey", "test-key");
        request = SendEmailRequest.builder()
                .to(Recipient.builder().email("john@example.com").build())
                .subject("Welcome")
                .htmlContent("<p>Hello</p>")
                .build();
    }

    @Test
    void sendEmail_forwardsRequestToProviderWithApiKey() {
        EmailResponse providerResponse =
                EmailResponse.builder().messageId("m-1").build();
        when(emailClient.sendEmail(eq("test-key"), any(EmailRequest.class))).thenReturn(providerResponse);

        EmailResponse response = emailService.sendEmail(request);

        assertThat(response.getMessageId()).isEqualTo("m-1");
        ArgumentCaptor<EmailRequest> sent = ArgumentCaptor.forClass(EmailRequest.class);
        verify(emailClient).sendEmail(eq("test-key"), sent.capture());
        assertThat(sent.getValue().getSubject()).isEqualTo("Welcome");
        assertThat(sent.getValue().getHtmlContent()).isEqualTo("<p>Hello</p>");
        assertThat(sent.getValue().getTo()).hasSize(1);
        assertThat(sent.getValue().getTo().get(0).getEmail()).isEqualTo("john@example.com");
    }

    @Test
    void sendEmail_providerFails_throwsCannotSendEmail() {
        when(emailClient.sendEmail(any(), any())).thenThrow(mock(FeignException.class));

        assertThatThrownBy(() -> emailService.sendEmail(request))
                .isInstanceOfSatisfying(
                        AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.CANNOT_SEND_EMAIL));
    }
}
