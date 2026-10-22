package com.projeto.apirest.controller;

import java.net.URI;
import java.util.List;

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

import com.projeto.apirest.dto.AtividadeResponse;
import com.projeto.apirest.dto.ErroResponse;
import com.projeto.apirest.dto.ProjetoRequest;
import com.projeto.apirest.dto.ProjetoResponse;
import com.projeto.apirest.dto.Resultado;
import com.projeto.apirest.dto.ResumoProjetoResponse;
import com.projeto.apirest.dto.StatusProjetoRequest;
import com.projeto.apirest.entities.enums.StatusAtividade;
import com.projeto.apirest.entities.enums.StatusProjeto;
import com.projeto.apirest.service.AtividadeService;
import com.projeto.apirest.service.ProjetoService;

@RestController
@RequestMapping("/projetos")
public class ProjetoController {

    private final ProjetoService projetoService;
    private final AtividadeService atividadeService;

    public ProjetoController(ProjetoService projetoService, AtividadeService atividadeService) {
        this.projetoService = projetoService;
        this.atividadeService = atividadeService;
    }

    // GET /projetos ou /projetos?status=EM_ANDAMENTO
    @GetMapping
    public List<ProjetoResponse> listar(@RequestParam(required = false) StatusProjeto status) {
        return projetoService.listar(status);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> buscarPorId(@PathVariable Long id) {
        Resultado<ProjetoResponse> resultado = projetoService.buscarPorId(id);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    // Atividades que pertencem ao projeto, opcionalmente filtradas por status
    @GetMapping("/{id}/atividades")
    public ResponseEntity<Object> listarAtividades(@PathVariable Long id,
            @RequestParam(required = false) StatusAtividade status) {
        Resultado<List<AtividadeResponse>> resultado = atividadeService.listarPorProjeto(id, status);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    // Consulta específica: resumo do andamento do projeto
    @GetMapping("/{id}/resumo")
    public ResponseEntity<Object> resumo(@PathVariable Long id) {
        Resultado<ResumoProjetoResponse> resultado = projetoService.resumo(id);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    @PostMapping
    public ResponseEntity<Object> criar(@RequestBody ProjetoRequest dados) {
        Resultado<ProjetoResponse> resultado = projetoService.criar(dados);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            ProjetoResponse criado = resultado.getDados();
            return ResponseEntity.created(URI.create("/projetos/" + criado.id())).body(criado);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> atualizar(@PathVariable Long id, @RequestBody ProjetoRequest dados) {
        Resultado<ProjetoResponse> resultado = projetoService.atualizar(id, dados);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Object> alterarStatus(@PathVariable Long id, @RequestBody StatusProjetoRequest dados) {
        Resultado<ProjetoResponse> resultado = projetoService.alterarStatus(id, dados.status());
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> excluir(@PathVariable Long id) {
        Resultado<Void> resultado = projetoService.excluir(id);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.noContent().build();
        }
    }
}
