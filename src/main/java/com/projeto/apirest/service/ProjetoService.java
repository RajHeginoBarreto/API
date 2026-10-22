package com.projeto.apirest.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projeto.apirest.dto.ProjetoRequest;
import com.projeto.apirest.dto.ProjetoResponse;
import com.projeto.apirest.dto.Resultado;
import com.projeto.apirest.dto.ResumoProjetoResponse;
import com.projeto.apirest.entities.Atividade;
import com.projeto.apirest.entities.Pessoa;
import com.projeto.apirest.entities.Projeto;
import com.projeto.apirest.entities.enums.Prioridade;
import com.projeto.apirest.entities.enums.StatusAtividade;
import com.projeto.apirest.entities.enums.StatusProjeto;
import com.projeto.apirest.repository.AtividadeRepository;
import com.projeto.apirest.repository.ProjetoRepository;

@Service
public class ProjetoService {

    private final ProjetoRepository projetoRepository;
    private final AtividadeRepository atividadeRepository;
    private final PessoaService pessoaService;

    public ProjetoService(ProjetoRepository projetoRepository, AtividadeRepository atividadeRepository,
            PessoaService pessoaService) {
        this.projetoRepository = projetoRepository;
        this.atividadeRepository = atividadeRepository;
        this.pessoaService = pessoaService;
    }

    @Transactional(readOnly = true)
    public List<ProjetoResponse> listar(StatusProjeto status) {
        List<Projeto> projetos;
        if (status == null) {
            projetos = projetoRepository.findAll();
        } else {
            projetos = projetoRepository.findByStatus(status);
        }
        return projetos.stream().map(ProjetoResponse::from).toList();
    }

    // Projetos sob responsabilidade de uma pessoa
    @Transactional(readOnly = true)
    public Resultado<List<ProjetoResponse>> listarPorResponsavel(Long pessoaId) {
        if (pessoaService.buscarEntidade(pessoaId) == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Pessoa " + pessoaId + " não encontrada");
        } else {
            return Resultado.ok(projetoRepository.findByResponsavelId(pessoaId).stream()
                    .map(ProjetoResponse::from).toList());
        }
    }

    @Transactional(readOnly = true)
    public Resultado<ProjetoResponse> buscarPorId(Long id) {
        Projeto projeto = buscarEntidade(id);
        if (projeto == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Projeto " + id + " não encontrado");
        } else {
            return Resultado.ok(ProjetoResponse.from(projeto));
        }
    }

    // Usado também pelo AtividadeService. Retorna null quando o projeto não existe.
    public Projeto buscarEntidade(Long id) {
        return projetoRepository.findById(id).orElse(null);
    }

    @Transactional
    public Resultado<ProjetoResponse> criar(ProjetoRequest dados) {
        String erroCampos = validarCampos(dados);
        if (erroCampos != null) {
            return Resultado.erro(Resultado.DADOS_INVALIDOS, erroCampos);
        }

        // Regra: a data de término não pode ser anterior à de início
        if (dados.dataFim() != null && dados.dataFim().isBefore(dados.dataInicio())) {
            return Resultado.erro(Resultado.CONFLITO, "A data de término não pode ser anterior à data de início");
        }

        Pessoa responsavel = null;
        if (dados.responsavelId() != null) {
            responsavel = pessoaService.buscarEntidade(dados.responsavelId());
            if (responsavel == null) {
                return Resultado.erro(Resultado.NAO_ENCONTRADO, "Pessoa " + dados.responsavelId() + " não encontrada");
            }
        }

        Projeto projeto = new Projeto();
        preencher(projeto, dados, responsavel);
        projeto.setStatus(StatusProjeto.EM_ANDAMENTO);
        return Resultado.criado(ProjetoResponse.from(projetoRepository.save(projeto)));
    }

    @Transactional
    public Resultado<ProjetoResponse> atualizar(Long id, ProjetoRequest dados) {
        Projeto projeto = buscarEntidade(id);
        if (projeto == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Projeto " + id + " não encontrado");
        }

        // Regra: projeto concluído ou cancelado não pode ser editado
        if (projeto.getStatus() != StatusProjeto.EM_ANDAMENTO) {
            return Resultado.erro(Resultado.CONFLITO, "Projeto " + projeto.getStatus()
                    + " não pode ser alterado. Reabra o projeto (status EM_ANDAMENTO) antes de editá-lo.");
        }

        String erroCampos = validarCampos(dados);
        if (erroCampos != null) {
            return Resultado.erro(Resultado.DADOS_INVALIDOS, erroCampos);
        }

        if (dados.dataFim() != null && dados.dataFim().isBefore(dados.dataInicio())) {
            return Resultado.erro(Resultado.CONFLITO, "A data de término não pode ser anterior à data de início");
        }

        // Regra: ao mudar o período do projeto, as atividades já cadastradas precisam continuar dentro dele
        for (Atividade atividade : atividadeRepository.findByProjetoId(id)) {
            if (atividade.getDataInicio().isBefore(dados.dataInicio())) {
                return Resultado.erro(Resultado.CONFLITO, "O novo período do projeto deixaria a atividade '"
                        + atividade.getNome() + "' fora das datas do projeto");
            } else if (dados.dataFim() != null && atividade.getDataFim().isAfter(dados.dataFim())) {
                return Resultado.erro(Resultado.CONFLITO, "O novo período do projeto deixaria a atividade '"
                        + atividade.getNome() + "' fora das datas do projeto");
            }
        }

        Pessoa responsavel = null;
        if (dados.responsavelId() != null) {
            responsavel = pessoaService.buscarEntidade(dados.responsavelId());
            if (responsavel == null) {
                return Resultado.erro(Resultado.NAO_ENCONTRADO, "Pessoa " + dados.responsavelId() + " não encontrada");
            }
        }

        preencher(projeto, dados, responsavel);
        return Resultado.ok(ProjetoResponse.from(projetoRepository.save(projeto)));
    }

