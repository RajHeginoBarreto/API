package com.projeto.apirest.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.projeto.apirest.dto.ProjetoDTO;
import com.projeto.apirest.entities.Projeto;
import com.projeto.apirest.entities.enums.StatusProjeto;
import com.projeto.apirest.service.ProjetoService;

@RestController
@RequestMapping("/projetos")
public class ProjetoController {

    @Autowired
    private ProjetoService projetoService;

    @GetMapping
    public List<Projeto> listar() {
        return projetoService.listar();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> buscarPorId(@PathVariable Long id) {
        Projeto projeto = projetoService.buscarPorId(id);
        if (projeto == null) {
            return ResponseEntity.status(404).body("Projeto não encontrado");
        }
        return ResponseEntity.ok(projeto);
    }

    @GetMapping("/{id}/atividades")
    public ResponseEntity<Object> listarAtividades(@PathVariable Long id) {
        Projeto projeto = projetoService.buscarPorId(id);
        if (projeto == null) {
            return ResponseEntity.status(404).body("Projeto não encontrado");
        }
        return ResponseEntity.ok(projetoService.listarAtividades(id));
    }

    @PostMapping
    public ResponseEntity<Object> criar(@RequestBody ProjetoDTO dto) {
        String erro = projetoService.validar(dto);
        if (erro != null) {
            return ResponseEntity.status(400).body(erro);
        }
        return ResponseEntity.status(201).body(projetoService.criar(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> atualizar(@PathVariable Long id, @RequestBody ProjetoDTO dto) {
        Projeto projeto = projetoService.buscarPorId(id);
        if (projeto == null) {
            return ResponseEntity.status(404).body("Projeto não encontrado");
        }

        String erro = projetoService.validarAtualizacao(projeto, dto);
        if (erro != null) {
            return ResponseEntity.status(400).body(erro);
        }
        return ResponseEntity.ok(projetoService.atualizar(projeto, dto));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Object> alterarStatus(@PathVariable Long id, @RequestParam StatusProjeto status) {
        Projeto projeto = projetoService.buscarPorId(id);
        if (projeto == null) {
            return ResponseEntity.status(404).body("Projeto não encontrado");
        }

        String erro = projetoService.validarStatus(projeto, status);
        if (erro != null) {
            return ResponseEntity.status(400).body(erro);
        }
        return ResponseEntity.ok(projetoService.alterarStatus(projeto, status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> excluir(@PathVariable Long id) {
        Projeto projeto = projetoService.buscarPorId(id);
        if (projeto == null) {
            return ResponseEntity.status(404).body("Projeto não encontrado");
        }

        String erro = projetoService.validarExclusao(projeto);
        if (erro != null) {
            return ResponseEntity.status(400).body(erro);
        }
        projetoService.excluir(projeto);
        return ResponseEntity.status(204).build();
    }
}
