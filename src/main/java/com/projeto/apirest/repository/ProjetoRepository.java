package com.projeto.apirest.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.projeto.apirest.entities.Projeto;
import com.projeto.apirest.entities.enums.StatusProjeto;

public interface ProjetoRepository extends JpaRepository<Projeto, Long> {

    List<Projeto> findByStatus(StatusProjeto status);

    List<Projeto> findByResponsavelId(Long responsavelId);

    boolean existsByResponsavelId(Long responsavelId);
}
