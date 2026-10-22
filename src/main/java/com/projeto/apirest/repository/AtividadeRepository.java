package com.projeto.apirest.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projeto.apirest.entities.Atividade;
import com.projeto.apirest.entities.enums.StatusAtividade;
import com.projeto.apirest.entities.enums.StatusProjeto;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {

    List<Atividade> findByStatus(StatusAtividade status);

    List<Atividade> findByProjetoId(Long projetoId);

    List<Atividade> findByProjetoIdAndStatus(Long projetoId, StatusAtividade status);

    List<Atividade> findByResponsavelId(Long responsavelId);

    // true se o projeto ainda tiver alguma atividade fora do status informado
    boolean existsByProjetoIdAndStatusNot(Long projetoId, StatusAtividade status);

    boolean existsByResponsavelId(Long responsavelId);

    // Atividades não concluídas com prazo vencido, ignorando projetos com o status informado
    List<Atividade> findByStatusNotAndDataFimBeforeAndProjetoStatusNot(
            StatusAtividade status, LocalDate data, StatusProjeto statusProjeto);
}
