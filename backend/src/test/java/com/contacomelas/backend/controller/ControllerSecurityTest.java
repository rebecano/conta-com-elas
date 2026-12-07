package com.contacomelas.backend.controller;

import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;

import com.contacomelas.backend.config.SecurityConfig;
import com.contacomelas.backend.service.ClienteService;
import com.contacomelas.backend.service.JwtService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.junit.jupiter.api.Test;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import com.contacomelas.backend.service.ContaService;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import com.contacomelas.backend.repository.ContaRepository;
import com.contacomelas.backend.repository.ClienteRepository;
import com.contacomelas.backend.model.Cliente;
import java.util.Optional;
import static org.mockito.Mockito.when;

@WebMvcTest(ContaController.class)
@Import({SecurityConfig.class, ContaService.class})
class ControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ClienteService clienteService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private ContaRepository contaRepository;

    @MockitoBean
    private ClienteRepository clienteRepository;

    @Test
    void deveRetornar401QuandoAcessarSemToken() throws Exception {

        mockMvc.perform(get("/api/clientes/1/contas"))
                .andExpect(status().isUnauthorized());

    }

    @Test
    void deveRetornar403QuandoClienteAcessarContaDeOutraCliente() throws Exception {

        Cliente cliente = new Cliente();
        cliente.setId(1L);
        cliente.setEmail("ana@email.com");

        when(clienteRepository.findByEmail("ana@email.com"))
                .thenReturn(Optional.of(cliente));

        mockMvc.perform(get("/api/clientes/2/contas")
                        .with(user("ana@email.com")))
                .andExpect(status().isForbidden());
    }

}