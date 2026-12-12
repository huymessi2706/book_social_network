package com.devteria.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.devteria.event.dto.NotificationEvent;
import com.devteria.identity.dto.request.ProfileCreationRequest;
import com.devteria.identity.dto.request.UserCreationRequest;
import com.devteria.identity.dto.request.UserUpdateRequest;
import com.devteria.identity.dto.response.UserResponse;
import com.devteria.identity.entity.Role;
import com.devteria.identity.entity.User;
import com.devteria.identity.exception.AppException;
import com.devteria.identity.exception.ErrorCode;
import com.devteria.identity.mapper.ProfileMapper;
import com.devteria.identity.mapper.UserMapper;
import com.devteria.identity.repository.RoleRepository;
import com.devteria.identity.repository.UserRepository;
import com.devteria.identity.repository.httpclient.ProfileClient;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    UserRepository userRepository;

    @Mock
    RoleRepository roleRepository;

    @Mock
    UserMapper userMapper;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    ProfileClient profileClient;

    @Mock
    ProfileMapper profileMapper;

    @Mock
    KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    UserService userService;

    private UserCreationRequest request;
    private User user;
    private UserResponse userResponse;

    @BeforeEach
    void setUp() {
        request = UserCreationRequest.builder()
                .username("john")
                .password("12345678")
                .email("john@example.com")
                .build();
        user = User.builder()
                .id("u-1")
                .username("john")
                .email("john@example.com")
                .build();
        userResponse = UserResponse.builder().id("u-1").username("john").build();
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createUser_validRequest_savesUserCreatesProfileAndPublishesWelcomeEvent() {
        Role userRole = Role.builder().name("USER").build();
        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userMapper.toUser(request)).thenReturn(user);
        when(passwordEncoder.encode("12345678")).thenReturn("hashed");
        when(roleRepository.findById("USER")).thenReturn(Optional.of(userRole));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(profileMapper.toProfileCreationRequest(request)).thenReturn(new ProfileCreationRequest());
        when(userMapper.toUserResponse(any(User.class))).thenReturn(userResponse);

        UserResponse response = userService.createUser(request);

        assertThat(response.getId()).isEqualTo("u-1");

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertThat(savedUser.getValue().getPassword()).isEqualTo("hashed");
        assertThat(savedUser.getValue().getRoles()).containsExactly(userRole);

        ArgumentCaptor<ProfileCreationRequest> profileRequest = ArgumentCaptor.forClass(ProfileCreationRequest.class);
        verify(profileClient).createProfile(profileRequest.capture());
        assertThat(profileRequest.getValue().getUserId()).isEqualTo("u-1");

        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate).send(eq("notification-delivery"), event.capture());
        NotificationEvent sent = (NotificationEvent) event.getValue();
        assertThat(sent.getChannel()).isEqualTo("EMAIL");
        assertThat(sent.getRecipient()).isEqualTo("john@example.com");
        assertThat(sent.getSubject()).isEqualTo("Welcome to bookteria");
        assertThat(sent.getBody()).contains("john");
    }

    @Test
    void createUser_missingDefaultRole_stillCreatesUserWithEmptyRoles() {
        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userMapper.toUser(request)).thenReturn(user);
        when(passwordEncoder.encode(any())).thenReturn("hashed");
        when(roleRepository.findById("USER")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(profileMapper.toProfileCreationRequest(request)).thenReturn(new ProfileCreationRequest());
        when(userMapper.toUserResponse(any(User.class))).thenReturn(userResponse);

        userService.createUser(request);

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertThat(savedUser.getValue().getRoles()).isEmpty();
    }

    @Test
    void createUser_usernameAlreadyExists_throwsAndDoesNotSideEffect() {
        when(userRepository.existsByUsername("john")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOfSatisfying(
                        AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USER_EXISTED));

        verify(userRepository, never()).save(any());
        verify(profileClient, never()).createProfile(any());
        verify(kafkaTemplate, never()).send(any(String.class), any());
    }

    @Test
    void getMyInfo_authenticatedUser_returnsUser() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("john", null));
        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(userMapper.toUserResponse(user)).thenReturn(userResponse);

        assertThat(userService.getMyInfo().getUsername()).isEqualTo("john");
    }

    @Test
    void getMyInfo_userNotFound_throwsUserNotExisted() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("ghost", null));
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getMyInfo())
                .isInstanceOfSatisfying(
                        AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_EXISTED));
    }

    @Test
    void updateUser_existingUser_encodesPasswordAndReplacesRoles() {
        UserUpdateRequest update = new UserUpdateRequest();
        update.setPassword("newpass");
        update.setRoles(List.of("ADMIN"));
        Role admin = Role.builder().name("ADMIN").build();
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newpass")).thenReturn("hashed-new");
        when(roleRepository.findAllById(List.of("ADMIN"))).thenReturn(List.of(admin));
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toUserResponse(user)).thenReturn(userResponse);

        userService.updateUser("u-1", update);

        verify(userMapper).updateUser(user, update);
        assertThat(user.getPassword()).isEqualTo("hashed-new");
        assertThat(user.getRoles()).isEqualTo(Set.of(admin));
    }

    @Test
    void updateUser_userNotFound_throws() {
        when(userRepository.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateUser("nope", new UserUpdateRequest()))
                .isInstanceOfSatisfying(
                        AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_EXISTED));
    }

    @Test
    void getUsers_returnsAllMapped() {
        when(userRepository.findAll()).thenReturn(List.of(user));
        when(userMapper.toUserResponse(user)).thenReturn(userResponse);

        assertThat(userService.getUsers()).containsExactly(userResponse);
    }

    @Test
    void getUser_found_returnsMapped() {
        when(userRepository.findById("u-1")).thenReturn(Optional.of(user));
        when(userMapper.toUserResponse(user)).thenReturn(userResponse);

        assertThat(userService.getUser("u-1")).isEqualTo(userResponse);
    }

    @Test
    void getUser_notFound_throws() {
        when(userRepository.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUser("nope")).isInstanceOf(AppException.class);
    }

    @Test
    void deleteUser_delegatesToRepository() {
        userService.deleteUser("u-1");

        verify(userRepository).deleteById("u-1");
    }
}
