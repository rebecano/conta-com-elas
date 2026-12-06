package com.contacomelas.backend.controller;

import com.contacomelas.backend.dto.LoginRequest;
import com.contacomelas.backend.dto.LoginResponse;
import com.contacomelas.backend.service.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.contacomelas.backend.service.ClienteService;
import com.contacomelas.backend.dto.ClienteRequest;
import com.contacomelas.backend.dto.ClienteResponse;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final ClienteService clienteService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody @Valid LoginRequest request) {

        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/cadastro")
    public ResponseEntity<ClienteResponse> cadastrar(
            @RequestBody @Valid ClienteRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(clienteService.cadastrar(request));
    }
}