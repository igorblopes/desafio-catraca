# F01 — Identidade, autenticação e autorização · Plano

## 1–4. Identificação, objetivo, referências e wave

| Campo | Valor |
|---|---|
| Feature / Wave | F01 / W1 (sequencial) |
| Versão / Status | 0.1.0 / Rascunho |
| Objetivo | Entregar CAP-F01-001..005 com AC-F01-001..009, AC-ENG-005 (dados) e AC-ENG-006 aprovados |
| Spec / Contrato | [spec.md](spec.md) / [contract.md](contract.md) |
| Branch | `feature/F01-identity` |

## 5–7. Dependências, pré-requisitos e estado do repositório

| Item | Exigência |
|---|---|
| FND | `Concluída` (CAP-FND-001, 006 disponíveis; handoff da FND lido) |
| ADR-008 | Revisado ou assumido (decide 403 × 404) |
| Partida | `main` com a FND integrada e gates verdes |

## 8. Componentes afetados

`identity/{application,domain,persistence,web}`; `identity/seed/IdentitySeedContributor`; `frontend/src/features/auth/`; uma linha no agregador de rotas; README (seção de credenciais); `.env.example` (variáveis `CATRACA_SEED_*`).

## 9. Estratégia de implementação

Domínio e persistência de usuários → autenticação de sessão → `CurrentActor` → chave de parceiro → seed → telas. A matriz de prefixos é testada logo após a autenticação de sessão, antes das telas.

## 10. Sequência de tarefas

| ID | Nome | Dep. | Descrição | Componentes | Restrições | Resultado | Validação | Critérios |
|---|---|---|---|---|---|---|---|---|
| TASK-F01-001 | Validar dependências | — | Handoff da FND; interfaces `identity.api` presentes | — | — | Partida registrada | Inspeção | — |
| TASK-F01-002 | Persistência de usuários | 001 | Repositório de `users`; BCrypt | `identity.persistence` | Só `users` | CRUD mínimo | TS-F01-007 (parte) | AC-F01-008 |
| TASK-F01-003 | Cadastro | 002 | `POST /api/auth/register`; validação; papel fixo `participant` | `identity.web` | Ignorar `role` | 201 | TS-F01-001, 004 | AC-F01-001, 005 |
| TASK-F01-004 | Login, logout, `me` | 002 | Spring Security form JSON, sessão, CSRF, `CurrentActor` | `identity.application`, `web` | Sessão trocada no login | Sessão funcional | TS-F01-002, 003, 008 | AC-F01-002, 003, 004, 009 |
| TASK-F01-005 | Matriz de papéis | 004 | Conferir regras por prefixo com os 3 papéis | testes | Não editar `SecurityConfig` além do ponto previsto | Matriz verde | TS-F01-005 | AC-F01-006 |
| TASK-F01-006 | Autenticação de parceiro | 002 | `PartnerAuthenticator` (SHA-256, `active`); filtro devolvendo `{"error":"unauthorized"}` | `identity`, filtro | 401 antes de tudo | Filtro ativo | TS-F01-006 | AC-F01-007 |
| TASK-F01-007 | Seed de contas e chave | 004, 006 | Organizador A, Organizador B, Participante e "Parceiro Demo" (ativo); valores de `.env`; README | `identity.seed`, README | Só dados de desenvolvimento | Seed idempotente | TS-F01-009 | AC-ENG-005, 006, AC-F01-005 |
| TASK-F01-008 | Telas | 004 | `/login`, `/register`, logout no cabeçalho, redirecionamento em 401 | `frontend/src/features/auth` | Sem lógica de autorização só no cliente | E2E verde | TS-F01-001, 003 (E2E) | AC-F01-001, 004 |
| TASK-F01-009 | Gates, candidato, avaliação, PR, handoff | 001–008 | G1–G3, G5 (auth), G7; commit candidato; avaliação; correções; PR; gates na `main`; estado | — | — | F01 `Concluída` | EVAL-F01 | todos |

**Entradas por tarefa:** 001 handoff da FND; 002–006 [spec §12, §14, §20](spec.md) e [security.md §3](../../architecture/security.md); 007 spec §12 (CAP-F01-005) e `.env.example`; 008 [architecture.md §21](../../architecture.md#21-arquitetura-do-frontend); 009 [contract.md](contract.md).

## 11. Estratégia de testes

Implementador: TS-F01-001..009. Gates: G1–G3, G5 (E2E de auth), G7. Avaliador: CT-F01-001..011. Homologação: login das três contas e chave (CT-HML-011).

## 12. Checkpoints

| Checkpoint | Resultado | Validação |
|---|---|---|
| CP-F01-01 | Usuários persistidos com hash | TS-F01-007 |
| CP-F01-02 | Sessão funcional | TS-F01-001..003 |
| CP-F01-03 | Matriz de papéis | TS-F01-005 |
| CP-F01-04 | Parceiro autenticado | TS-F01-006 |
| CP-F01-05 | Seed e telas | TS-F01-009, E2E |
| CP-F01-06 | Candidato | Gates verdes |

## 13. Comandos de validação

[PLANEJADO]: `npm run gates`, `npm run seed`, `npm run up`. [EXISTENTE]: `curl`.

## 14. Restrições

[spec §28](spec.md#28-restrições-de-implementação).

## 15. Integração

Provides revisados contra spec §12; nenhum contrato compartilhado alterado; avaliação; PR; gates na `main`; estado; **não há XAC próprio**: as consumidoras validam.

## 16. Preparação para avaliação

README com e-mails da seed, variável da senha e da chave; nenhuma instrução fora do repositório.

## 17–18. Entregáveis e DoD

[spec §30](spec.md#30-entregáveis-esperados); DoD do [PRD §31](../../PRD.md#31-definition-of-done) + credenciais da seed documentadas.

## 19. Handoff

Destacar: como obter `CurrentActor`; códigos 401/403; nomes das variáveis da seed; formato do erro do filtro de parceiro.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a estratégia planejada original e não foi alterado; esta seção registra o que foi efetivamente executado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `1863881` |
| Relatório mais recente | [EVAL-F01-001-20261129.md](evaluations/EVAL-F01-001-20261129.md) |
| Integração | PR [#7](https://github.com/igorblopes/desafio-catraca/pull/7), merge `d3fbdcf` |
| Handoff de implementação | [HO-F01-001-implementation.md](handoffs/HO-F01-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Mudanças de estratégia em relação ao plano (fonte: handoff e commits do PR). As tarefas não foram marcadas uma a uma: a evidência de execução é o conjunto de commits do PR, o handoff e o relatório de avaliação.

- Testes da FND ajustados onde a F01 criou controladores (`SecurityPrefixIT`, `SeedCommandIT`), mantendo a intenção de cada caso (HO-F01-001 "Decisions").
