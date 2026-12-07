package com.contacomelas.backend.repository;

import com.contacomelas.backend.model.Conta;
import com.contacomelas.backend.model.TipoConta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ContaRepository extends JpaRepository<Conta, Long> {

    boolean existsByNumero(String numero);
    List<Conta> findByClienteId(Long clienteId);
    Optional<Conta> findByNumero(String numero);
    boolean existsByClienteIdAndTipo(Long clienteId, TipoConta tipo);
    Optional<Conta> findByClienteIdAndTipo(Long clienteId, TipoConta tipo);

}
