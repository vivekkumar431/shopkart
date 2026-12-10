
package com.shopkart;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@SpringBootTest
@AutoConfigureMockMvc
class AuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publicHealthEndpointShouldBeAccessible()
            throws Exception {

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousUserCannotAccessAdmin()
            throws Exception {

        mockMvc.perform(get("/api/v1/admin/check"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotAccessAdmin()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/admin/check")
                .with(user("customer").roles("CUSTOMER"))
        )
        .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessAdminEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/v1/admin/check")
                .with(user("admin").roles("ADMIN"))
        )
        .andExpect(status().isOk());
    }
}
