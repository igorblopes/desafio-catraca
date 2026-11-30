# F01 — Identidade, autenticação e autorização · Spec

> F01 garante que cada requisição saiba **quem** é o ator e **o que** ele pode fazer: cadastro de participante, login e logout por sessão, papéis, contas da seed (Organizador A, Organizador B, Participante), chave de parceiro e os mecanismos de autorização que todas as outras features consomem. A **posse** de eventos e ingressos é verificada pelas features donas desses recursos.

> **Legenda de cores:** ⬜ Fundação · 🟩 Feature sequencial · 🟦 Feature paralela · 🟧 Checkpoint · 🟥 Risco

## 1. Identificação

| Campo | Valor |
|---|---|
| Feature / Wave | F01 / W1 |
| Versão / Status | 0.2.0 / Rascunho |
| Fontes | [PRD §14, §25.1](../../PRD.md#14-f01--identidade-autenticação-e-autorização); [security.md](../../architecture/security.md); ADR-008 (**Proposed**); [P04] 7.22 |
| Plano / Contrato | [plan.md](plan.md) / [contract.md](contract.md) |

## 2. Objetivo

Autenticar pessoas por sessão e parceiros por chave, expor o ator atual a todas as features e negar no backend tudo o que o papel não permite.

## 3. Contexto de negócio

R13 exige autorização no backend e isolamento entre donos. A falha anterior "funcionava isolado" porque proteção era feita escondendo botões; aqui a proteção é por rota (papel) e por consulta (dono).

## 4. Escopo

Cadastro de participante (nome, e-mail, senha); login; logout; `GET /api/auth/me`; implementação de `CurrentActor` e `PartnerAuthenticator`; contas da seed (2 organizadores, 1 participante) e 1 chave de parceiro; páginas `/login` e `/register`; redirecionamento ao login em 401.

## 5. Fora de escopo

Isolamento concreto de eventos (F02, F05, F06, F07) e de ingressos (F03); cadastro de organizadores (fora do MVP); gestão de parceiros; recuperação de senha.

## 6. Atores

Visitante (cadastra-se, faz login), Participante, Organizador (login), Parceiro (chave).

## 7. Requisitos associados

RF-001, RF-002; RNF-001, RNF-002, RNF-003; RE-011; AC-ENG-005 (dados), AC-ENG-006.

## 8. Regras de negócio

| Regra | Texto disponível | Aplicação em F01 |
|---|---|---|
| R13 | [P02]: autorização no backend e isolamento | Papel por prefixo de rota; ator sempre da sessão; mecanismos reutilizados pelas features |

## 9. Invariantes

Ator nunca vem do corpo da requisição. Sustenta INV-011 e INV-014 (aplicados por F02 e F03).

## 10. Referências arquiteturais

ADR-008 (sessão + CSRF, API Key, 404 para alheio) **Proposed**; C-01 `CurrentActor`, C-02 `PartnerAuthenticator`; [security.md §3, §4](../../architecture/security.md); `SecurityConfig` da FND.

## 11. Dependências

FND (CAP-FND-001, CAP-FND-006). Nenhuma feature.

## 12. Provides

| Campo | CAP-F01-001 Identidade | CAP-F01-002 Perfil | CAP-F01-003 Parceiro | CAP-F01-004 Cadastro e sessão | CAP-F01-005 Seed |
|---|---|---|---|---|---|
| Responsabilidade | Ator atual da sessão | Negar papel errado por prefixo | Validar `X-Api-Key` | Criar participante, abrir e fechar sessão | Contas e chave de desenvolvimento |
| Consumidores | F02, F03, F05, F06, F07 | F02, F03, F05, F06, F07 | F04 | F03 | F02–F07 (testes), avaliador |
| Interface | `CurrentActor.current()/require(role)` | Regras de `SecurityConfig` (FND) com `ROLE_*` da sessão | `PartnerAuthenticator.authenticate(rawKey)` e filtro de `/api/partner/**` | `/api/auth/register`, `/login`, `/logout`, `/me` | `SeedContributor` de `identity` |
| Entrada | sessão | rota + sessão | cabeçalho `X-Api-Key` | JSON | variáveis `CATRACA_SEED_*` |
| Saída | `Actor{id, role}` | 401 / 403 / segue | `Partner{id}` ou 401 `{"error":"unauthorized"}` | ver §20 | linhas em `users` e `partner_credentials` |
| Pré-condições | — | — | antes de qualquer validação da rota | — | — |
| Pós-condições | — | nenhum efeito quando negado | `partnerId` no contexto da requisição | sessão nova no login (ID trocado) | idempotente |
| Erros | sem sessão → 401 | 401 sem sessão; 403 papel errado | ausente, inválida ou inativa → 401 | 422, 409 (e-mail duplicado), 401 (login) | — |
| Invariantes | ator nunca do corpo | — | 401 precede tudo | senha só como hash | — |
| Transação | — | — | leitura | T-15 | uma por contribuição |
| Aceite | AC-F01-002, 009 | AC-F01-006 | AC-F01-007 | AC-F01-001..004 | AC-F01-005, AC-ENG-005, 006 |

## 13. Consumes

| Capacidade | Provedor | Finalidade | Interface | Indisponibilidade | XAC |
|---|---|---|---|---|---|
| CAP-FND-001 | FND | Tabelas `users`, `partner_credentials` | esquema | F01 não começa | — |
| CAP-FND-006 | FND | `SecurityConfig`, seed, erro, harness | FND | F01 não começa | — |

## 14. Comportamentos esperados

| ID | Ator | Pré | Entrada e validações | Resultado / pós | Erros | Critérios |
|---|---|---|---|---|---|---|
| B-F01-01 Cadastro | Visitante | — | `name` (1–100), `email` (formato válido, normalizado em minúsculas), `password` (mínimo 8 caracteres, Sup) | 201; `users.role='participant'`; sessão aberta | 422 `invalid_request`; 409 `email_taken` | AC-F01-001, 005 |
| B-F01-02 Login | Qualquer pessoa | conta existe | `email`, `password` | 200 com `{id,name,email,role}`; ID de sessão trocado | 401 `invalid_credentials` com mensagem genérica | AC-F01-002, 003 |
| B-F01-03 Logout | Autenticado | sessão | — | 204; sessão invalidada; cookie removido | — | AC-F01-004 |
| B-F01-04 Ator atual | Qualquer | — | sessão | `me` devolve o ator da sessão, ignorando ids no corpo ou na query | 401 `unauthenticated` | AC-F01-002, 009 |
| B-F01-05 Papel por rota | Qualquer | — | rota | `/api/organizer/**` só ORGANIZER; `/api/me/**` só PARTICIPANT | 401 / 403 `forbidden` | AC-F01-006 |
| B-F01-06 Chave de parceiro | Parceiro | — | `X-Api-Key` | SHA-256 comparado com `key_hash` ativo | 401 `{"error":"unauthorized"}` | AC-F01-007 |

Campos do cadastro (brief): nome, e-mail e senha.

## 15. Fluxos principais

```mermaid
sequenceDiagram
    autonumber
    participant B as Navegador
    participant N as Nginx
    participant S as Spring Security
    participant I as identity
    participant DB as PostgreSQL
    B->>N: GET /api/auth/me
    N->>S: proxy
    S-->>B: 401 e cookie XSRF-TOKEN
    B->>S: POST /api/auth/login com X-XSRF-TOKEN
    S->>I: autenticar e-mail e senha
    I->>DB: SELECT users WHERE email
    I-->>S: Actor
    S-->>B: 200, nova sessão (cookie HttpOnly)
```

## 16. Fluxos alternativos

Visitante em página privada → 401 → SPA redireciona para `/login`. Participante na área de organizador → 403 → SPA mostra "Acesso negado".

## 17. Cenários de exceção

E-mail duplicado concorrente → `UNIQUE` → 409. Corpo com `role` → ignorado. Cookie CSRF ausente em POST → 403 (Spring).

## 18. Modelo de dados relevante

| Aspecto | Valor |
|---|---|
| Cria | `users` (participantes; seed: organizadores), `partner_credentials` (seed) |
| Consulta | `users`, `partner_credentials` |
| Proibido modificar | `events`, `tickets`, `payment_jobs` |
| Fonte de verdade | `users.role`; `partner_credentials.active` |
| Migrations | Nenhuma (tabelas na FND); faixa reservada `V1_1NN` |
| Integridade | `UNIQUE(email)`, `UNIQUE(key_hash)` |

## 19. Interfaces de integração

`identity.api.CurrentActor`, `identity.api.PartnerAuthenticator` (assinaturas na [FND spec §19](../FND-foundation/spec.md#19-interfaces-de-integração)).

## 20. Contratos HTTP

| Método e rota | Corpo | Sucesso | Erros |
|---|---|---|---|
| `POST /api/auth/register` | `{"name","email","password"}` | 201 `{"id","name","email","role":"participant"}` | 422 `invalid_request`, 409 `email_taken` |
| `POST /api/auth/login` | `{"email","password"}` | 200 `{"id","name","email","role"}` | 401 `invalid_credentials` |
| `POST /api/auth/logout` | — | 204 | — |
| `GET /api/auth/me` | — | 200 `{"id","name","email","role"}` | 401 `unauthenticated` |
| qualquer `/api/partner/**` | — | segue para F04 | 401 `{"error":"unauthorized"}` |

Formato de erro interno `{"error","message"}`. Rotas internas propostas neste passo ([README §3.4](../README.md#34-rotas)).

## 21. Fronteiras transacionais

T-15 (cadastro numa instrução). Login e chave: leitura.

## 22. Controle de concorrência

Só o cadastro concorrente com mesmo e-mail (resolvido pelo `UNIQUE`).

## 23. Segurança

| Tema | Regra |
|---|---|
| Autenticação | Sessão de servidor, cookie `HttpOnly`, `SameSite=Lax`, troca de ID no login; parceiro por `X-Api-Key` |
| Autorização | Papel por prefixo (FND); posse nas features donas |
| Acesso indevido | 401 sem sessão; 403 papel errado (proposta OPEN-P-03); 401 `unauthorized` para chave |
| Dados sensíveis | Senha BCrypt; chave SHA-256; nunca em log ou resposta |
| Logging | `authz.denied` com rota e `actorId`; nunca e-mail ou senha |

## 24. Observabilidade

`auth.login_succeeded`, `auth.login_failed` (sem o e-mail; com hash curto opcional), `authz.denied`.

## 25. Estratégia de testes

| ID | Objetivo | Critério | Ação | Esperado | Tipo |
|---|---|---|---|---|---|
| TS-F01-001 | Cadastro e login | AC-F01-001, 002 | register → me | 201; `role=participant` | IT, E2E |
| TS-F01-002 | Login inválido | AC-F01-003 | senha errada; e-mail inexistente | 401 com a mesma mensagem | IT |
| TS-F01-003 | Logout | AC-F01-004 | logout → me | 401; UI vai ao login | IT, E2E |
| TS-F01-004 | Sem organizador por cadastro | AC-F01-005 | register com `"role":"organizer"` | `role=participant` | IT |
| TS-F01-005 | Matriz de prefixos | AC-F01-006 | 3 papéis × 2 prefixos | 401/403/passa | IT |
| TS-F01-006 | Chave | AC-F01-007 | válida, ausente, inválida, inativa | parceiro / 401 | IT |
| TS-F01-007 | Segredos | AC-F01-008 | inspecionar banco e logs | só hashes | IT, G7 |
| TS-F01-008 | Ator da sessão | AC-F01-009 | `me?userId=<outro>` e corpo com id | ator da sessão | IT |
| TS-F01-009 | Seed 2× | AC-ENG-005, 006 | seed duas vezes | contagens iguais; logins funcionam | IT |

## 26. Critérios de aceite individuais

AC-F01-001..009; AC-ENG-005 (dados), AC-ENG-006.

## 27. Critérios cross-feature

F01 é **provedora**; os XAC que a envolvem ficam nos contratos das consumidoras: XAC-F01-F02-001..003 (F02), XAC-F01-F03-001/002 (F03), XAC-F01-F04-001 e XAC-M-001 (F04), XAC-F01-F05-001 (F05), XAC-F01-F06-001 (F06), XAC-F01-F07-001 (F07).

## 28. Restrições de implementação

Não editar `SecurityConfig` além de registrar os provedores de autenticação (ponto previsto pela FND); não criar rota de organizador; senha mínima é Sup e pode mudar com o brief.

## 29. Riscos e decisões em aberto

RISK-006 (rota nova sem papel) mitigado pelo prefixo; OPEN-P-03 (403 para papel errado, 404 para alheio); OPEN-P-15 (campos do cadastro); contas da seed com e-mails propostos (Sup).

## 30. Entregáveis esperados

`identity` (implementações, controllers), páginas de login e cadastro, `SeedContributor` de contas e chave, README com credenciais de desenvolvimento, testes TS-F01-*, handoff.

---

## Notas de implementação (Passo 19, 2026-11-30)

> Seção **acrescentada** na consolidação documental. O texto acima é a especificação original e não foi alterado; esta seção registra o que foi efetivamente implementado, com base no handoff, no relatório e no código da `main` @ `9158041`. Ela não substitui o contrato nem a avaliação.

| Item | Valor |
|---|---|
| Situação | implementada, avaliada e integrada (`COMPLETED` no [project-state.json](../../../project-state.json)) |
| Commit candidato | `1863881` |
| Relatório mais recente | [EVAL-F01-001-20261129.md](evaluations/EVAL-F01-001-20261129.md) |
| Integração | PR [#7](https://github.com/igorblopes/desafio-catraca/pull/7), merge `d3fbdcf` |
| Handoff de implementação | [HO-F01-001-implementation.md](handoffs/HO-F01-001-implementation.md) |
| Arquitetura implementada | [as-built.md](../../architecture/as-built.md) |

Diferenças entre esta spec e a implementação (registradas no handoff; nenhuma reduz critério de aceite):

- `GET /api/auth/me` sem sessão responde 401 com `{"error":"unauthorized"}` (corpo da `SecurityConfiguration` da FND), não `unauthenticated` como na tabela de erros desta spec; o contrato só exige 401. Divergência registrada no handoff, sem CHG.
- Login e logout implementados em `AuthController` (não `formLogin`), porque a `SecurityConfiguration` é fechada na FND.
- O token CSRF não é trocado no login; sessões ficam em memória do `api`.
