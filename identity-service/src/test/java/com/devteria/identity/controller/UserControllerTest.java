package com.devteria.identity.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.devteria.identity.dto.request.UserCreationRequest;
import com.devteria.identity.dto.response.UserResponse;
import com.devteria.identity.exception.AppException;
import com.devteria.identity.exception.ErrorCode;
import com.devteria.identity.exception.GlobalExceptionHandler;
import com.devteria.identity.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {
    @Mock
    UserService userService;

    MockMvc mockMvc;
    ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    UserCreationRequest request;
    UserResponse userResponse;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        request = UserCreationRequest.builder()
                .username("john")
                .password("12345678")
                .email("john@example.com")
                .build();
        userResponse = UserResponse.builder().id("u-1").username("john").build();
    }

    @Test
    void register_validRequest_returnsCreatedUser() throws Exception {
        when(userService.createUser(any())).thenReturn(userResponse);

        mockMvc.perform(post("/users/registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1000))
                .andExpect(jsonPath("$.result.id").value("u-1"));
    }

    @Test
    void register_usernameTooShort_returns400WithUsernameInvalidCode() throws Exception {
        request.setUsername("joh");

        mockMvc.perform(post("/users/registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1003))
                .andExpect(jsonPath("$.message").value("Username must be at least 4 characters"));
    }

    @Test
    void register_usernameAlreadyTaken_returnsUserExistedError() throws Exception {
        when(userService.createUser(any())).thenThrow(new AppException(ErrorCode.USER_EXISTED));

        mockMvc.perform(post("/users/registration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1002));
    }

    @Test
    void getUsers_returnsList() throws Exception {
        when(userService.getUsers()).thenReturn(List.of(userResponse));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].username").value("john"));
    }

    @Test
    void getUser_unknownId_returns404() throws Exception {
        when(userService.getUser("nope")).thenThrow(new AppException(ErrorCode.USER_NOT_EXISTED));

        mockMvc.perform(get("/users/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(1005));
    }

    @Test
    void myInfo_returnsCurrentUser() throws Exception {
        when(userService.getMyInfo()).thenReturn(userResponse);

        mockMvc.perform(get("/users/my-info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.id").value("u-1"));
    }

    @Test
    void deleteUser_delegatesToService() throws Exception {
        mockMvc.perform(delete("/users/u-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("User has been deleted"));

        verify(userService).deleteUser("u-1");
    }
}
