package com.devteria.profile.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.devteria.profile.dto.response.UserProfileResponse;
import com.devteria.profile.exception.AppException;
import com.devteria.profile.exception.ErrorCode;
import com.devteria.profile.exception.GlobalExceptionHandler;
import com.devteria.profile.service.UserProfileService;

@ExtendWith(MockitoExtension.class)
class ProfileControllersTest {
    @Mock
    UserProfileService userProfileService;

    MockMvc mockMvc;
    UserProfileResponse response;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new UserProfileController(userProfileService),
                        new InternalUserProfileController(userProfileService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        response = UserProfileResponse.builder().userId("u-1").username("john").build();
    }

    @Test
    void getProfile_returnsProfile() throws Exception {
        when(userProfileService.getUserProfile("p-1")).thenReturn(response);

        mockMvc.perform(get("/users/p-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.username").value("john"));
    }

    @Test
    void listProfiles_returnsAll() throws Exception {
        when(userProfileService.getAllUserProfiles()).thenReturn(List.of(response));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].userId").value("u-1"));
    }

    @Test
    void deleteProfile_returnsServiceMessage() throws Exception {
        when(userProfileService.deleteUserProfile("p-1")).thenReturn("UserProfile deleted successfully");

        mockMvc.perform(delete("/users/p-1"))
                .andExpect(status().isOk())
                .andExpect(content().string("UserProfile deleted successfully"));
    }

    @Test
    void myProfile_returnsCurrentUser() throws Exception {
        when(userProfileService.getMyInfo()).thenReturn(response);

        mockMvc.perform(get("/users/my-profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.userId").value("u-1"));
    }

    @Test
    void updateMyProfile_returnsUpdated() throws Exception {
        when(userProfileService.updateInfo(any())).thenReturn(response);

        mockMvc.perform(put("/users/my-profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\":\"HCMC\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.username").value("john"));
    }

    @Test
    void updateAvatar_acceptsMultipartFile() throws Exception {
        when(userProfileService.updateAvatar(any())).thenReturn(response);
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[] {1});

        mockMvc.perform(multipart("/users/avatar").file(file).with(req -> {
                    req.setMethod("PUT");
                    return req;
                }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.userId").value("u-1"));
    }

    @Test
    void internalCreate_createsProfile() throws Exception {
        when(userProfileService.createUserProfile(any())).thenReturn(response);

        mockMvc.perform(post("/internal/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"u-1\",\"username\":\"john\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.username").value("john"));
    }

    @Test
    void internalGetByUserId_unknownUser_returns404() throws Exception {
        when(userProfileService.getUserByUserId("x")).thenThrow(new AppException(ErrorCode.USER_NOT_EXISTED));

        mockMvc.perform(get("/internal/users/x")).andExpect(status().isNotFound());
        verify(userProfileService).getUserByUserId("x");
    }
}
