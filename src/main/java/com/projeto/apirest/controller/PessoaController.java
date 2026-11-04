package com.projeto.apirest.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.projeto.apirest.dto.PessoaDTO;
import com.projeto.apirest.entities.Pessoa;
import com.projeto.apirest.service.PessoaService;

@RestController
@RequestMapping("/pessoas")
public class PessoaController {

    @Autowired
    private PessoaService pessoaService;

    @GetMapping
    public List<Pessoa> listar() {
        return pessoaService.listar();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> buscarPorId(@PathVariable Long id) {
        Pessoa pessoa = pessoaService.buscarPorId(id);
        if (pessoa == null) {
            return ResponseEntity.status(404).body("Pessoa não encontrada");
        }
        return ResponseEntity.ok(pessoa);
    }

    @GetMapping("/{id}/projetos")
    public ResponseEntity<Object> listarProjetos(@PathVariable Long id) {
        Pessoa pessoa = pessoaService.buscarPorId(id);
        if (pessoa == null) {
            return ResponseEntity.status(404).body("Pessoa não encontrada");
        }
        return ResponseEntity.ok(pessoaService.listarProjetos(id));
    }

    @GetMapping("/{id}/atividades")
    public ResponseEntity<Object> listarAtividades(@PathVariable Long id) {
        Pessoa pessoa = pessoaService.buscarPorId(id);
        if (pessoa == null) {
            return ResponseEntity.status(404).body("Pessoa não encontrada");
        }
        return ResponseEntity.ok(pessoaService.listarAtividades(id));
    }

    @PostMapping
    public ResponseEntity<Object> criar(@RequestBody PessoaDTO dto) {
        String erro = pessoaService.validar(dto);
        if (erro != null) {
            return ResponseEntity.status(400).body(erro);
        }
        return ResponseEntity.status(201).body(pessoaService.criar(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> atualizar(@PathVariable Long id, @RequestBody PessoaDTO dto) {
        Pessoa pessoa = pessoaService.buscarPorId(id);
        if (pessoa == null) {
            return ResponseEntity.status(404).body("Pessoa não encontrada");
        }

        String erro = pessoaService.validar(dto);
        if (erro != null) {
            return ResponseEntity.status(400).body(erro);
        }
        return ResponseEntity.ok(pessoaService.atualizar(pessoa, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> excluir(@PathVariable Long id) {
        Pessoa pessoa = pessoaService.buscarPorId(id);
        if (pessoa == null) {
            return ResponseEntity.status(404).body("Pessoa não encontrada");
        }

        String erro = pessoaService.validarExclusao(pessoa);
        if (erro != null) {
            return ResponseEntity.status(400).body(erro);
        }
        pessoaService.excluir(pessoa);
        return ResponseEntity.status(204).build();
    }
}
