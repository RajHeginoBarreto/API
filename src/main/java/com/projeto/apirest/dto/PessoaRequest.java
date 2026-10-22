package com.projeto.apirest.dto;

// Os campos obrigatórios são conferidos no PessoaService
public record PessoaRequest(String nome, String email) {
}
