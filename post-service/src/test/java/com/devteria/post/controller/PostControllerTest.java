package com.devteria.post.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.devteria.post.dto.PageResponse;
import com.devteria.post.dto.response.PostResponse;
import com.devteria.post.service.PostService;

@ExtendWith(MockitoExtension.class)
class PostControllerTest {
    @Mock
    PostService postService;

    MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PostController(postService)).build();
    }

    @Test
    void create_returnsCreatedPost() throws Exception {
        when(postService.createPost(any())).thenReturn(PostResponse.builder().id("p-1").build());

        mockMvc.perform(post("/create").contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"hello\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.id").value("p-1"));
    }

    @Test
    void myPosts_withoutParams_usesDefaultPageOneSizeTen() throws Exception {
        when(postService.getMyPosts(1, 10))
                .thenReturn(PageResponse.<PostResponse>builder()
                        .currentPage(1)
                        .pageSize(10)
                        .data(List.of(PostResponse.builder().id("p-1").build()))
                        .build());

        mockMvc.perform(get("/my-posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPage").value(1))
                .andExpect(jsonPath("$.data[0].id").value("p-1"));
        verify(postService).getMyPosts(1, 10);
    }

    @Test
    void myPosts_withParams_passesThemThrough() throws Exception {
        when(postService.getMyPosts(3, 5)).thenReturn(PageResponse.<PostResponse>builder().build());

        mockMvc.perform(get("/my-posts").param("page", "3").param("size", "5")).andExpect(status().isOk());

        verify(postService).getMyPosts(3, 5);
    }
}
