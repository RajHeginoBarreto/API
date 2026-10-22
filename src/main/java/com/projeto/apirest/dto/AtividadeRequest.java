package com.projeto.apirest.dto;

import java.time.LocalDate;

import com.projeto.apirest.entities.enums.Prioridade;

// Dados recebidos para cadastrar/alterar uma atividade (o status é alterado por endpoint próprio).
// Os campos obrigatórios são conferidos no AtividadeService.
public record AtividadeRequest(
        String nome,
        String descricao,
        LocalDate dataInicio,
        LocalDate dataFim,
        Prioridade prioridade,
        Long projetoId,
        Long responsavelId) {
}
