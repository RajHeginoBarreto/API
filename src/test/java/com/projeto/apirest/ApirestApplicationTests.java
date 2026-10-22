package com.projeto.apirest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

// Testes de ponta a ponta da API (usam H2 em memória, ver src/test/resources/application.properties)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApirestApplicationTests {

    @Autowired
    private MockMvc mvc;

    private final LocalDate hoje = LocalDate.now();

    @Test
    void naoPermiteCadastrarProjetoComCamposEmBranco() throws Exception {
        mvc.perform(post("/projetos").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\": \"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O nome do projeto é obrigatório"));
    }

    @Test
    void naoPermiteProjetoComDataFimAntesDoInicio() throws Exception {
        mvc.perform(post("/projetos").contentType(MediaType.APPLICATION_JSON)
                .content(projetoJson("Site", hoje, hoje.minusDays(1))))
                .andExpect(status().isConflict());
    }

    @Test
    void crudBasicoDeProjeto() throws Exception {
        long id = criarProjeto(hoje, hoje.plusDays(30));

        mvc.perform(get("/projetos/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));

        mvc.perform(put("/projetos/" + id).contentType(MediaType.APPLICATION_JSON)
                .content(projetoJson("Novo nome", hoje, hoje.plusDays(60))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Novo nome"));

        mvc.perform(delete("/projetos/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/projetos/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void atividadePrecisaDeProjetoExistente() throws Exception {
        mvc.perform(post("/atividades").contentType(MediaType.APPLICATION_JSON)
                .content(atividadeJson(null, hoje, hoje, "MEDIA")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("A atividade deve estar vinculada a um projeto (projetoId)"));

        mvc.perform(post("/atividades").contentType(MediaType.APPLICATION_JSON)
                .content(atividadeJson(99999L, hoje, hoje, "MEDIA")))
                .andExpect(status().isNotFound());
    }

    @Test
    void atividadeDeveFicarDentroDoPeriodoDoProjeto() throws Exception {
        long projeto = criarProjeto(hoje, hoje.plusDays(10));

        mvc.perform(post("/atividades").contentType(MediaType.APPLICATION_JSON)
                .content(atividadeJson(projeto, hoje.minusDays(1), hoje, "MEDIA")))
                .andExpect(status().isConflict());

        mvc.perform(post("/atividades").contentType(MediaType.APPLICATION_JSON)
                .content(atividadeJson(projeto, hoje, hoje.plusDays(11), "MEDIA")))
                .andExpect(status().isConflict());
    }

    @Test
    void projetoSoConcluiSemAtividadesPendentes() throws Exception {
        long projeto = criarProjeto(hoje, hoje.plusDays(30));
        long atividade = criarAtividade(projeto, hoje, hoje.plusDays(5), "ALTA");

        mvc.perform(patch("/projetos/" + projeto + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"CONCLUIDO\"}"))
                .andExpect(status().isConflict());

        mvc.perform(patch("/atividades/" + atividade + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"CONCLUIDA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));

        mvc.perform(patch("/projetos/" + projeto + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"CONCLUIDO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDO"));

        // Projeto concluído: não pode ser excluído nem receber novas atividades
        mvc.perform(delete("/projetos/" + projeto)).andExpect(status().isConflict());
        mvc.perform(post("/atividades").contentType(MediaType.APPLICATION_JSON)
                .content(atividadeJson(projeto, hoje, hoje, "MEDIA")))
                .andExpect(status().isConflict());
    }

    @Test
    void exclusaoRespeitaASituacao() throws Exception {
        long projeto = criarProjeto(hoje, hoje.plusDays(30));
        long pendente = criarAtividade(projeto, hoje, hoje.plusDays(5), "MEDIA");
        long concluida = criarAtividade(projeto, hoje, hoje.plusDays(5), "MEDIA");
        mvc.perform(patch("/atividades/" + concluida + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"CONCLUIDA\"}"));

        mvc.perform(delete("/atividades/" + concluida)).andExpect(status().isConflict());
        mvc.perform(delete("/projetos/" + projeto)).andExpect(status().isConflict());

        // Depois de cancelado, o projeto pode ser excluído junto com suas atividades
        mvc.perform(patch("/projetos/" + projeto + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"CANCELADO\"}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/projetos/" + projeto)).andExpect(status().isNoContent());
        mvc.perform(get("/atividades/" + pendente)).andExpect(status().isNotFound());
    }

    @Test
    void listaAtividadesDoProjetoPorStatus() throws Exception {
        long projeto = criarProjeto(hoje, null);
        long outroProjeto = criarProjeto(hoje, null);
        criarAtividade(projeto, hoje, hoje.plusDays(1), "MEDIA");
        long concluida = criarAtividade(projeto, hoje, hoje.plusDays(1), "MEDIA");
        criarAtividade(outroProjeto, hoje, hoje.plusDays(1), "MEDIA");
        mvc.perform(patch("/atividades/" + concluida + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"CONCLUIDA\"}"));

        mvc.perform(get("/projetos/" + projeto + "/atividades"))
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/projetos/" + projeto + "/atividades?status=PENDENTE"))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/projetos/" + projeto + "/atividades?status=CONCLUIDA"))
                .andExpect(jsonPath("$[0].id").value(concluida));
    }

    @Test
    void consultaDeAtividadesAtrasadasOrdenaPorPrioridade() throws Exception {
        long projeto = criarProjeto(hoje.minusDays(30), null);
        long baixa = criarAtividade(projeto, hoje.minusDays(20), hoje.minusDays(10), "BAIXA");
        long alta = criarAtividade(projeto, hoje.minusDays(20), hoje.minusDays(2), "ALTA");
        criarAtividade(projeto, hoje.minusDays(20), hoje.plusDays(5), "ALTA"); // ainda no prazo

        mvc.perform(get("/atividades/atrasadas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(alta))
                .andExpect(jsonPath("$[1].id").value(baixa))
                .andExpect(jsonPath("$[0].atrasada").value(true));

        mvc.perform(get("/projetos/" + projeto + "/resumo"))
                .andExpect(jsonPath("$.totalAtividades").value(3))
                .andExpect(jsonPath("$.pendentes").value(3))
                .andExpect(jsonPath("$.atrasadas").value(2))
                .andExpect(jsonPath("$.podeSerConcluido").value(false));
    }

    @Test
    void regrasDePessoa() throws Exception {
        String json = "{\"nome\": \"Ana\", \"email\": \"ana@empresa.com\"}";
        long pessoa = idDe(mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());

        mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict());

        long projeto = criarProjeto(hoje, null);
        String atividade = "{\"nome\": \"Tarefa\", \"dataInicio\": \"" + hoje + "\", \"dataFim\": \"" + hoje
                + "\", \"projetoId\": " + projeto + ", \"responsavelId\": " + pessoa + "}";
        mvc.perform(post("/atividades").contentType(MediaType.APPLICATION_JSON).content(atividade))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.responsavelNome").value("Ana"));

        mvc.perform(delete("/pessoas/" + pessoa)).andExpect(status().isConflict());
    }

    @Test
    void projetoPodeTerUmaPessoaResponsavel() throws Exception {
        long pessoa = idDe(mvc.perform(post("/pessoas").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\": \"Bruno\", \"email\": \"bruno@empresa.com\"}"))
                .andReturn().getResponse().getContentAsString());

        String projeto = "{\"nome\": \"App\", \"dataInicio\": \"" + hoje + "\", \"responsavelId\": " + pessoa + "}";
        long projetoId = idDe(mvc.perform(post("/projetos").contentType(MediaType.APPLICATION_JSON).content(projeto))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.responsavelId").value(pessoa))
                .andExpect(jsonPath("$.responsavelNome").value("Bruno"))
                .andReturn().getResponse().getContentAsString());

        mvc.perform(get("/pessoas/" + pessoa + "/projetos"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(projetoId));

        // Responsável inexistente e exclusão de pessoa que responde por um projeto
        mvc.perform(post("/projetos").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\": \"X\", \"dataInicio\": \"" + hoje + "\", \"responsavelId\": 99999}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/pessoas/" + pessoa)).andExpect(status().isConflict());
    }

    private long criarProjeto(LocalDate inicio, LocalDate fim) throws Exception {
        String corpo = mvc.perform(post("/projetos").contentType(MediaType.APPLICATION_JSON)
                .content(projetoJson("Projeto", inicio, fim)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return idDe(corpo);
    }

    private long criarAtividade(long projeto, LocalDate inicio, LocalDate fim, String prioridade) throws Exception {
        String corpo = mvc.perform(post("/atividades").contentType(MediaType.APPLICATION_JSON)
                .content(atividadeJson(projeto, inicio, fim, prioridade)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andReturn().getResponse().getContentAsString();
        return idDe(corpo);
    }

    private long idDe(String json) {
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private String projetoJson(String nome, LocalDate inicio, LocalDate fim) {
        return "{\"nome\": \"" + nome + "\", \"dataInicio\": \"" + inicio + "\", \"dataFim\": "
                + (fim == null ? "null" : "\"" + fim + "\"") + ", \"prioridade\": \"ALTA\"}";
    }

    private String atividadeJson(Long projeto, LocalDate inicio, LocalDate fim, String prioridade) {
        return "{\"nome\": \"Atividade\", \"dataInicio\": \"" + inicio + "\", \"dataFim\": \"" + fim
                + "\", \"prioridade\": \"" + prioridade + "\", \"projetoId\": " + projeto + "}";
    }
}
