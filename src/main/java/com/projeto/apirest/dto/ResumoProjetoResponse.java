package com.projeto.apirest.dto;

import com.projeto.apirest.entities.enums.StatusProjeto;

// Consulta específica: visão do andamento de um projeto
public record ResumoProjetoResponse(
        Long projetoId,
        String nome,
        StatusProjeto status,
        long totalAtividades,
        long pendentes,
        long emAndamento,
        long concluidas,
        long atrasadas,
        double percentualConcluido,
        boolean podeSerConcluido) {
}
