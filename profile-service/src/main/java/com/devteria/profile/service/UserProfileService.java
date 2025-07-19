package com.devteria.profile.service;

import com.devteria.profile.entity.UserProfile;
import com.devteria.profile.dto.request.ProfileCreateRequest;
import com.devteria.profile.dto.response.UserProfileResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import com.devteria.profile.mapper.UserProfileMapper;
import org.springframework.stereotype.Service;
import com.devteria.profile.repository.UserProfileRepository;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserProfileService {
    UserProfileRepository userRepository;
    UserProfileMapper mapper;

    public UserProfileResponse createUserProfile(ProfileCreateRequest profileCreateRequest) {
        UserProfile userProfile = mapper.convertToUserProfile(profileCreateRequest);

        userRepository.save(userProfile);
        return mapper.convertToUserProfileResponse(userProfile);
    }

    public UserProfileResponse getUserProfile(String id){
        UserProfile userProfile = userRepository.findById(id).orElseThrow(() -> new RuntimeException("UserProfile not found"));
        return mapper.convertToUserProfileResponse(userProfile);
    }

    public String deleteUserProfile(String id){
        userRepository.deleteById(id);
        return "UserProfile deleted successfully";
    }
}
