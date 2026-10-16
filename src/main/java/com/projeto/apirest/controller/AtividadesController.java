package com.projeto.apirest.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.projeto.apirest.entities.Atividades;
import com.projeto.apirest.service.AtividadeService;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;



@RestController 
@RequestMapping("/atividades")
public class AtividadesController {

    private final AtividadeService atividadeService;

    public AtividadesController( AtividadeService atividadeService) {
        this.atividadeService = atividadeService;
    }

    @GetMapping
    public List<Atividades> listar() {
        return atividadeService.listar();
    }

    @GetMapping("/{id}")
    public Optional<Atividades> buscarPorId(@PathVariable Long id) {
        return atividadeService.buscarPorId(id);
    }

    @PostMapping
    public Atividades criar(@RequestBody Atividades atividade) {
        return atividadeService.salvar(atividade);
    }

    @PutMapping("/{id}")
    public Atividades atualizar(@PathVariable Long id, @RequestBody Atividades atividade) {
        atividade.setId(id);
        return atividadeService.salvar(atividade);
    }

    @DeleteMapping("/{id}")
    public void excluir(@PathVariable Long id) {
        atividadeService.excluir(id);
    }
    
}
    


