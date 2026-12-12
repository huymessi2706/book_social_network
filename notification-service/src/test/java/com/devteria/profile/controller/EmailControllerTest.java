package com.devteria.profile.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Constructor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.devteria.profile.dto.response.EmailResponse;
import com.devteria.profile.exception.AppException;
import com.devteria.profile.exception.ErrorCode;
import com.devteria.profile.exception.GlobalExceptionHandler;
import com.devteria.profile.service.EmailService;

@ExtendWith(MockitoExtension.class)
class EmailControllerTest {
    @Mock
    EmailService emailService;

    private MockMvc mockMvc() throws Exception {
        Constructor<EmailController> ctor = EmailController.class.getDeclaredConstructor(EmailService.class);
        ctor.setAccessible(true);
        return MockMvcBuilders.standaloneSetup(ctor.newInstance(emailService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static final String BODY =
            "{\"to\":{\"email\":\"john@example.com\"},\"subject\":\"Hi\",\"htmlContent\":\"<p>x</p>\"}";

    @Test
    void send_returnsProviderMessageId() throws Exception {
        when(emailService.sendEmail(any()))
                .thenReturn(EmailResponse.builder().messageId("m-1").build());

        mockMvc()
                .perform(post("/email/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.messageId").value("m-1"));
    }

    @Test
    void send_providerFailure_returns400WithErrorCode() throws Exception {
        when(emailService.sendEmail(any())).thenThrow(new AppException(ErrorCode.CANNOT_SEND_EMAIL));

        mockMvc()
                .perform(post("/email/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1009));
    }
}
