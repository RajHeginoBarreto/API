package com.projeto.apirest.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.projeto.apirest.dto.ProjetoDTO;
import com.projeto.apirest.entities.Atividade;
import com.projeto.apirest.entities.Projeto;
import com.projeto.apirest.entities.enums.Prioridade;
import com.projeto.apirest.entities.enums.StatusAtividade;
import com.projeto.apirest.entities.enums.StatusProjeto;
import com.projeto.apirest.repository.AtividadeRepository;
import com.projeto.apirest.repository.PessoaRepository;
import com.projeto.apirest.repository.ProjetoRepository;

@Service
public class ProjetoService {

    @Autowired
    private ProjetoRepository projetoRepository;

    @Autowired
    private AtividadeRepository atividadeRepository;

    @Autowired
    private PessoaRepository pessoaRepository;

    public List<Projeto> listar() {
        return projetoRepository.findAll();
    }

    public Projeto buscarPorId(Long id) {
        return projetoRepository.findById(id).orElse(null);
    }

    public List<Atividade> listarAtividades(Long id) {
        return atividadeRepository.findByProjetoId(id);
    }

    public String validar(ProjetoDTO dto) {
        if (dto.getNome() == null || dto.getNome().isBlank()) {
            return "O nome é obrigatório";
        }
        if (dto.getDataInicio() == null) {
            return "A data de início é obrigatória";
        }
        if (dto.getDataFim() == null) {
            return "A data de término é obrigatória";
        }
        if (dto.getDataFim().isBefore(dto.getDataInicio())) {
            return "A data de término não pode ser antes da data de início";
        }
        if (dto.getResponsavelId() != null && !pessoaRepository.existsById(dto.getResponsavelId())) {
            return "Pessoa responsável não encontrada";
        }
        return null;
    }

    public Projeto criar(ProjetoDTO dto) {
        Projeto projeto = new Projeto();
        projeto.setStatus(StatusProjeto.EM_ANDAMENTO);
        copiarDados(projeto, dto);
        return projetoRepository.save(projeto);
    }

    public String validarAtualizacao(Projeto projeto, ProjetoDTO dto) {
        if (projeto.getStatus() != StatusProjeto.EM_ANDAMENTO) {
            return "Só é possível alterar projetos em andamento";
        }

        String erro = validar(dto);
        if (erro != null) {
            return erro;
        }

        List<Atividade> atividades = atividadeRepository.findByProjetoId(projeto.getId());
        for (Atividade atividade : atividades) {
            if (atividade.getDataInicio().isBefore(dto.getDataInicio())
                    || atividade.getDataFim().isAfter(dto.getDataFim())) {
                return "Existem atividades fora das novas datas do projeto";
            }
        }
        return null;
    }

    public Projeto atualizar(Projeto projeto, ProjetoDTO dto) {
        copiarDados(projeto, dto);
        return projetoRepository.save(projeto);
    }

    public String validarStatus(Projeto projeto, StatusProjeto novoStatus) {
        if (projeto.getStatus() == StatusProjeto.CONCLUIDO) {
            return "Projeto concluído não pode mudar de status";
        }
        if (novoStatus == StatusProjeto.CONCLUIDO && temAtividadePendente(projeto)) {
            return "O projeto ainda possui atividades pendentes";
        }
        return null;
    }

    public Projeto alterarStatus(Projeto projeto, StatusProjeto novoStatus) {
        projeto.setStatus(novoStatus);
        return projetoRepository.save(projeto);
    }

    public String validarExclusao(Projeto projeto) {
        if (projeto.getStatus() == StatusProjeto.CONCLUIDO) {
            return "Projeto concluído não pode ser excluído";
        }
        if (projeto.getStatus() == StatusProjeto.EM_ANDAMENTO && temAtividadePendente(projeto)) {
            return "O projeto possui atividades pendentes. Cancele o projeto antes de excluir";
        }
        return null;
    }

    public void excluir(Projeto projeto) {
        List<Atividade> atividades = atividadeRepository.findByProjetoId(projeto.getId());
        atividadeRepository.deleteAll(atividades);
        projetoRepository.delete(projeto);
    }

    private boolean temAtividadePendente(Projeto projeto) {
        List<Atividade> atividades = atividadeRepository.findByProjetoId(projeto.getId());
        for (Atividade atividade : atividades) {
            if (atividade.getStatus() != StatusAtividade.CONCLUIDA) {
                return true;
            }
        }
        return false;
    }

    private void copiarDados(Projeto projeto, ProjetoDTO dto) {
        projeto.setNome(dto.getNome());
        projeto.setDescricao(dto.getDescricao());
        projeto.setDataInicio(dto.getDataInicio());
        projeto.setDataFim(dto.getDataFim());

        if (dto.getPrioridade() == null) {
            projeto.setPrioridade(Prioridade.MEDIA);
        } else {
            projeto.setPrioridade(dto.getPrioridade());
        }

        if (dto.getResponsavelId() == null) {
            projeto.setResponsavel(null);
        } else {
            projeto.setResponsavel(pessoaRepository.findById(dto.getResponsavelId()).orElse(null));
        }
    }
}
