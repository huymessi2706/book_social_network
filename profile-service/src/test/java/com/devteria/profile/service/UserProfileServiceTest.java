package com.devteria.profile.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.devteria.profile.dto.request.ProfileCreationRequest;
import com.devteria.profile.dto.request.SearchUserRequest;
import com.devteria.profile.dto.request.UpdateProfileRequest;
import com.devteria.profile.dto.response.ApiResponse;
import com.devteria.profile.dto.response.FileResponse;
import com.devteria.profile.dto.response.UserProfileResponse;
import com.devteria.profile.entity.UserProfile;
import com.devteria.profile.exception.AppException;
import com.devteria.profile.exception.ErrorCode;
import com.devteria.profile.mapper.UserProfileMapper;
import com.devteria.profile.repository.UserProfileRepository;
import com.devteria.profile.repository.httpClient.FileClient;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {
    @Mock
    UserProfileRepository repository;

    @Mock
    UserProfileMapper mapper;

    @Mock
    FileClient fileClient;

    UserProfileService service;
    UserProfile profile;
    UserProfileResponse response;

    @BeforeEach
    void setUp() {
        // the service declares the repository twice (userRepository + userProfileRepository)
        service = new UserProfileService(repository, mapper, fileClient, repository);
        profile = UserProfile.builder().id("p-1").userId("u-1").username("john").build();
        response = UserProfileResponse.builder().userId("u-1").username("john").build();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("u-1", null));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private static void assertAppError(Throwable t, ErrorCode expected) {
        assertThat(t).isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode())
                .isEqualTo(expected));
    }

    @Test
    void createUserProfile_savesMappedEntity() {
        ProfileCreationRequest request =
                ProfileCreationRequest.builder().userId("u-1").username("john").build();
        when(mapper.convertToUserProfile(request)).thenReturn(profile);
        when(mapper.convertToUserProfileResponse(profile)).thenReturn(response);

        assertThat(service.createUserProfile(request)).isEqualTo(response);
        verify(repository).save(profile);
    }

    @Test
    void getUserByUserId_found_returnsProfile() {
        when(repository.getUserProfileByUserId("u-1")).thenReturn(Optional.of(profile));
        when(mapper.convertToUserProfileResponse(profile)).thenReturn(response);

        assertThat(service.getUserByUserId("u-1")).isEqualTo(response);
    }

    @Test
    void getUserByUserId_missing_throwsUserNotExisted() {
        when(repository.getUserProfileByUserId("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUserByUserId("x"))
                .satisfies(t -> assertAppError(t, ErrorCode.USER_NOT_EXISTED));
    }

    @Test
    void getUserProfile_missing_throwsRuntimeException() {
        when(repository.findById("p-9")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUserProfile("p-9"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("UserProfile not found");
    }

    @Test
    void getUserProfile_found_returnsProfile() {
        when(repository.findById("p-1")).thenReturn(Optional.of(profile));
        when(mapper.convertToUserProfileResponse(profile)).thenReturn(response);

        assertThat(service.getUserProfile("p-1")).isEqualTo(response);
    }

    @Test
    void getAllUserProfiles_mapsAll() {
        when(repository.findAll()).thenReturn(List.of(profile));
        when(mapper.convertToUserProfileResponse(profile)).thenReturn(response);

        assertThat(service.getAllUserProfiles()).containsExactly(response);
    }

    @Test
    void deleteUserProfile_deletesAndReturnsMessage() {
        assertThat(service.deleteUserProfile("p-1")).isEqualTo("UserProfile deleted successfully");
        verify(repository).deleteById("p-1");
    }

    @Test
    void getMyInfo_usesAuthenticatedUserId() {
        when(repository.getUserProfileByUserId("u-1")).thenReturn(Optional.of(profile));
        when(mapper.convertToUserProfileResponse(profile)).thenReturn(response);

        assertThat(service.getMyInfo()).isEqualTo(response);
    }

    @Test
    void getMyInfo_noProfile_throwsUserNotExisted() {
        when(repository.getUserProfileByUserId("u-1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMyInfo()).satisfies(t -> assertAppError(t, ErrorCode.USER_NOT_EXISTED));
    }

    @Test
    void updateInfo_appliesChangesAndSaves() {
        UpdateProfileRequest update =
                UpdateProfileRequest.builder().city("HCMC").build();
        when(repository.getUserProfileByUserId("u-1")).thenReturn(Optional.of(profile));
        when(repository.save(profile)).thenReturn(profile);
        when(mapper.convertToUserProfileResponse(profile)).thenReturn(response);

        assertThat(service.updateInfo(update)).isEqualTo(response);
        verify(mapper).update(profile, update);
    }

    @Test
    void updateInfo_noProfile_doesNotSave() {
        when(repository.getUserProfileByUserId("u-1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateInfo(new UpdateProfileRequest())).isInstanceOf(AppException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void updateAvatar_uploadsFileAndStoresReturnedUrl() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[] {1, 2});
        ApiResponse<FileResponse> upload = ApiResponse.<FileResponse>builder()
                .result(FileResponse.builder().url("http://cdn/a.png").build())
                .build();
        when(repository.getUserProfileByUserId("u-1")).thenReturn(Optional.of(profile));
        when(fileClient.uploadAvatar(file)).thenReturn(upload);
        when(repository.save(profile)).thenReturn(profile);
        when(mapper.convertToUserProfileResponse(profile)).thenReturn(response);

        service.updateAvatar(file);

        assertThat(profile.getAvatar()).isEqualTo("http://cdn/a.png");
        verify(repository).save(profile);
    }

    @Test
    void search_excludesCurrentUserFromResults() {
        UserProfile me = UserProfile.builder().userId("u-1").username("john").build();
        UserProfile other =
                UserProfile.builder().userId("u-2").username("johnny").build();
        UserProfileResponse otherResponse =
                UserProfileResponse.builder().userId("u-2").build();
        when(repository.findAllByUsernameLike("joh")).thenReturn(List.of(me, other));
        when(mapper.convertToUserProfileResponse(other)).thenReturn(otherResponse);

        List<UserProfileResponse> result = service.search(new SearchUserRequest("joh"));

        assertThat(result).containsExactly(otherResponse);
    }
}
