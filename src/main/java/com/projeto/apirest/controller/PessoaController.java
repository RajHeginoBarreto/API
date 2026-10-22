package com.projeto.apirest.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.projeto.apirest.dto.AtividadeResponse;
import com.projeto.apirest.dto.ErroResponse;
import com.projeto.apirest.dto.PessoaRequest;
import com.projeto.apirest.dto.PessoaResponse;
import com.projeto.apirest.dto.ProjetoResponse;
import com.projeto.apirest.dto.Resultado;
import com.projeto.apirest.service.AtividadeService;
import com.projeto.apirest.service.PessoaService;
import com.projeto.apirest.service.ProjetoService;

@RestController
@RequestMapping("/pessoas")
public class PessoaController {

    private final PessoaService pessoaService;
    private final AtividadeService atividadeService;
    private final ProjetoService projetoService;

    public PessoaController(PessoaService pessoaService, AtividadeService atividadeService,
            ProjetoService projetoService) {
        this.pessoaService = pessoaService;
        this.atividadeService = atividadeService;
        this.projetoService = projetoService;
    }

    @GetMapping
    public List<PessoaResponse> listar() {
        return pessoaService.listar();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> buscarPorId(@PathVariable Long id) {
        Resultado<PessoaResponse> resultado = pessoaService.buscarPorId(id);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    // Projetos sob responsabilidade da pessoa
    @GetMapping("/{id}/projetos")
    public ResponseEntity<Object> listarProjetos(@PathVariable Long id) {
        Resultado<List<ProjetoResponse>> resultado = projetoService.listarPorResponsavel(id);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    // Atividades sob responsabilidade da pessoa
    @GetMapping("/{id}/atividades")
    public ResponseEntity<Object> listarAtividades(@PathVariable Long id) {
        Resultado<List<AtividadeResponse>> resultado = atividadeService.listarPorResponsavel(id);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    @PostMapping
    public ResponseEntity<Object> criar(@RequestBody PessoaRequest dados) {
        Resultado<PessoaResponse> resultado = pessoaService.criar(dados);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            PessoaResponse criada = resultado.getDados();
            return ResponseEntity.created(URI.create("/pessoas/" + criada.id())).body(criada);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> atualizar(@PathVariable Long id, @RequestBody PessoaRequest dados) {
        Resultado<PessoaResponse> resultado = pessoaService.atualizar(id, dados);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> excluir(@PathVariable Long id) {
        Resultado<Void> resultado = pessoaService.excluir(id);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.noContent().build();
        }
    }
}
