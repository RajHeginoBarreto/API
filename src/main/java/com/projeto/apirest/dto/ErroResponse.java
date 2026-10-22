package com.projeto.apirest.dto;

import java.time.LocalDateTime;

// Corpo padrão das respostas de erro da API
public record ErroResponse(LocalDateTime timestamp, int status, String mensagem) {

    public ErroResponse(int status, String mensagem) {
        this(LocalDateTime.now(), status, mensagem);
    }
}
