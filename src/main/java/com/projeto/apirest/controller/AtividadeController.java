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

import com.projeto.apirest.dto.AtividadeRequest;
import com.projeto.apirest.dto.AtividadeResponse;
import com.projeto.apirest.dto.ErroResponse;
import com.projeto.apirest.dto.Resultado;
import com.projeto.apirest.dto.StatusAtividadeRequest;
import com.projeto.apirest.entities.enums.StatusAtividade;
import com.projeto.apirest.service.AtividadeService;

@RestController
@RequestMapping("/atividades")
public class AtividadeController {

    private final AtividadeService atividadeService;

    public AtividadeController(AtividadeService atividadeService) {
        this.atividadeService = atividadeService;
    }

    // GET /atividades ou /atividades?status=PENDENTE (pendentes) / ?status=CONCLUIDA (concluídas)
    @GetMapping
    public List<AtividadeResponse> listar(@RequestParam(required = false) StatusAtividade status) {
        return atividadeService.listar(status);
    }

    // Consulta específica: atividades atrasadas ordenadas por prioridade
    @GetMapping("/atrasadas")
    public List<AtividadeResponse> listarAtrasadas() {
        return atividadeService.listarAtrasadas();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> buscarPorId(@PathVariable Long id) {
        Resultado<AtividadeResponse> resultado = atividadeService.buscarPorId(id);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    @PostMapping
    public ResponseEntity<Object> criar(@RequestBody AtividadeRequest dados) {
        Resultado<AtividadeResponse> resultado = atividadeService.criar(dados);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            AtividadeResponse criada = resultado.getDados();
            return ResponseEntity.created(URI.create("/atividades/" + criada.id())).body(criada);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> atualizar(@PathVariable Long id, @RequestBody AtividadeRequest dados) {
        Resultado<AtividadeResponse> resultado = atividadeService.atualizar(id, dados);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Object> alterarStatus(@PathVariable Long id, @RequestBody StatusAtividadeRequest dados) {
        Resultado<AtividadeResponse> resultado = atividadeService.alterarStatus(id, dados.status());
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.ok(resultado.getDados());
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> excluir(@PathVariable Long id) {
        Resultado<Void> resultado = atividadeService.excluir(id);
        if (resultado.temErro()) {
            return ResponseEntity.status(resultado.getStatus())
                    .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
        } else {
            return ResponseEntity.noContent().build();
        }
    }
}
