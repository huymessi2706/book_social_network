package com.devteria.post.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.devteria.post.dto.PageResponse;
import com.devteria.post.dto.request.PostRequest;
import com.devteria.post.dto.response.PostResponse;
import com.devteria.post.dto.response.UserProfileResponse;
import com.devteria.post.entity.Post;
import com.devteria.post.mapper.PostMapper;
import com.devteria.post.repository.PostRepository;
import com.devteria.post.repository.httpClient.ProfileClient;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {
    @Mock
    PostRepository postRepository;

    @Mock
    PostMapper postMapper;

    @Mock
    DateTimeFormatter dateTimeFormatter;

    @Mock
    ProfileClient profileClient;

    PostService postService;

    @BeforeEach
    void setUp() {
        postService = new PostService(postRepository, postMapper, dateTimeFormatter, profileClient);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("user-1", null));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createPost_savesPostOwnedByCurrentUserAndEnrichesResponse() {
        when(profileClient.getUserProfile("user-1"))
                .thenReturn(UserProfileResponse.builder().username("john").build());
        when(postMapper.toPostResponse(any(Post.class)))
                .thenReturn(PostResponse.builder().content("hello").build());
        when(dateTimeFormatter.format(any(Instant.class))).thenReturn("1 minutes");

        PostResponse response = postService.createPost(new PostRequest("hello"));

        ArgumentCaptor<Post> saved = ArgumentCaptor.forClass(Post.class);
        verify(postRepository).save(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo("user-1");
        assertThat(saved.getValue().getContent()).isEqualTo("hello");
        assertThat(saved.getValue().getCreatedDate()).isNotNull();
        assertThat(response.getUsername()).isEqualTo("john");
        assertThat(response.getCreated()).isEqualTo("1 minutes");
    }

    @Test
    void getMyPosts_convertsOneBasedPageToZeroBasedAndSortsNewestFirst() {
        Page<Post> empty = new PageImpl<>(List.of());
        when(postRepository.getPostsByUserId(any(), any(Pageable.class))).thenReturn(empty);
        when(profileClient.getUserProfile("user-1"))
                .thenReturn(UserProfileResponse.builder().username("john").build());

        postService.getMyPosts(1, 10);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(postRepository).getPostsByUserId(any(), pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isZero();
        assertThat(pageable.getValue().getPageSize()).isEqualTo(10);
        assertThat(pageable.getValue().getSort().getOrderFor("createdDate").isDescending())
                .isTrue();
    }

    @Test
    void getMyPosts_returnsPagedResponseWithMappedPosts() {
        Post post = Post.builder()
                .id("p-1")
                .userId("user-1")
                .content("hi")
                .createdDate(Instant.now())
                .build();
        Page<Post> page = new PageImpl<>(List.of(post), PageRequest.of(1, 5), 11);
        when(postRepository.getPostsByUserId(any(), any(Pageable.class))).thenReturn(page);
        when(profileClient.getUserProfile("user-1"))
                .thenReturn(UserProfileResponse.builder().username("john").build());
        when(postMapper.toPostResponse(post))
                .thenReturn(PostResponse.builder().id("p-1").build());
        when(dateTimeFormatter.format(post.getCreatedDate())).thenReturn("2 hours");

        PageResponse<PostResponse> result = postService.getMyPosts(2, 5);

        assertThat(result.getCurrentPage()).isEqualTo(2);
        assertThat(result.getPageSize()).isEqualTo(5);
        assertThat(result.getTotalElements()).isEqualTo(11);
        assertThat(result.getTotalPages()).isEqualTo(3);
        assertThat(result.getData()).hasSize(1);
        assertThat(result.getData().get(0).getUsername()).isEqualTo("john");
        assertThat(result.getData().get(0).getCreated()).isEqualTo("2 hours");
    }
}
