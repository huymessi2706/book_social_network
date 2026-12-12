package com.devteria.identity.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.devteria.identity.dto.response.PermissionResponse;
import com.devteria.identity.dto.response.RoleResponse;
import com.devteria.identity.service.PermissionService;
import com.devteria.identity.service.RoleService;

@ExtendWith(MockitoExtension.class)
class RoleAndPermissionControllerTest {
    @Mock
    RoleService roleService;

    @Mock
    PermissionService permissionService;

    @Test
    void createRole_returnsCreatedRole() throws Exception {
        MockMvc mockMvc =
                MockMvcBuilders.standaloneSetup(new RoleController(roleService)).build();
        when(roleService.create(any()))
                .thenReturn(RoleResponse.builder().name("EDITOR").build());

        mockMvc.perform(post("/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"EDITOR\",\"permissions\":[\"READ\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.name").value("EDITOR"));
    }

    @Test
    void listRoles_returnsAll() throws Exception {
        MockMvc mockMvc =
                MockMvcBuilders.standaloneSetup(new RoleController(roleService)).build();
        when(roleService.getAll())
                .thenReturn(List.of(RoleResponse.builder().name("USER").build()));

        mockMvc.perform(get("/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].name").value("USER"));
    }

    @Test
    void deleteRole_delegates() throws Exception {
        MockMvc mockMvc =
                MockMvcBuilders.standaloneSetup(new RoleController(roleService)).build();

        mockMvc.perform(delete("/roles/USER")).andExpect(status().isOk());

        verify(roleService).delete("USER");
    }

    @Test
    void createPermission_returnsCreatedPermission() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PermissionController(permissionService))
                .build();
        when(permissionService.create(any()))
                .thenReturn(PermissionResponse.builder().name("READ").build());

        mockMvc.perform(post("/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"READ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.name").value("READ"));
    }

    @Test
    void listPermissions_returnsAll() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PermissionController(permissionService))
                .build();
        when(permissionService.getAll())
                .thenReturn(List.of(PermissionResponse.builder().name("READ").build()));

        mockMvc.perform(get("/permissions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result[0].name").value("READ"));
    }

    @Test
    void deletePermission_delegates() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PermissionController(permissionService))
                .build();

        mockMvc.perform(delete("/permissions/READ")).andExpect(status().isOk());

        verify(permissionService).delete("READ");
    }
}
