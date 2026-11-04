# API de Gestão de Projetos e Atividades

API REST em Spring Boot para centralizar os projetos da empresa e as atividades de cada projeto,
substituindo planilhas e anotações.

**Tecnologias:** Java 17+, Spring Boot 4, Spring Data JPA, PostgreSQL.

## Como executar

1. Suba um PostgreSQL com um banco chamado `apirest`. Com Docker:
   ```bash
   docker compose up -d
   ```
   Sem Docker, crie o banco manualmente e ajuste usuário e senha em `src/main/resources/application.properties`.
2. Rode a aplicação:
   ```bash
   ./mvnw spring-boot:run
   ```
   A API sobe em `http://localhost:8080`. As tabelas são criadas automaticamente.
3. Para testar pelo navegador, abra o Swagger em `http://localhost:8080/swagger-ui.html`.
   Escolha um endpoint, clique em **Try it out**, preencha os dados e clique em **Execute**.
4. Testes automatizados (usam H2 em memória, não precisam do PostgreSQL):
   ```bash
   ./mvnw test
   ```

## Camadas

| Camada | Pacote | O que faz |
|---|---|---|
| Controller | `controller` | Recebe a requisição (GET, POST, PUT, PATCH, DELETE) e devolve a resposta. |
| Service | `service` | Regras de negócio. Os métodos `validar...` devolvem a mensagem de erro, ou `null` se estiver tudo certo. |
| Repository | `repository` | Acesso ao banco com Spring Data JPA. |
| Entities | `entities` | Tabelas do banco e enums. |
| DTO | `dto` | Dados que chegam no corpo da requisição (POST e PUT). |

Fluxo de um cadastro no controller:

```java
String erro = projetoService.validar(dto);
if (erro != null) {
    return ResponseEntity.status(400).body(erro);
}
return ResponseEntity.status(201).body(projetoService.criar(dto));
```

## Modelagem

```
Pessoa 1 ──── N Projeto 1 ──── N Atividade N ──── 1 Pessoa
```

Um projeto tem várias atividades. Uma pessoa pode ser responsável por vários projetos e várias atividades
(o responsável é opcional).

**Projeto**: `id`, `nome`*, `descricao`, `dataInicio`*, `dataFim`*, `status`, `prioridade`, `responsavel`
**Atividade**: `id`, `nome`*, `descricao`, `dataInicio`*, `dataFim`*, `status`, `prioridade`, `projeto`*, `responsavel`
**Pessoa**: `id`, `nome`*, `email`*

\* obrigatório. Datas no formato `yyyy-MM-dd`.

- `StatusProjeto`: `EM_ANDAMENTO`, `CONCLUIDO`, `CANCELADO`
- `StatusAtividade`: `PENDENTE`, `EM_ANDAMENTO`, `CONCLUIDA`
- `Prioridade`: `BAIXA`, `MEDIA`, `ALTA` (padrão `MEDIA`)

## Regras de negócio

1. Uma atividade não existe sem um projeto: `projetoId` é obrigatório e o projeto precisa existir.
2. Nome e datas não podem ficar em branco.
3. A data de término não pode ser antes da de início, e a atividade precisa estar dentro das datas do projeto.
4. O projeto só pode ser concluído quando todas as atividades estiverem concluídas.
5. Exclusão:
   - projeto concluído não pode ser excluído nem mudar de status;
   - projeto em andamento com atividades pendentes não pode ser excluído (cancele antes);
   - ao excluir um projeto, as atividades dele são excluídas junto;
   - atividade concluída não pode ser excluída nem alterada;
   - pessoa responsável por projetos ou atividades não pode ser excluída.
6. Só projetos em andamento podem ser alterados e receber atividades.
7. Projetos começam `EM_ANDAMENTO` e atividades começam `PENDENTE`.

## Endpoints

### Projetos
| Método | Rota | Descrição |
|---|---|---|
| GET | `/projetos` | Lista os projetos |
| GET | `/projetos/{id}` | Detalhes de um projeto |
| GET | `/projetos/{id}/atividades` | Atividades do projeto |
| POST | `/projetos` | Cadastra projeto |
| PUT | `/projetos/{id}` | Altera projeto |
| PATCH | `/projetos/{id}/status?status=CONCLUIDO` | Altera o status |
| DELETE | `/projetos/{id}` | Remove o projeto |

### Atividades
| Método | Rota | Descrição |
|---|---|---|
| GET | `/atividades` | Lista as atividades |
| GET | `/atividades?status=PENDENTE` | Atividades pendentes (ou `CONCLUIDA` para as concluídas) |
| GET | `/atividades/atrasadas` | **Consulta específica**: atividades atrasadas |
| GET | `/atividades/{id}` | Detalhes da atividade |
| POST | `/atividades` | Cadastra atividade |
| PUT | `/atividades/{id}` | Altera atividade |
| PATCH | `/atividades/{id}/status?status=CONCLUIDA` | Atualiza a situação |
| DELETE | `/atividades/{id}` | Remove a atividade |

### Pessoas
| Método | Rota | Descrição |
|---|---|---|
| GET | `/pessoas` | Lista as pessoas |
| GET | `/pessoas/{id}` | Detalhes da pessoa |
| GET | `/pessoas/{id}/projetos` | Projetos da pessoa |
| GET | `/pessoas/{id}/atividades` | Atividades da pessoa |
| POST | `/pessoas` | Cadastra pessoa |
| PUT | `/pessoas/{id}` | Altera pessoa |
| DELETE | `/pessoas/{id}` | Remove pessoa |

### Códigos de resposta
`200` OK · `201` criado · `204` excluído · `400` erro de validação ou regra · `404` não encontrado.
Nos erros, o corpo da resposta é a mensagem em texto.

## Consulta específica (justificativa)

**`GET /atividades/atrasadas`**: lista as atividades que ainda não foram concluídas e cujo prazo já passou, da mais
atrasada para a menos atrasada. Mostra para a equipe o que precisa de atenção primeiro.

## Exemplos de requisição

```http
POST /pessoas
{ "nome": "Ana", "email": "ana@empresa.com" }

POST /projetos
{ "nome": "Novo site", "descricao": "Site institucional", "dataInicio": "2026-11-01", "dataFim": "2026-12-20", "prioridade": "ALTA", "responsavelId": 1 }

POST /atividades
{ "nome": "Layout da home", "dataInicio": "2026-11-03", "dataFim": "2026-11-10", "prioridade": "ALTA", "projetoId": 1, "responsavelId": 1 }

PATCH /atividades/1/status?status=CONCLUIDA

PATCH /projetos/1/status?status=CONCLUIDO
```
