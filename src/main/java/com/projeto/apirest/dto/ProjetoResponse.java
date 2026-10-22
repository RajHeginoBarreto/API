package com.projeto.apirest.dto;

import java.time.LocalDate;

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
        Prioridade prioridade) {

    public static ProjetoResponse from(Projeto projeto) {
        return new ProjetoResponse(
                projeto.getId(),
                projeto.getNome(),
                projeto.getDescricao(),
                projeto.getDataInicio(),
                projeto.getDataFim(),
                projeto.getStatus(),
                projeto.getPrioridade());
    }
}
