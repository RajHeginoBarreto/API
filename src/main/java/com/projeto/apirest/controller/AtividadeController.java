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

import com.projeto.apirest.dto.AtividadeDTO;
import com.projeto.apirest.entities.Atividade;
import com.projeto.apirest.entities.enums.StatusAtividade;
import com.projeto.apirest.service.AtividadeService;

@RestController
@RequestMapping("/atividades")
public class AtividadeController {

    @Autowired
    private AtividadeService atividadeService;

    @GetMapping
    public List<Atividade> listar(@RequestParam(required = false) StatusAtividade status) {
        if (status == null) {
            return atividadeService.listar();
        }
        return atividadeService.listarPorStatus(status);
    }

    @GetMapping("/atrasadas")
    public List<Atividade> listarAtrasadas() {
        return atividadeService.listarAtrasadas();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> buscarPorId(@PathVariable Long id) {
        Atividade atividade = atividadeService.buscarPorId(id);
        if (atividade == null) {
            return ResponseEntity.status(404).body("Atividade não encontrada");
        }
        return ResponseEntity.ok(atividade);
    }

    @PostMapping
    public ResponseEntity<Object> criar(@RequestBody AtividadeDTO dto) {
        String erro = atividadeService.validar(dto);
        if (erro != null) {
            return ResponseEntity.status(400).body(erro);
        }
        return ResponseEntity.status(201).body(atividadeService.criar(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> atualizar(@PathVariable Long id, @RequestBody AtividadeDTO dto) {
        Atividade atividade = atividadeService.buscarPorId(id);
        if (atividade == null) {
            return ResponseEntity.status(404).body("Atividade não encontrada");
        }

        String erro = atividadeService.validarAtualizacao(atividade, dto);
        if (erro != null) {
            return ResponseEntity.status(400).body(erro);
        }
        return ResponseEntity.ok(atividadeService.atualizar(atividade, dto));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Object> alterarStatus(@PathVariable Long id, @RequestParam StatusAtividade status) {
        Atividade atividade = atividadeService.buscarPorId(id);
        if (atividade == null) {
            return ResponseEntity.status(404).body("Atividade não encontrada");
        }

        String erro = atividadeService.validarStatus(atividade);
        if (erro != null) {
            return ResponseEntity.status(400).body(erro);
        }
        return ResponseEntity.ok(atividadeService.alterarStatus(atividade, status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> excluir(@PathVariable Long id) {
        Atividade atividade = atividadeService.buscarPorId(id);
        if (atividade == null) {
            return ResponseEntity.status(404).body("Atividade não encontrada");
        }

        String erro = atividadeService.validarExclusao(atividade);
        if (erro != null) {
            return ResponseEntity.status(400).body(erro);
        }
        atividadeService.excluir(atividade);
        return ResponseEntity.status(204).build();
    }
}
