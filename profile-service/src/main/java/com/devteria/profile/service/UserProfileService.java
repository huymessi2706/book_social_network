package com.devteria.profile.service;

import com.devteria.profile.dto.request.ProfileCreationRequest;
import com.devteria.profile.entity.UserProfile;
import com.devteria.profile.dto.response.UserProfileResponse;
import com.devteria.profile.exception.AppException;
import com.devteria.profile.exception.ErrorCode;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import com.devteria.profile.mapper.UserProfileMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import com.devteria.profile.repository.UserProfileRepository;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserProfileService {
    UserProfileRepository userRepository;
    UserProfileMapper mapper;

    public UserProfileResponse createUserProfile(ProfileCreationRequest profileCreateRequest) {
        UserProfile userProfile = mapper.convertToUserProfile(profileCreateRequest);

        userRepository.save(userProfile);
        return mapper.convertToUserProfileResponse(userProfile);
    }

    public UserProfileResponse getUserByUserId(String userId){
        UserProfile userProfile = userRepository.getUserProfileByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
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
}
