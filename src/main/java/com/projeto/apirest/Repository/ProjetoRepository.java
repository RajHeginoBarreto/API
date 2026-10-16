package com.projeto.apirest.Repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projeto.apirest.entities.Projeto;

public interface ProjetoRepository extends JpaRepository<Projeto, Long> {

}
