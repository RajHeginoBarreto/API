package com.projeto.apirest.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projeto.apirest.entities.Projeto;

public interface ProjetoRepository extends JpaRepository<Projeto, Long> {

    List<Projeto> findByResponsavelId(Long pessoaId);
}
