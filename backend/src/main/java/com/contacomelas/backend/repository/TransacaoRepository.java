package com.contacomelas.backend.repository;

import com.contacomelas.backend.model.StatusTransacao;
import com.contacomelas.backend.model.Transacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

    List<Transacao> findByContaOrigemIdAndDataHoraAfter(Long contaId, LocalDateTime desde);
    boolean existsByContaOrigemIdAndContaDestinoIdAndStatus(Long contaOrigemId, Long contaDestinoId, StatusTransacao status);
    List<Transacao> findTop10ByContaOrigemIdOrderByDataHoraDesc(Long contaId);
    List<Transacao> findByStatus(StatusTransacao status);
    boolean existsByContaOrigemIdAndStatus(Long contaId, StatusTransacao status);
    List<Transacao> findByStatusAndDataLiberacaoBefore(StatusTransacao status, LocalDateTime agora);
    List<Transacao> findTop10ByContaOrigemIdOrContaDestinoIdOrderByDataHoraDesc(
            Long contaOrigemId,
            Long contaDestinoId
    );

}
