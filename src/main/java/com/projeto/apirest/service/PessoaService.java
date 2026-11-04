package com.projeto.apirest.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.projeto.apirest.dto.PessoaDTO;
import com.projeto.apirest.entities.Atividade;
import com.projeto.apirest.entities.Pessoa;
import com.projeto.apirest.entities.Projeto;
import com.projeto.apirest.repository.AtividadeRepository;
import com.projeto.apirest.repository.PessoaRepository;
import com.projeto.apirest.repository.ProjetoRepository;

@Service
public class PessoaService {

    @Autowired
    private PessoaRepository pessoaRepository;

    @Autowired
    private ProjetoRepository projetoRepository;

    @Autowired
    private AtividadeRepository atividadeRepository;

    public List<Pessoa> listar() {
        return pessoaRepository.findAll();
    }

    public Pessoa buscarPorId(Long id) {
        return pessoaRepository.findById(id).orElse(null);
    }

    public List<Projeto> listarProjetos(Long id) {
        return projetoRepository.findByResponsavelId(id);
    }

    public List<Atividade> listarAtividades(Long id) {
        return atividadeRepository.findByResponsavelId(id);
    }

    public String validar(PessoaDTO dto) {
        if (dto.getNome() == null || dto.getNome().isBlank()) {
            return "O nome é obrigatório";
        }
        if (dto.getEmail() == null || dto.getEmail().isBlank()) {
            return "O e-mail é obrigatório";
        }
        return null;
    }

    public Pessoa criar(PessoaDTO dto) {
        Pessoa pessoa = new Pessoa();
        pessoa.setNome(dto.getNome());
        pessoa.setEmail(dto.getEmail());
        return pessoaRepository.save(pessoa);
    }

    public Pessoa atualizar(Pessoa pessoa, PessoaDTO dto) {
        pessoa.setNome(dto.getNome());
        pessoa.setEmail(dto.getEmail());
        return pessoaRepository.save(pessoa);
    }

    public String validarExclusao(Pessoa pessoa) {
        if (!projetoRepository.findByResponsavelId(pessoa.getId()).isEmpty()) {
            return "A pessoa é responsável por projetos";
        }
        if (!atividadeRepository.findByResponsavelId(pessoa.getId()).isEmpty()) {
            return "A pessoa é responsável por atividades";
        }
        return null;
    }

    public void excluir(Pessoa pessoa) {
        pessoaRepository.delete(pessoa);
    }
}
