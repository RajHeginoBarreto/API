package com.projeto.apirest.dto;

import java.time.LocalDate;

import com.projeto.apirest.entities.enums.Prioridade;

// Dados recebidos para cadastrar/alterar um projeto (o status é alterado por endpoint próprio).
// Os campos obrigatórios são conferidos no ProjetoService.
public record ProjetoRequest(
        String nome,
        String descricao,
        LocalDate dataInicio,
        LocalDate dataFim,
        Prioridade prioridade,
        Long responsavelId) {
}
