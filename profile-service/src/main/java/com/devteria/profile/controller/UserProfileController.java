package com.devteria.profile.controller;

import com.devteria.profile.dto.request.SearchUserRequest;
import com.devteria.profile.dto.request.UpdateProfileRequest;
import com.devteria.profile.dto.response.ApiResponse;
import com.devteria.profile.dto.response.UserProfileResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import com.devteria.profile.service.UserProfileService;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequestMapping("/users")
public class UserProfileController {
    UserProfileService userProfileService;

    @GetMapping("/{id}")
    ApiResponse<UserProfileResponse> getUserProfile(@PathVariable String id){
        return ApiResponse.<UserProfileResponse>builder()
                .result(userProfileService.getUserProfile(id))
                .build();
    }

    @GetMapping
    ApiResponse<List<UserProfileResponse>> getAllUserProfiles(){
        return ApiResponse.<List<UserProfileResponse>>builder()
                .result(userProfileService.getAllUserProfiles())
                .build();
    }

    @DeleteMapping("/{id}")
    String deleteUserProfile(@PathVariable String id){
        return userProfileService.deleteUserProfile(id);
    }

    @GetMapping("/my-profile")
    ApiResponse<UserProfileResponse> getMyInfo(){
        return ApiResponse.<UserProfileResponse>builder()
                .result(userProfileService.getMyInfo())
                .build();
    }

    @PutMapping("/my-profile")
    ApiResponse<UserProfileResponse> updateMyInfo(@RequestBody UpdateProfileRequest  updateProfileRequest){
        return ApiResponse.<UserProfileResponse>builder()
                .result(userProfileService.updateInfo(updateProfileRequest))
                .build();
    }

    @PutMapping("/avatar")
    ApiResponse<UserProfileResponse> updateAvatar(@RequestParam("file") MultipartFile file) throws IOException {
        return ApiResponse.<UserProfileResponse>builder()
                .result(userProfileService.updateAvatar(file))
                .build();
    }

    @PostMapping("/search")
    ApiResponse<List<UserProfileResponse>> search(@RequestBody SearchUserRequest request) {
        return ApiResponse.<List<UserProfileResponse>>builder()
                .result(userProfileService.search(request))
                .build();
    }
}
