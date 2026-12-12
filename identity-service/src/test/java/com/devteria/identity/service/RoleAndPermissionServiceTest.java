package com.devteria.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devteria.identity.dto.request.PermissionRequest;
import com.devteria.identity.dto.request.RoleRequest;
import com.devteria.identity.dto.response.PermissionResponse;
import com.devteria.identity.dto.response.RoleResponse;
import com.devteria.identity.entity.Permission;
import com.devteria.identity.entity.Role;
import com.devteria.identity.mapper.PermissionMapper;
import com.devteria.identity.mapper.RoleMapper;
import com.devteria.identity.repository.PermissionRepository;
import com.devteria.identity.repository.RoleRepository;

@ExtendWith(MockitoExtension.class)
class RoleAndPermissionServiceTest {
    @Mock
    RoleRepository roleRepository;

    @Mock
    PermissionRepository permissionRepository;

    @Mock
    RoleMapper roleMapper;

    @Mock
    PermissionMapper permissionMapper;

    @Test
    void createRole_attachesPermissionsLoadedFromRepository() {
        RoleService roleService = new RoleService(roleRepository, permissionRepository, roleMapper);
        RoleRequest request = RoleRequest.builder()
                .name("EDITOR")
                .permissions(Set.of("POST_WRITE"))
                .build();
        Role role = Role.builder().name("EDITOR").build();
        Permission write = Permission.builder().name("POST_WRITE").build();
        RoleResponse response = RoleResponse.builder().name("EDITOR").build();
        when(roleMapper.toRole(request)).thenReturn(role);
        when(permissionRepository.findAllById(request.getPermissions())).thenReturn(List.of(write));
        when(roleRepository.save(role)).thenReturn(role);
        when(roleMapper.toRoleResponse(role)).thenReturn(response);

        assertThat(roleService.create(request)).isEqualTo(response);
        assertThat(role.getPermissions()).containsExactly(write);
    }

    @Test
    void getAllRoles_mapsEveryRole() {
        RoleService roleService = new RoleService(roleRepository, permissionRepository, roleMapper);
        Role role = Role.builder().name("USER").build();
        RoleResponse response = RoleResponse.builder().name("USER").build();
        when(roleRepository.findAll()).thenReturn(List.of(role));
        when(roleMapper.toRoleResponse(role)).thenReturn(response);

        assertThat(roleService.getAll()).containsExactly(response);
    }

    @Test
    void deleteRole_delegatesToRepository() {
        new RoleService(roleRepository, permissionRepository, roleMapper).delete("USER");

        verify(roleRepository).deleteById("USER");
    }

    @Test
    void createPermission_savesMappedEntity() {
        PermissionService permissionService = new PermissionService(permissionRepository, permissionMapper);
        PermissionRequest request = PermissionRequest.builder().name("READ").build();
        Permission permission = Permission.builder().name("READ").build();
        PermissionResponse response = PermissionResponse.builder().name("READ").build();
        when(permissionMapper.toPermission(request)).thenReturn(permission);
        when(permissionRepository.save(any(Permission.class))).thenReturn(permission);
        when(permissionMapper.toPermissionResponse(permission)).thenReturn(response);

        assertThat(permissionService.create(request)).isEqualTo(response);

        ArgumentCaptor<Permission> saved = ArgumentCaptor.forClass(Permission.class);
        verify(permissionRepository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("READ");
    }

    @Test
    void getAllPermissions_mapsEveryPermission() {
        PermissionService permissionService = new PermissionService(permissionRepository, permissionMapper);
        Permission permission = Permission.builder().name("READ").build();
        PermissionResponse response = PermissionResponse.builder().name("READ").build();
        when(permissionRepository.findAll()).thenReturn(List.of(permission));
        when(permissionMapper.toPermissionResponse(permission)).thenReturn(response);

        assertThat(permissionService.getAll()).containsExactly(response);
    }

    @Test
    void deletePermission_delegatesToRepository() {
        new PermissionService(permissionRepository, permissionMapper).delete("READ");

        verify(permissionRepository).deleteById("READ");
    }
}
