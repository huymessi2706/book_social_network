package com.devteria.profile.service;

import com.devteria.profile.dto.request.ProfileCreationRequest;
import com.devteria.profile.dto.request.SearchUserRequest;
import com.devteria.profile.dto.request.UpdateProfileRequest;
import com.devteria.profile.entity.UserProfile;
import com.devteria.profile.dto.response.UserProfileResponse;
import com.devteria.profile.exception.AppException;
import com.devteria.profile.exception.ErrorCode;
import com.devteria.profile.repository.httpClient.FileClient;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import com.devteria.profile.mapper.UserProfileMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import com.devteria.profile.repository.UserProfileRepository;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserProfileService {
    UserProfileRepository userRepository;
    UserProfileMapper mapper;
    FileClient  fileClient;
    private final UserProfileRepository userProfileRepository;

    public UserProfileResponse createUserProfile(ProfileCreationRequest profileCreateRequest) {
        UserProfile userProfile = mapper.convertToUserProfile(profileCreateRequest);

        userRepository.save(userProfile);
        return mapper.convertToUserProfileResponse(userProfile);
    }

    public UserProfileResponse getUserByUserId(String userId){
        UserProfile userProfile = userRepository.getUserProfileByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        log.info(userProfile.getUserId() + " " + userProfile.getUsername());
        return mapper.convertToUserProfileResponse(userProfile);
    }

    public UserProfileResponse getUserProfile(String id){
        UserProfile userProfile = userRepository.findById(id).orElseThrow(() -> new RuntimeException("UserProfile not found"));
        return mapper.convertToUserProfileResponse(userProfile);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<UserProfileResponse> getAllUserProfiles(){
        return  userRepository.findAll().stream().map(mapper::convertToUserProfileResponse).toList();
    }

    public String deleteUserProfile(String id){
        userRepository.deleteById(id);
        return "UserProfile deleted successfully";
    }

    public UserProfileResponse getMyInfo() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        UserProfile userProfile = userRepository.getUserProfileByUserId(authentication.getName())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        return  mapper.convertToUserProfileResponse(userProfile);
    }

    public UserProfileResponse updateInfo(UpdateProfileRequest  updateProfileRequest) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        UserProfile userProfile = userRepository.getUserProfileByUserId(authentication.getName())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        mapper.update(userProfile, updateProfileRequest);

        return  mapper.convertToUserProfileResponse(userRepository.save(userProfile));
    }

    public UserProfileResponse updateAvatar(MultipartFile file) throws IOException {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        UserProfile userProfile = userRepository.getUserProfileByUserId(authentication.getName())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        var fileResponse = fileClient.uploadAvatar(file).getResult();

        userProfile.setAvatar(fileResponse.getUrl());

        return mapper.convertToUserProfileResponse(userRepository.save(userProfile));
    }

    public List<UserProfileResponse> search(SearchUserRequest request){
        var currentUserId = SecurityContextHolder.getContext().getAuthentication().getName();

        var listUserProfiles = userProfileRepository.findAllByUsernameLike(request.getKeyword());

        return listUserProfiles.stream().filter(userProfile -> !userProfile.getUserId().equals(currentUserId))
                .map(mapper::convertToUserProfileResponse).collect(Collectors.toList());
    }
}
