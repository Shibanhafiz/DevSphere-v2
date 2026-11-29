package com.devsphere.backend.health;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.devsphere.backend.config.SecurityConfiguration;
import com.devsphere.backend.config.CorsProperties;
import com.devsphere.backend.security.UserDetailsServiceImpl;
import com.devsphere.backend.config.DatabaseAccessGuard;
import com.devsphere.backend.repository.UserRepository;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@WebMvcTest(HealthController.class)
@AutoConfigureMockMvc(addFilters = true)
@Import(SecurityConfiguration.class)
@EnableConfigurationProperties(CorsProperties.class)
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserDetailsServiceImpl userDetailsService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private DatabaseAccessGuard databaseAccessGuard;

    @Test
    void healthEndpointReturnsUpWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("devsphere-backend"))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
