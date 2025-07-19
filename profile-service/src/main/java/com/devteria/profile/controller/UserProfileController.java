package com.devteria.profile.controller;

import com.devteria.profile.dto.request.ProfileCreateRequest;
import com.devteria.profile.dto.response.UserProfileResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import com.devteria.profile.service.UserProfileService;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserProfileController {
    UserProfileService userProfileService;

    @PostMapping("/users")
    UserProfileResponse createUserProfile(@RequestBody ProfileCreateRequest profileCreateRequest){
        return userProfileService.createUserProfile(profileCreateRequest);
    }

    @GetMapping("/{id}")
    UserProfileResponse getUserProfile(@PathVariable String id){
        return userProfileService.getUserProfile(id);
    }

    @DeleteMapping("/{id}")
    String deleteUserProfile(@PathVariable String id){
        return userProfileService.deleteUserProfile(id);
    }
}
