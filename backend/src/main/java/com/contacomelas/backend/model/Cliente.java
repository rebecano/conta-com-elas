package com.contacomelas.backend.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "O nome é obrigatório")
    @Column(nullable = false)
    private String nome;

    @Pattern(regexp = "\\d{11}", message = "O CPF deve ter 11 números")
    @NotBlank(message = "O cpf é obrigatório")
    @Column(nullable = false, unique = true)
    private String cpf;


    @Email(message = "E-mail inválido")
    @NotBlank(message = "O e-mail é obrigatório")
    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String senha;

    @NotNull
    private LocalDate dataNascimento;

    @Enumerated(EnumType.STRING)
    private Perfil perfil;

    @Column(length = 4000)
    private String biometriaFacial;

    // Quando o rosto foi cadastrado: a biometria só vale depois de um período de carência
    private LocalDateTime biometriaCadastradaEm;

}