    @Transactional
    public Resultado<ProjetoResponse> alterarStatus(Long id, StatusProjeto novoStatus) {
        if (novoStatus == null) {
            return Resultado.erro(Resultado.DADOS_INVALIDOS, "O status é obrigatório");
        }

        Projeto projeto = buscarEntidade(id);
        if (projeto == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Projeto " + id + " não encontrado");
        }

        // Regra: um projeto não pode ser concluído enquanto tiver atividades não concluídas
        if (novoStatus == StatusProjeto.CONCLUIDO
                && atividadeRepository.existsByProjetoIdAndStatusNot(id, StatusAtividade.CONCLUIDA)) {
            return Resultado.erro(Resultado.CONFLITO,
                    "O projeto não pode ser concluído porque ainda possui atividades pendentes ou em andamento");
        }

        projeto.setStatus(novoStatus);
        return Resultado.ok(ProjetoResponse.from(projetoRepository.save(projeto)));
    }

    @Transactional
    public Resultado<Void> excluir(Long id) {
        Projeto projeto = buscarEntidade(id);
        if (projeto == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Projeto " + id + " não encontrado");
        }

        if (projeto.getStatus() == StatusProjeto.CONCLUIDO) {
            // Regra: projetos concluídos são histórico e não podem ser apagados
            return Resultado.erro(Resultado.CONFLITO, "Projetos concluídos não podem ser excluídos");
        } else if (projeto.getStatus() == StatusProjeto.EM_ANDAMENTO
                && atividadeRepository.existsByProjetoIdAndStatusNot(id, StatusAtividade.CONCLUIDA)) {
            // Regra: projeto em andamento só pode ser excluído se não tiver trabalho em aberto
            return Resultado.erro(Resultado.CONFLITO, "O projeto possui atividades pendentes ou em andamento. "
                    + "Conclua ou remova as atividades, ou cancele o projeto antes de excluí-lo.");
        } else {
            // As atividades do projeto são removidas junto, pois não existem sem ele
            atividadeRepository.deleteAll(atividadeRepository.findByProjetoId(id));
            projetoRepository.delete(projeto);
            return Resultado.semConteudo();
        }
    }

    // Consulta específica: andamento do projeto (quantas atividades em cada situação, % concluído, atrasos)
    @Transactional(readOnly = true)
    public Resultado<ResumoProjetoResponse> resumo(Long id) {
        Projeto projeto = buscarEntidade(id);
        if (projeto == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Projeto " + id + " não encontrado");
        }

        LocalDate hoje = LocalDate.now();
        long total = 0;
        long pendentes = 0;
        long emAndamento = 0;
        long concluidas = 0;
        long atrasadas = 0;

        for (Atividade atividade : atividadeRepository.findByProjetoId(id)) {
            total++;
            if (atividade.getStatus() == StatusAtividade.PENDENTE) {
                pendentes++;
            } else if (atividade.getStatus() == StatusAtividade.EM_ANDAMENTO) {
                emAndamento++;
            } else {
                concluidas++;
            }

            if (atividade.getStatus() != StatusAtividade.CONCLUIDA && atividade.getDataFim().isBefore(hoje)) {
                atrasadas++;
            }
        }

        double percentual;
        if (total == 0) {
            percentual = 0;
        } else {
            percentual = Math.round(concluidas * 1000.0 / total) / 10.0;
        }

        boolean podeSerConcluido = projeto.getStatus() == StatusProjeto.EM_ANDAMENTO && concluidas == total;

        return Resultado.ok(new ResumoProjetoResponse(projeto.getId(), projeto.getNome(), projeto.getStatus(),
                total, pendentes, emAndamento, concluidas, atrasadas, percentual, podeSerConcluido));
    }

    // Regra: não deve ser possível cadastrar informações essenciais em branco. Retorna null se estiver tudo certo.
    private String validarCampos(ProjetoRequest dados) {
        if (dados.nome() == null || dados.nome().isBlank()) {
            return "O nome do projeto é obrigatório";
        } else if (dados.nome().length() > 100) {
            return "O nome deve ter no máximo 100 caracteres";
        } else if (dados.descricao() != null && dados.descricao().length() > 500) {
            return "A descrição deve ter no máximo 500 caracteres";
        } else if (dados.dataInicio() == null) {
            return "A data de início é obrigatória";
        } else {
            return null;
        }
    }

    private void preencher(Projeto projeto, ProjetoRequest dados, Pessoa responsavel) {
        projeto.setResponsavel(responsavel);
        projeto.setNome(dados.nome().trim());
        projeto.setDescricao(dados.descricao());
        projeto.setDataInicio(dados.dataInicio());
        projeto.setDataFim(dados.dataFim());
        if (dados.prioridade() != null) {
            projeto.setPrioridade(dados.prioridade());
        } else {
            projeto.setPrioridade(Prioridade.MEDIA);
        }
    }
}
