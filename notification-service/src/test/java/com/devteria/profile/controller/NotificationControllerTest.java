package com.devteria.profile.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Constructor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devteria.event.dto.NotificationEvent;
import com.devteria.profile.dto.request.SendEmailRequest;
import com.devteria.profile.service.EmailService;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {
    @Mock
    EmailService emailService;

    @Test
    void onboardSuccessful_convertsKafkaEventIntoEmail() throws Exception {
        Constructor<NotificationController> ctor =
                NotificationController.class.getDeclaredConstructor(EmailService.class);
        ctor.setAccessible(true);
        NotificationController controller = ctor.newInstance(emailService);
        NotificationEvent event = NotificationEvent.builder()
                .channel("EMAIL")
                .recipient("john@example.com")
                .subject("Welcome to bookteria")
                .body("Hello john")
                .build();

        controller.onboardSuccessful(event);

        ArgumentCaptor<SendEmailRequest> sent = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(emailService).sendEmail(sent.capture());
        assertThat(sent.getValue().getTo().getEmail()).isEqualTo("john@example.com");
        assertThat(sent.getValue().getSubject()).isEqualTo("Welcome to bookteria");
        assertThat(sent.getValue().getHtmlContent()).isEqualTo("Hello john");
    }
}
