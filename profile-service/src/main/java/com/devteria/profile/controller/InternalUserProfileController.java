package com.devteria.profile.controller;

import com.devteria.profile.dto.request.ProfileCreationRequest;
import com.devteria.profile.dto.response.UserProfileResponse;
import com.devteria.profile.service.UserProfileService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequestMapping("/internal/users")
public class InternalUserProfileController {
    UserProfileService userProfileService;

    @PostMapping
    UserProfileResponse createUserProfile(@RequestBody ProfileCreationRequest profileCreateRequest){
        return userProfileService.createUserProfile(profileCreateRequest);
    }

    @GetMapping("/{userId}")
    UserProfileResponse getUserProfile(@PathVariable String userId){
        return userProfileService.getUserByUserId(userId);
    }
}
