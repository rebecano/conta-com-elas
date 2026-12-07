package com.contacomelas.backend.controller;

import org.springframework.context.annotation.Import;
import com.contacomelas.backend.security.SecurityConfig;
import com.contacomelas.backend.dto.LoginRequest;
import com.contacomelas.backend.dto.LoginResponse;
import com.contacomelas.backend.service.AuthService;
import com.contacomelas.backend.service.ClienteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.contacomelas.backend.service.JwtService;

@WebMvcTest(AuthController.class)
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

        LoginResponse resposta = new LoginResponse("token-falso", "Bearer");

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(resposta);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "maria@email.com",
                                    "senha": "Senha123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-falso"))
                .andExpect(jsonPath("$.tipo").value("Bearer"));
    }
}