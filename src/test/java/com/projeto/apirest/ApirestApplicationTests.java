package com.projeto.apirest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApirestApplicationTests {

    @Autowired
    private MockMvc mvc;

    private LocalDate hoje = LocalDate.now();

    @Test
    void crudDeProjeto() throws Exception {
        long id = criarProjeto(hoje, hoje.plusDays(30));

        mvc.perform(get("/projetos/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));

        enviar(put("/projetos/" + id), projetoJson(hoje, hoje.plusDays(60)))
                .andExpect(status().isOk());

        mvc.perform(delete("/projetos/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/projetos/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void naoPermiteCamposEmBrancoNemDatasErradas() throws Exception {
        enviar(post("/projetos"), "{\"nome\": \" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(content().string("O nome é obrigatório"));

        enviar(post("/projetos"), projetoJson(hoje, hoje.minusDays(1)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void atividadePrecisaDeProjetoEDatasDentroDoProjeto() throws Exception {
        enviar(post("/atividades"), atividadeJson(null, hoje, hoje)).andExpect(status().isBadRequest());
        enviar(post("/atividades"), atividadeJson(99999L, hoje, hoje)).andExpect(status().isBadRequest());

        long projeto = criarProjeto(hoje, hoje.plusDays(10));
        enviar(post("/atividades"), atividadeJson(projeto, hoje.minusDays(1), hoje)).andExpect(status().isBadRequest());
        enviar(post("/atividades"), atividadeJson(projeto, hoje, hoje.plusDays(11))).andExpect(status().isBadRequest());
    }

    @Test
    void projetoSoConcluiSemAtividadesPendentes() throws Exception {
        long projeto = criarProjeto(hoje, hoje.plusDays(30));
        long atividade = criarAtividade(projeto, hoje, hoje.plusDays(5));

        mvc.perform(patch("/projetos/" + projeto + "/status?status=CONCLUIDO")).andExpect(status().isBadRequest());
        mvc.perform(patch("/atividades/" + atividade + "/status?status=CONCLUIDA")).andExpect(status().isOk());
        mvc.perform(patch("/projetos/" + projeto + "/status?status=CONCLUIDO")).andExpect(status().isOk());

        mvc.perform(patch("/projetos/" + projeto + "/status?status=CANCELADO")).andExpect(status().isBadRequest());
        mvc.perform(delete("/projetos/" + projeto)).andExpect(status().isBadRequest());
        enviar(post("/atividades"), atividadeJson(projeto, hoje, hoje)).andExpect(status().isBadRequest());
    }

    @Test
    void exclusaoRespeitaASituacao() throws Exception {
        long projeto = criarProjeto(hoje, hoje.plusDays(30));
        long pendente = criarAtividade(projeto, hoje, hoje.plusDays(5));
        long concluida = criarAtividade(projeto, hoje, hoje.plusDays(5));
        mvc.perform(patch("/atividades/" + concluida + "/status?status=CONCLUIDA"));

        mvc.perform(delete("/atividades/" + concluida)).andExpect(status().isBadRequest());
        mvc.perform(delete("/projetos/" + projeto)).andExpect(status().isBadRequest());

        mvc.perform(patch("/projetos/" + projeto + "/status?status=CANCELADO")).andExpect(status().isOk());
        mvc.perform(delete("/projetos/" + projeto)).andExpect(status().isNoContent());
        mvc.perform(get("/atividades/" + pendente)).andExpect(status().isNotFound());
    }

    @Test
    void listaAtividadesDoProjetoEPorStatus() throws Exception {
        long projeto = criarProjeto(hoje, hoje.plusDays(10));
        long outro = criarProjeto(hoje, hoje.plusDays(10));
        criarAtividade(projeto, hoje, hoje.plusDays(1));
        long concluida = criarAtividade(projeto, hoje, hoje.plusDays(1));
        criarAtividade(outro, hoje, hoje.plusDays(1));
        mvc.perform(patch("/atividades/" + concluida + "/status?status=CONCLUIDA"));

        mvc.perform(get("/projetos/" + projeto + "/atividades")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/atividades?status=CONCLUIDA")).andExpect(jsonPath("$[0].id").value(concluida));
        mvc.perform(get("/atividades?status=PENDENTE")).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void consultaDeAtividadesAtrasadas() throws Exception {
        long projeto = criarProjeto(hoje.minusDays(30), hoje.plusDays(30));
        long antiga = criarAtividade(projeto, hoje.minusDays(20), hoje.minusDays(10));
        long recente = criarAtividade(projeto, hoje.minusDays(20), hoje.minusDays(2));
        criarAtividade(projeto, hoje, hoje.plusDays(5));

        mvc.perform(get("/atividades/atrasadas"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(antiga))
                .andExpect(jsonPath("$[1].id").value(recente));
    }

    @Test
    void pessoaResponsavelPorProjetoEAtividade() throws Exception {
        long pessoa = idDe(enviar(post("/pessoas"), "{\"nome\": \"Ana\", \"email\": \"ana@empresa.com\"}")
                .andExpect(status().isCreated()));

        String projeto = "{\"nome\": \"App\", \"dataInicio\": \"" + hoje + "\", \"dataFim\": \"" + hoje.plusDays(10)
                + "\", \"responsavelId\": " + pessoa + "}";
        long projetoId = idDe(enviar(post("/projetos"), projeto)
                .andExpect(jsonPath("$.responsavel.nome").value("Ana")));

        String atividade = "{\"nome\": \"Tela\", \"dataInicio\": \"" + hoje + "\", \"dataFim\": \"" + hoje
                + "\", \"projetoId\": " + projetoId + ", \"responsavelId\": " + pessoa + "}";
        enviar(post("/atividades"), atividade).andExpect(status().isCreated());

        mvc.perform(get("/pessoas/" + pessoa + "/projetos")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/pessoas/" + pessoa + "/atividades")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(delete("/pessoas/" + pessoa)).andExpect(status().isBadRequest());
    }

    @Test
    void swaggerEstaDisponivel() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/projetos']").exists())
                .andExpect(jsonPath("$.paths['/atividades/atrasadas']").exists());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    private ResultActions enviar(MockHttpServletRequestBuilder requisicao, String json) throws Exception {
        return mvc.perform(requisicao.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long criarProjeto(LocalDate inicio, LocalDate fim) throws Exception {
        return idDe(enviar(post("/projetos"), projetoJson(inicio, fim)).andExpect(status().isCreated()));
    }

    private long criarAtividade(long projeto, LocalDate inicio, LocalDate fim) throws Exception {
        return idDe(enviar(post("/atividades"), atividadeJson(projeto, inicio, fim))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE")));
    }

    private long idDe(ResultActions resposta) throws Exception {
        String json = resposta.andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private String projetoJson(LocalDate inicio, LocalDate fim) {
        return "{\"nome\": \"Projeto\", \"dataInicio\": \"" + inicio + "\", \"dataFim\": \"" + fim
                + "\", \"prioridade\": \"ALTA\"}";
    }

    private String atividadeJson(Long projeto, LocalDate inicio, LocalDate fim) {
        return "{\"nome\": \"Atividade\", \"dataInicio\": \"" + inicio + "\", \"dataFim\": \"" + fim
                + "\", \"projetoId\": " + projeto + "}";
    }
}
