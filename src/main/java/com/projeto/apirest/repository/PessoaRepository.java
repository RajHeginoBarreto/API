package com.projeto.apirest.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projeto.apirest.entities.Pessoa;

public interface PessoaRepository extends JpaRepository<Pessoa, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
