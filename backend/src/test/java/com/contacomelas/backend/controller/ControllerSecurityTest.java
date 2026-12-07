package com.contacomelas.backend.controller;

import com.contacomelas.backend.config.SecurityConfig;
import com.contacomelas.backend.model.Cliente;
import com.contacomelas.backend.service.AnaliseService;
import com.contacomelas.backend.service.AuthService;
import com.contacomelas.backend.service.ContaService;
import com.contacomelas.backend.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ContaController.class, AnaliseController.class})
@Import(SecurityConfig.class)
class ControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ContaService contaService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private AnaliseService analiseService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void deveRetornar401QuandoAcessarContasSemToken() throws Exception {
        mockMvc.perform(get("/api/contas"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveListarAsContasDaClienteLogada() throws Exception {
        Cliente ana = new Cliente();
        ana.setId(1L);
        ana.setEmail("ana@email.com");

        when(authService.clienteLogado()).thenReturn(ana);
        when(contaService.listarDaCliente(ana)).thenReturn(List.of());

        mockMvc.perform(get("/api/contas")
                        .with(user("ana@email.com").roles("CLIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void deveRetornar403QuandoClienteAcessaRotaDaAnalista() throws Exception {
        mockMvc.perform(get("/api/analista/transacoes-retidas")
                        .with(user("ana@email.com").roles("CLIENTE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void devePermitirQueAnalistaListeTransacoesRetidas() throws Exception {
        when(analiseService.listarRetidas()).thenReturn(List.of());

        mockMvc.perform(get("/api/analista/transacoes-retidas")
                        .with(user("carla@email.com").roles("ANALISTA")))
                .andExpect(status().isOk());
    }
}
