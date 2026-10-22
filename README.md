# API de Gestão de Projetos e Atividades

API REST em Spring Boot para centralizar os projetos da empresa e as atividades de cada projeto,
substituindo planilhas e anotações.

**Tecnologias:** Java 17+, Spring Boot 4, Spring Data JPA, PostgreSQL.

## Como executar

1. Suba um PostgreSQL com um banco chamado `apirest`. Com Docker:
   ```bash
   docker compose up -d
   ```
   Sem Docker, crie o banco manualmente e ajuste usuário/senha em
   `src/main/resources/application.properties` (ou use as variáveis `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
2. Rode a aplicação:
   ```bash
   ./mvnw spring-boot:run
   ```
   A API sobe em `http://localhost:8080`. As tabelas são criadas automaticamente (`ddl-auto=update`).
3. Testes automatizados (usam H2 em memória, não precisam do PostgreSQL):
   ```bash
   ./mvnw test
   ```

## Arquitetura em camadas

| Camada | Pacote | Responsabilidade |
|---|---|---|
| Controller | `controller` | Recebe as requisições HTTP e, com `if/else`, devolve os dados ou o erro com o status correto. Sem regra de negócio. |
| Service | `service` | Todas as regras de negócio (com `if/else`) e o controle de transações. |
| Repository | `repository` | Acesso ao banco com Spring Data JPA (consultas derivadas do nome do método). |
| Entities | `entities` | Mapeamento das tabelas (JPA) e enums de status/prioridade. |
| DTO | `dto` | Objetos de entrada e de saída da API (para não expor as entidades), o `ErroResponse` e o `Resultado`. |

### Como os erros são tratados

As regras não lançam exceções. Cada método do service devolve um `Resultado`, que traz **ou** os dados **ou**
a mensagem de erro com o status HTTP (`400`, `404` ou `409`). O controller confere com `if/else`:

```java
Resultado<ProjetoResponse> resultado = projetoService.criar(dados);
if (resultado.temErro()) {
    return ResponseEntity.status(resultado.getStatus())
            .body(new ErroResponse(resultado.getStatus(), resultado.getErro()));
} else {
    return ResponseEntity.created(...).body(resultado.getDados());
}
```

## Modelagem

```
Pessoa (responsável) 0..1 ──── N Projeto 1 ──── N Atividade N ──── 0..1 Pessoa (responsável)
```

Uma pessoa pode ser responsável por vários projetos e por várias atividades.

**Projeto**: `id`, `nome`*, `descricao`, `dataInicio`*, `dataFim` (prevista), `status`, `prioridade`, `responsavel` (FK)
**Atividade**: `id`, `nome`*, `descricao`, `dataInicio`*, `dataFim`* (prazo), `status`, `prioridade`, `projeto`* (FK), `responsavel` (FK)
**Pessoa**: `id`, `nome`*, `email`* (único)

\* obrigatório. Datas usam `LocalDate` (formato `yyyy-MM-dd`) e enums são gravados como texto.

- `StatusProjeto`: `EM_ANDAMENTO`, `CONCLUIDO`, `CANCELADO`
- `StatusAtividade`: `PENDENTE`, `EM_ANDAMENTO`, `CONCLUIDA`
- `Prioridade`: `BAIXA`, `MEDIA`, `ALTA` (padrão `MEDIA`)

## Regras de negócio

1. **Atividade sempre vinculada a um projeto**: `projetoId` é obrigatório, o projeto precisa existir e a coluna `projeto_id` é `NOT NULL`.
2. **Sem campos essenciais em branco**: nome e datas obrigatórios, conferidos com `if` no service; a resposta (`400`) diz qual campo está faltando.
3. **Datas coerentes**:
   - a data de término não pode ser anterior à de início (projeto e atividade);
   - a atividade precisa estar dentro do período do projeto;
   - ao alterar as datas de um projeto, nenhuma atividade pode ficar de fora.
4. **Projeto só é concluído sem atividades pendentes**: `CONCLUIDO` é recusado enquanto houver atividade `PENDENTE` ou `EM_ANDAMENTO`.
5. **Exclusão respeita a situação**:
   - projeto `CONCLUIDO` não pode ser excluído (histórico);
   - projeto `EM_ANDAMENTO` só pode ser excluído se não tiver atividades em aberto; projeto `CANCELADO` pode ser excluído;
   - ao excluir um projeto, as atividades dele são excluídas junto;
   - atividade `CONCLUIDA` ou de projeto concluído não pode ser excluída;
   - pessoa responsável por projetos ou atividades não pode ser excluída.
6. **Projeto fechado não muda**: projetos `CONCLUIDO` ou `CANCELADO` não podem ser editados nem receber ou alterar atividades (é preciso reabrir, voltando para `EM_ANDAMENTO`).
7. Novos projetos começam `EM_ANDAMENTO` e novas atividades começam `PENDENTE`; o status só muda pelo endpoint `PATCH .../status`.

## Endpoints

### Projetos
| Método | Rota | Descrição |
|---|---|---|
| GET | `/projetos?status=` | Lista projetos (filtro de status opcional) |
| GET | `/projetos/{id}` | Detalhes de um projeto |
| GET | `/projetos/{id}/atividades?status=` | Atividades do projeto (filtro opcional) |
| GET | `/projetos/{id}/resumo` | **Consulta específica**: andamento do projeto |
| POST | `/projetos` | Cadastra projeto |
| PUT | `/projetos/{id}` | Altera dados do projeto |
| PATCH | `/projetos/{id}/status` | Altera o status (concluir, cancelar, reabrir) |
| DELETE | `/projetos/{id}` | Remove o projeto (se permitido) |

### Atividades
| Método | Rota | Descrição |
|---|---|---|
| GET | `/atividades?status=` | Lista atividades; `?status=PENDENTE` ou `?status=CONCLUIDA` |
| GET | `/atividades/atrasadas` | **Consulta específica**: atividades atrasadas por prioridade |
| GET | `/atividades/{id}` | Detalhes da atividade |
| POST | `/atividades` | Cadastra atividade em um projeto |
| PUT | `/atividades/{id}` | Altera dados da atividade |
| PATCH | `/atividades/{id}/status` | Atualiza a situação da atividade |
| DELETE | `/atividades/{id}` | Remove a atividade (se permitido) |

### Pessoas
| Método | Rota | Descrição |
|---|---|---|
| GET | `/pessoas` / `/pessoas/{id}` | Lista / detalhes |
| GET | `/pessoas/{id}/projetos` | Projetos sob responsabilidade da pessoa |
| GET | `/pessoas/{id}/atividades` | Atividades sob responsabilidade da pessoa |
| POST / PUT / DELETE | `/pessoas`, `/pessoas/{id}` | Cadastro, alteração e remoção |

### Códigos de resposta
`200` OK · `201` criado · `204` excluído · `400` dados inválidos · `404` não encontrado · `409` regra de negócio violada.

## Consultas específicas (justificativa)

- **`GET /atividades/atrasadas`**: lista atividades não concluídas com o prazo vencido (ignorando projetos cancelados),
  da prioridade mais alta para a mais baixa e, na mesma prioridade, do prazo mais antigo para o mais recente.
  Mostra à equipe o que precisa de atenção primeiro, que era justamente o que a empresa não conseguia ver com as planilhas.
- **`GET /projetos/{id}/resumo`**: total de atividades por situação, quantidade atrasada, percentual concluído e se o
  projeto já pode ser concluído. Dá uma visão rápida do andamento de cada projeto.

## Exemplos de requisição

```http
POST /projetos
{ "nome": "Novo site", "descricao": "Site institucional", "dataInicio": "2026-11-01", "dataFim": "2026-12-20", "prioridade": "ALTA", "responsavelId": 1 }

POST /atividades
{ "nome": "Layout da home", "dataInicio": "2026-11-03", "dataFim": "2026-11-10", "prioridade": "ALTA", "projetoId": 1, "responsavelId": 1 }

PATCH /atividades/1/status
{ "status": "CONCLUIDA" }

PATCH /projetos/1/status
{ "status": "CONCLUIDO" }
```

Exemplo de erro (`409`):
```json
{
  "timestamp": "2026-11-05T10:00:00",
  "status": 409,
  "mensagem": "O projeto não pode ser concluído porque ainda possui atividades pendentes ou em andamento"
}
```
