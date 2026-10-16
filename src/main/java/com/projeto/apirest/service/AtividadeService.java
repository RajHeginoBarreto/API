package com.projeto.apirest.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.projeto.apirest.entities.Atividades;
import com.projeto.apirest.Repository.AtividadesRepository;

@Service 
public class AtividadeService {

    private final AtividadesRepository atividadesRepository;

    public AtividadeService( AtividadesRepository atividadesRepository) {
        this.atividadesRepository = atividadesRepository;
    }

    public List<Atividades> listar() {
        return atividadesRepository.findAll();
    }

    public Optional<Atividades> buscarPorId(Long id) {
        return atividadesRepository.findById(id);
    }

    public Atividades salvar(Atividades atividade) {
        return atividadesRepository.save(atividade);
    }

    public void excluir(Long id) {
        atividadesRepository.deleteById(id);
    }
}
