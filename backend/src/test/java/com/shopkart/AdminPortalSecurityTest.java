
package com.shopkart;

import com.shopkart.security.PermissionService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;


@SpringBootTest(
        classes = ShopkartApplication.class
)
@AutoConfigureMockMvc
class AdminPortalSecurityTest {

    // =====================================================
    // 1. DEPENDENCIES
    // =====================================================

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PermissionService permissionService;


    // =====================================================
    // 2. ANONYMOUS USER TEST
    // =====================================================

    @Test
    void anonymousCannotAccessAdmin() throws Exception {

        mvc.perform(
                get("/api/v1/admin/dashboard")
        )
        .andExpect(status().isUnauthorized());
    }


    // =====================================================
    // 3. CUSTOMER ACCESS TEST
    // =====================================================

    @Test
    void customerCannotAccessAdmin() throws Exception {

        mvc.perform(
                get("/api/v1/admin/dashboard")

                        .with(
                                user("customer@example.com")
                                        .roles("CUSTOMER")
                        )
        )
        .andExpect(status().isForbidden());
    }


    // =====================================================
    // 4. STAFF PERMISSIONS TEST
    // =====================================================

    @Test
    void staffCanReadOwnPermissions() throws Exception {

        when(
                permissionService.permissions(
                        "staff@example.com"
                )
        )
        .thenReturn(
                List.of("DASHBOARD_READ")
        );

        mvc.perform(
                get("/api/v1/admin/me/permissions")

                        .with(
                                user("staff@example.com")
                                        .roles("STAFF")
                        )
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$[0]")
                        .value("DASHBOARD_READ")
        );
    }


    // =====================================================
    // 5. STAFF ROLE MANAGEMENT TEST
    // =====================================================

    @Test
    void staffCannotManageRoles() throws Exception {

        mvc.perform(
                get("/api/v1/admin/roles")

                        .with(
                                user("staff@example.com")
                                        .roles("STAFF")
                        )
        )
        .andExpect(status().isForbidden());
    }
}
