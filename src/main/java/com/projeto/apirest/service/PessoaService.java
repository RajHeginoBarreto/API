package com.projeto.apirest.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projeto.apirest.dto.PessoaRequest;
import com.projeto.apirest.dto.PessoaResponse;
import com.projeto.apirest.dto.Resultado;
import com.projeto.apirest.entities.Pessoa;
import com.projeto.apirest.repository.AtividadeRepository;
import com.projeto.apirest.repository.PessoaRepository;
import com.projeto.apirest.repository.ProjetoRepository;

@Service
public class PessoaService {

    private final PessoaRepository pessoaRepository;
    private final AtividadeRepository atividadeRepository;
    private final ProjetoRepository projetoRepository;

    public PessoaService(PessoaRepository pessoaRepository, AtividadeRepository atividadeRepository,
            ProjetoRepository projetoRepository) {
        this.pessoaRepository = pessoaRepository;
        this.atividadeRepository = atividadeRepository;
        this.projetoRepository = projetoRepository;
    }

    @Transactional(readOnly = true)
    public List<PessoaResponse> listar() {
        return pessoaRepository.findAll().stream().map(PessoaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public Resultado<PessoaResponse> buscarPorId(Long id) {
        Pessoa pessoa = buscarEntidade(id);
        if (pessoa == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Pessoa " + id + " não encontrada");
        } else {
            return Resultado.ok(PessoaResponse.from(pessoa));
        }
    }

    // Usado também pelo AtividadeService. Retorna null quando a pessoa não existe.
    public Pessoa buscarEntidade(Long id) {
        return pessoaRepository.findById(id).orElse(null);
    }

    @Transactional
    public Resultado<PessoaResponse> criar(PessoaRequest dados) {
        String erroCampos = validarCampos(dados);
        if (erroCampos != null) {
            return Resultado.erro(Resultado.DADOS_INVALIDOS, erroCampos);
        }

        if (pessoaRepository.existsByEmailIgnoreCase(dados.email().trim())) {
            return Resultado.erro(Resultado.CONFLITO, "Já existe uma pessoa cadastrada com este e-mail");
        } else {
            Pessoa pessoa = new Pessoa();
            preencher(pessoa, dados);
            return Resultado.criado(PessoaResponse.from(pessoaRepository.save(pessoa)));
        }
    }

    @Transactional
    public Resultado<PessoaResponse> atualizar(Long id, PessoaRequest dados) {
        Pessoa pessoa = buscarEntidade(id);
        if (pessoa == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Pessoa " + id + " não encontrada");
        }

        String erroCampos = validarCampos(dados);
        if (erroCampos != null) {
            return Resultado.erro(Resultado.DADOS_INVALIDOS, erroCampos);
        }

        if (pessoaRepository.existsByEmailIgnoreCaseAndIdNot(dados.email().trim(), id)) {
            return Resultado.erro(Resultado.CONFLITO, "Já existe outra pessoa cadastrada com este e-mail");
        } else {
            preencher(pessoa, dados);
            return Resultado.ok(PessoaResponse.from(pessoaRepository.save(pessoa)));
        }
    }

    @Transactional
    public Resultado<Void> excluir(Long id) {
        Pessoa pessoa = buscarEntidade(id);

        if (pessoa == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Pessoa " + id + " não encontrada");
        } else if (projetoRepository.existsByResponsavelId(id)) {
            return Resultado.erro(Resultado.CONFLITO,
                    "A pessoa é responsável por projetos. Troque o responsável antes de excluí-la.");
        } else if (atividadeRepository.existsByResponsavelId(id)) {
            return Resultado.erro(Resultado.CONFLITO,
                    "A pessoa é responsável por atividades. Troque o responsável antes de excluí-la.");
        } else {
            pessoaRepository.delete(pessoa);
            return Resultado.semConteudo();
        }
    }

    // Retorna a mensagem do primeiro problema encontrado, ou null se estiver tudo certo
    private String validarCampos(PessoaRequest dados) {
        if (dados.nome() == null || dados.nome().isBlank()) {
            return "O nome é obrigatório";
        } else if (dados.nome().length() > 100) {
            return "O nome deve ter no máximo 100 caracteres";
        } else if (dados.email() == null || dados.email().isBlank()) {
            return "O e-mail é obrigatório";
        } else if (!dados.email().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return "E-mail inválido";
        } else if (dados.email().length() > 150) {
            return "O e-mail deve ter no máximo 150 caracteres";
        } else {
            return null;
        }
    }

    private void preencher(Pessoa pessoa, PessoaRequest dados) {
        pessoa.setNome(dados.nome().trim());
        pessoa.setEmail(dados.email().trim().toLowerCase());
    }
}
