package com.devteria.profile.controller;

import com.devteria.profile.dto.response.UserProfileResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import com.devteria.profile.service.UserProfileService;
import java.util.List;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequestMapping("/users")
public class UserProfileController {
    UserProfileService userProfileService;

    @GetMapping("/{id}")
    UserProfileResponse getUserProfile(@PathVariable String id){
        return userProfileService.getUserProfile(id);
    }

    @GetMapping
    List<UserProfileResponse> getAllUserProfiles(){
        return userProfileService.getAllUserProfiles();
    }

    @DeleteMapping("/{id}")
    String deleteUserProfile(@PathVariable String id){
        return userProfileService.deleteUserProfile(id);
    }
}
