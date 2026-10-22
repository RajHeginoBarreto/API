package com.projeto.apirest.dto;

import java.time.LocalDate;

import com.projeto.apirest.entities.Pessoa;
import com.projeto.apirest.entities.Projeto;
import com.projeto.apirest.entities.enums.Prioridade;
import com.projeto.apirest.entities.enums.StatusProjeto;

public record ProjetoResponse(
        Long id,
        String nome,
        String descricao,
        LocalDate dataInicio,
        LocalDate dataFim,
        StatusProjeto status,
        Prioridade prioridade,
        Long responsavelId,
        String responsavelNome) {

    public static ProjetoResponse from(Projeto projeto) {
        Pessoa responsavel = projeto.getResponsavel();
        return new ProjetoResponse(
                projeto.getId(),
                projeto.getNome(),
                projeto.getDescricao(),
                projeto.getDataInicio(),
                projeto.getDataFim(),
                projeto.getStatus(),
                projeto.getPrioridade(),
                responsavel != null ? responsavel.getId() : null,
                responsavel != null ? responsavel.getNome() : null);
    }
}
