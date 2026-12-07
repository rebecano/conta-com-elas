package com.contacomelas.backend.controller;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import com.contacomelas.backend.service.AuthService;
import com.contacomelas.backend.service.ClienteService;
import com.contacomelas.backend.dto.LoginRequest;
import com.contacomelas.backend.dto.LoginResponse;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.mockito.ArgumentMatchers.any;
import com.contacomelas.backend.service.JwtService;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.context.annotation.Import;
import com.contacomelas.backend.config.SecurityConfig;
import com.contacomelas.backend.controller.ClienteController;

@WebMvcTest({AuthController.class, ClienteController.class})
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private ClienteService clienteService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void deveRealizarLoginComSucesso() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(new LoginResponse("token-ficticio", "Bearer"));
        String jsonLogin = """
        {
            "email": "teste@email.com",
            "senha": "123456"
        }
        """;

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content(jsonLogin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-ficticio"))
                .andExpect(jsonPath("$.tipo").value("Bearer"));
    }

}