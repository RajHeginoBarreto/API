package com.projeto.apirest.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.projeto.apirest.dto.AtividadeRequest;
import com.projeto.apirest.dto.AtividadeResponse;
import com.projeto.apirest.dto.Resultado;
import com.projeto.apirest.entities.Atividade;
import com.projeto.apirest.entities.Pessoa;
import com.projeto.apirest.entities.Projeto;
import com.projeto.apirest.entities.enums.Prioridade;
import com.projeto.apirest.entities.enums.StatusAtividade;
import com.projeto.apirest.entities.enums.StatusProjeto;
import com.projeto.apirest.repository.AtividadeRepository;

@Service
public class AtividadeService {

    private final AtividadeRepository atividadeRepository;
    private final ProjetoService projetoService;
    private final PessoaService pessoaService;

    public AtividadeService(AtividadeRepository atividadeRepository, ProjetoService projetoService,
            PessoaService pessoaService) {
        this.atividadeRepository = atividadeRepository;
        this.projetoService = projetoService;
        this.pessoaService = pessoaService;
    }

    @Transactional(readOnly = true)
    public List<AtividadeResponse> listar(StatusAtividade status) {
        List<Atividade> atividades;
        if (status == null) {
            atividades = atividadeRepository.findAll();
        } else {
            atividades = atividadeRepository.findByStatus(status);
        }
        return atividades.stream().map(AtividadeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public Resultado<AtividadeResponse> buscarPorId(Long id) {
        Atividade atividade = atividadeRepository.findById(id).orElse(null);
        if (atividade == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Atividade " + id + " não encontrada");
        } else {
            return Resultado.ok(AtividadeResponse.from(atividade));
        }
    }

    @Transactional(readOnly = true)
    public Resultado<List<AtividadeResponse>> listarPorProjeto(Long projetoId, StatusAtividade status) {
        if (projetoService.buscarEntidade(projetoId) == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Projeto " + projetoId + " não encontrado");
        }

        List<Atividade> atividades;
        if (status == null) {
            atividades = atividadeRepository.findByProjetoId(projetoId);
        } else {
            atividades = atividadeRepository.findByProjetoIdAndStatus(projetoId, status);
        }
        return Resultado.ok(atividades.stream().map(AtividadeResponse::from).toList());
    }

    @Transactional(readOnly = true)
    public Resultado<List<AtividadeResponse>> listarPorResponsavel(Long pessoaId) {
        if (pessoaService.buscarEntidade(pessoaId) == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Pessoa " + pessoaId + " não encontrada");
        } else {
            return Resultado.ok(atividadeRepository.findByResponsavelId(pessoaId).stream()
                    .map(AtividadeResponse::from).toList());
        }
    }

    // Consulta específica: atividades atrasadas (prazo vencido e não concluídas), da maior para a menor
    // prioridade e, dentro da mesma prioridade, do prazo mais antigo para o mais recente
    @Transactional(readOnly = true)
    public List<AtividadeResponse> listarAtrasadas() {
        return atividadeRepository
                .findByStatusNotAndDataFimBeforeAndProjetoStatusNot(StatusAtividade.CONCLUIDA, LocalDate.now(),
                        StatusProjeto.CANCELADO)
                .stream()
                .sorted(Comparator.comparing(Atividade::getPrioridade).reversed()
                        .thenComparing(Atividade::getDataFim))
                .map(AtividadeResponse::from)
                .toList();
    }

    @Transactional
    public Resultado<AtividadeResponse> criar(AtividadeRequest dados) {
        String erroCampos = validarCampos(dados);
        if (erroCampos != null) {
            return Resultado.erro(Resultado.DADOS_INVALIDOS, erroCampos);
        }

        // Regra: uma atividade não pode existir sem estar vinculada a um projeto
        Projeto projeto = projetoService.buscarEntidade(dados.projetoId());
        if (projeto == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Projeto " + dados.projetoId() + " não encontrado");
        }

        // Regra: só é possível adicionar atividades a projetos em andamento
        if (projeto.getStatus() != StatusProjeto.EM_ANDAMENTO) {
            return Resultado.erro(Resultado.CONFLITO, projetoFechado(projeto));
        }

        String erroDatas = validarDatas(dados, projeto);
        if (erroDatas != null) {
            return Resultado.erro(Resultado.CONFLITO, erroDatas);
        }

        Pessoa responsavel = null;
        if (dados.responsavelId() != null) {
            responsavel = pessoaService.buscarEntidade(dados.responsavelId());
            if (responsavel == null) {
                return Resultado.erro(Resultado.NAO_ENCONTRADO, "Pessoa " + dados.responsavelId() + " não encontrada");
            }
        }

        Atividade atividade = new Atividade();
        preencher(atividade, dados, projeto, responsavel);
        atividade.setStatus(StatusAtividade.PENDENTE);
        return Resultado.criado(AtividadeResponse.from(atividadeRepository.save(atividade)));
    }

    @Transactional
    public Resultado<AtividadeResponse> atualizar(Long id, AtividadeRequest dados) {
        Atividade atividade = atividadeRepository.findById(id).orElse(null);
        if (atividade == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Atividade " + id + " não encontrada");
        }

        if (atividade.getProjeto().getStatus() != StatusProjeto.EM_ANDAMENTO) {
            return Resultado.erro(Resultado.CONFLITO, projetoFechado(atividade.getProjeto()));
        } else if (atividade.getStatus() == StatusAtividade.CONCLUIDA) {
            return Resultado.erro(Resultado.CONFLITO,
                    "Atividade concluída não pode ser editada. Altere o status antes de editá-la.");
        }

        String erroCampos = validarCampos(dados);
        if (erroCampos != null) {
            return Resultado.erro(Resultado.DADOS_INVALIDOS, erroCampos);
        }

        // Permite mover a atividade para outro projeto, desde que ele também esteja em andamento
        Projeto projeto = projetoService.buscarEntidade(dados.projetoId());
        if (projeto == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Projeto " + dados.projetoId() + " não encontrado");
        } else if (projeto.getStatus() != StatusProjeto.EM_ANDAMENTO) {
            return Resultado.erro(Resultado.CONFLITO, projetoFechado(projeto));
        }

        String erroDatas = validarDatas(dados, projeto);
        if (erroDatas != null) {
            return Resultado.erro(Resultado.CONFLITO, erroDatas);
        }

        Pessoa responsavel = null;
        if (dados.responsavelId() != null) {
            responsavel = pessoaService.buscarEntidade(dados.responsavelId());
            if (responsavel == null) {
                return Resultado.erro(Resultado.NAO_ENCONTRADO, "Pessoa " + dados.responsavelId() + " não encontrada");
            }
        }

        preencher(atividade, dados, projeto, responsavel);
        return Resultado.ok(AtividadeResponse.from(atividadeRepository.save(atividade)));
    }

    @Transactional
    public Resultado<AtividadeResponse> alterarStatus(Long id, StatusAtividade novoStatus) {
        if (novoStatus == null) {
            return Resultado.erro(Resultado.DADOS_INVALIDOS, "O status é obrigatório");
        }

        Atividade atividade = atividadeRepository.findById(id).orElse(null);
        if (atividade == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Atividade " + id + " não encontrada");
        } else if (atividade.getProjeto().getStatus() != StatusProjeto.EM_ANDAMENTO) {
            return Resultado.erro(Resultado.CONFLITO, projetoFechado(atividade.getProjeto()));
        } else {
            atividade.setStatus(novoStatus);
            return Resultado.ok(AtividadeResponse.from(atividadeRepository.save(atividade)));
        }
    }

    @Transactional
    public Resultado<Void> excluir(Long id) {
        Atividade atividade = atividadeRepository.findById(id).orElse(null);

        if (atividade == null) {
            return Resultado.erro(Resultado.NAO_ENCONTRADO, "Atividade " + id + " não encontrada");
        } else if (atividade.getProjeto().getStatus() == StatusProjeto.CONCLUIDO) {
            // Regra: atividades de projetos concluídos fazem parte do histórico
            return Resultado.erro(Resultado.CONFLITO, "Atividades de projetos concluídos não podem ser excluídas");
        } else if (atividade.getStatus() == StatusAtividade.CONCLUIDA) {
            // Regra: atividades concluídas fazem parte do histórico
            return Resultado.erro(Resultado.CONFLITO, "Atividades concluídas não podem ser excluídas");
        } else {
            atividadeRepository.delete(atividade);
            return Resultado.semConteudo();
        }
    }

    // Regra: não deve ser possível cadastrar informações essenciais em branco. Retorna null se estiver tudo certo.
    private String validarCampos(AtividadeRequest dados) {
        if (dados.nome() == null || dados.nome().isBlank()) {
            return "O nome da atividade é obrigatório";
        } else if (dados.nome().length() > 100) {
            return "O nome deve ter no máximo 100 caracteres";
        } else if (dados.descricao() != null && dados.descricao().length() > 500) {
            return "A descrição deve ter no máximo 500 caracteres";
        } else if (dados.dataInicio() == null) {
            return "A data de início é obrigatória";
        } else if (dados.dataFim() == null) {
            return "A data de término (prazo) é obrigatória";
        } else if (dados.projetoId() == null) {
            return "A atividade deve estar vinculada a um projeto (projetoId)";
        } else {
            return null;
        }
    }

    // Regra: as datas da atividade precisam ser coerentes entre si e estar dentro do período do projeto
    private String validarDatas(AtividadeRequest dados, Projeto projeto) {
        if (dados.dataFim().isBefore(dados.dataInicio())) {
            return "A data de término não pode ser anterior à data de início";
        } else if (dados.dataInicio().isBefore(projeto.getDataInicio())) {
            return "A atividade não pode começar antes do início do projeto (" + projeto.getDataInicio() + ")";
        } else if (projeto.getDataFim() != null && dados.dataFim().isAfter(projeto.getDataFim())) {
            return "A atividade não pode terminar depois do fim do projeto (" + projeto.getDataFim() + ")";
        } else {
            return null;
        }
    }

    private String projetoFechado(Projeto projeto) {
        return "O projeto '" + projeto.getNome() + "' está " + projeto.getStatus()
                + " e suas atividades não podem ser alteradas";
    }

    private void preencher(Atividade atividade, AtividadeRequest dados, Projeto projeto, Pessoa responsavel) {
        atividade.setNome(dados.nome().trim());
        atividade.setDescricao(dados.descricao());
        atividade.setDataInicio(dados.dataInicio());
        atividade.setDataFim(dados.dataFim());
        if (dados.prioridade() != null) {
            atividade.setPrioridade(dados.prioridade());
        } else {
            atividade.setPrioridade(Prioridade.MEDIA);
        }
        atividade.setProjeto(projeto);
        atividade.setResponsavel(responsavel);
    }
}
