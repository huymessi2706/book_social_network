package com.devteria.profile.mapper;

import com.devteria.profile.dto.request.ProfileCreationRequest;
import com.devteria.profile.dto.request.UpdateProfileRequest;
import com.devteria.profile.entity.UserProfile;
import com.devteria.profile.dto.response.UserProfileResponse;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface UserProfileMapper {
    UserProfile convertToUserProfile(ProfileCreationRequest profileCreateRequest);
    UserProfileResponse convertToUserProfileResponse(UserProfile userProfile);
    void update(@MappingTarget UserProfile entity, UpdateProfileRequest request);
}
