package com.projeto.apirest.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.projeto.apirest.dto.AtividadeDTO;
import com.projeto.apirest.entities.Atividade;
import com.projeto.apirest.entities.Projeto;
import com.projeto.apirest.entities.enums.Prioridade;
import com.projeto.apirest.entities.enums.StatusAtividade;
import com.projeto.apirest.entities.enums.StatusProjeto;
import com.projeto.apirest.repository.AtividadeRepository;
import com.projeto.apirest.repository.PessoaRepository;
import com.projeto.apirest.repository.ProjetoRepository;

@Service
public class AtividadeService {

    @Autowired
    private AtividadeRepository atividadeRepository;

    @Autowired
    private ProjetoRepository projetoRepository;

    @Autowired
    private PessoaRepository pessoaRepository;

    public List<Atividade> listar() {
        return atividadeRepository.findAll();
    }

    public List<Atividade> listarPorStatus(StatusAtividade status) {
        return atividadeRepository.findByStatus(status);
    }

    public List<Atividade> listarAtrasadas() {
        return atividadeRepository.findByStatusNotAndDataFimBeforeOrderByDataFim(StatusAtividade.CONCLUIDA, LocalDate.now());
    }

    public Atividade buscarPorId(Long id) {
        return atividadeRepository.findById(id).orElse(null);
    }

    public String validar(AtividadeDTO dto) {
        if (dto.getNome() == null || dto.getNome().isBlank()) {
            return "O nome é obrigatório";
        }
        if (dto.getDataInicio() == null) {
            return "A data de início é obrigatória";
        }
        if (dto.getDataFim() == null) {
            return "A data de término é obrigatória";
        }
        if (dto.getProjetoId() == null) {
            return "O projeto é obrigatório";
        }

        Projeto projeto = projetoRepository.findById(dto.getProjetoId()).orElse(null);
        if (projeto == null) {
            return "Projeto não encontrado";
        }
        if (projeto.getStatus() != StatusProjeto.EM_ANDAMENTO) {
            return "O projeto não está em andamento";
        }
        if (dto.getDataFim().isBefore(dto.getDataInicio())) {
            return "A data de término não pode ser antes da data de início";
        }
        if (dto.getDataInicio().isBefore(projeto.getDataInicio()) || dto.getDataFim().isAfter(projeto.getDataFim())) {
            return "As datas da atividade devem estar dentro das datas do projeto";
        }
        if (dto.getResponsavelId() != null && !pessoaRepository.existsById(dto.getResponsavelId())) {
            return "Pessoa responsável não encontrada";
        }
        return null;
    }

    public Atividade criar(AtividadeDTO dto) {
        Atividade atividade = new Atividade();
        atividade.setStatus(StatusAtividade.PENDENTE);
        copiarDados(atividade, dto);
        return atividadeRepository.save(atividade);
    }

    public String validarAtualizacao(Atividade atividade, AtividadeDTO dto) {
        if (atividade.getStatus() == StatusAtividade.CONCLUIDA) {
            return "Atividade concluída não pode ser alterada";
        }
        return validar(dto);
    }

    public Atividade atualizar(Atividade atividade, AtividadeDTO dto) {
        copiarDados(atividade, dto);
        return atividadeRepository.save(atividade);
    }

    public String validarStatus(Atividade atividade) {
        if (atividade.getProjeto().getStatus() != StatusProjeto.EM_ANDAMENTO) {
            return "O projeto desta atividade não está em andamento";
        }
        return null;
    }

    public Atividade alterarStatus(Atividade atividade, StatusAtividade novoStatus) {
        atividade.setStatus(novoStatus);
        return atividadeRepository.save(atividade);
    }

    public String validarExclusao(Atividade atividade) {
        if (atividade.getStatus() == StatusAtividade.CONCLUIDA) {
            return "Atividade concluída não pode ser excluída";
        }
        return null;
    }

    public void excluir(Atividade atividade) {
        atividadeRepository.delete(atividade);
    }

    private void copiarDados(Atividade atividade, AtividadeDTO dto) {
        atividade.setNome(dto.getNome());
        atividade.setDescricao(dto.getDescricao());
        atividade.setDataInicio(dto.getDataInicio());
        atividade.setDataFim(dto.getDataFim());
        atividade.setProjeto(projetoRepository.findById(dto.getProjetoId()).orElse(null));

        if (dto.getPrioridade() == null) {
            atividade.setPrioridade(Prioridade.MEDIA);
        } else {
            atividade.setPrioridade(dto.getPrioridade());
        }

        if (dto.getResponsavelId() == null) {
            atividade.setResponsavel(null);
        } else {
            atividade.setResponsavel(pessoaRepository.findById(dto.getResponsavelId()).orElse(null));
        }
    }
}
