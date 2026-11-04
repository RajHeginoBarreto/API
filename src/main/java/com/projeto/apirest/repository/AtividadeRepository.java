package com.projeto.apirest.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projeto.apirest.entities.Atividade;
import com.projeto.apirest.entities.enums.StatusAtividade;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {

    List<Atividade> findByStatus(StatusAtividade status);

    List<Atividade> findByProjetoId(Long projetoId);

    List<Atividade> findByResponsavelId(Long pessoaId);

    List<Atividade> findByStatusNotAndDataFimBeforeOrderByDataFim(StatusAtividade status, LocalDate data);
}
