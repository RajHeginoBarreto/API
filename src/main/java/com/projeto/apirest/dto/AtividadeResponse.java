package com.projeto.apirest.dto;

import java.time.LocalDate;

import com.projeto.apirest.entities.Atividade;
import com.projeto.apirest.entities.Pessoa;
import com.projeto.apirest.entities.enums.Prioridade;
import com.projeto.apirest.entities.enums.StatusAtividade;

public record AtividadeResponse(
        Long id,
        String nome,
        String descricao,
        LocalDate dataInicio,
        LocalDate dataFim,
        StatusAtividade status,
        Prioridade prioridade,
        boolean atrasada,
        Long projetoId,
        String projetoNome,
        Long responsavelId,
        String responsavelNome) {

    public static AtividadeResponse from(Atividade atividade) {
        Pessoa responsavel = atividade.getResponsavel();
        boolean atrasada = atividade.getStatus() != StatusAtividade.CONCLUIDA
                && atividade.getDataFim().isBefore(LocalDate.now());
        return new AtividadeResponse(
                atividade.getId(),
                atividade.getNome(),
                atividade.getDescricao(),
                atividade.getDataInicio(),
                atividade.getDataFim(),
                atividade.getStatus(),
                atividade.getPrioridade(),
                atrasada,
                atividade.getProjeto().getId(),
                atividade.getProjeto().getNome(),
                responsavel != null ? responsavel.getId() : null,
                responsavel != null ? responsavel.getNome() : null);
    }
}
