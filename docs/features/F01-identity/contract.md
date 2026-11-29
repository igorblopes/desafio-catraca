# F01 — Identidade, autenticação e autorização · Contrato de avaliação

> Verifica cadastro, login, logout, papéis por rota, autenticação de parceiro e contas da seed. As verificações concretas de acesso a **eventos** e **ingressos** pertencem aos contratos das features que expõem esses recursos ([§15](#15-critérios-cross-feature)). Regras comuns: [README §4–§6](../README.md#4-regras-comuns-de-avaliação).

## 1–6. Identificação, objetivo, versão, referências e escopo

| Campo | Valor |
|---|---|
| Feature / Wave | F01 / W1 |
| Versão do contrato | 0.2.0 ([CHG-002](../../changes/CHG-002-brief-reconciliation.md)) |
| PRD | [§14](../../PRD.md#14-f01--identidade-autenticação-e-autorização), [§25.1](../../PRD.md#251-f01), [§27.2](../../PRD.md#272-harness-engineering) |
| Spec | [spec.md](spec.md) |
| Escopo | AC-F01-001..009; AC-ENG-005 (dados), AC-ENG-006. Regra principal R13 |

## 7–11. Pré-requisitos, ambiente, configurações, dados e preparação

| Item | Valor |
|---|---|
| Dependências | FND `Concluída` |
| Commit | candidato registrado no estado; branch `feature/F01-identity` |
| Ambiente | [PROC-ENV](../shared-test-procedures.md#2-proc-env--ambiente-de-avaliação), perfil padrão |
| Credenciais | Do README: `ORG_A_EMAIL`, `ORG_B_EMAIL`, `PART_EMAIL`, `SEED_PASSWORD`, `KEY` |
| Dados criados | participante `p2-<eval>@example.com` cadastrado no CT-F01-001 |
| Sessões | [PROC-SESSION](../shared-test-procedures.md#3-proc-session--sessão-http-de-pessoa-cookie--csrf) |
| Padrões dos itens | Campos não repetidos num item valem: Dependências = FND; Pré-condições = PROC-ENV concluído; Dados = seed + participante do CT-F01-001; Limpeza = nenhuma (`down:clean` ao final) |

## 12. Itens verificáveis

#### CT-F01-001 — Cadastro válido de participante
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F01-001 · **Regras:** R13 · **Momento:** W1
- **Procedimento:** 1. `call anon.jar POST /api/auth/register '{"name":"P2","email":"p2-<eval>@example.com","password":"<8+ caracteres>"}'`. 2. `call anon.jar GET /api/auth/me`. 3. Em outra sessão, `login part2.jar p2-<eval>@example.com <senha>`. 4. E2E: cadastrar pela página `/register`.
- **Resultado esperado:** 201 com `role="participant"`; `me` devolve o novo id; login 200; cadastro pela UI leva à área autenticada.
- **Reprovação:** papel diferente; cadastro sem sessão utilizável.
- **Evidências:** respostas HTTP; screenshot da UI após cadastro; linha de `users` (sem `password_hash`).
- **Veredito:** _reservado ao avaliador_

#### CT-F01-002 — Login válido e identidade
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F01-002 · **Regras:** R13 · **Momento:** W1
- **Procedimento:** login com as três contas da seed; `GET /api/auth/me` em cada sessão; conferir que o cookie de sessão mudou entre antes e depois do login.
- **Resultado esperado:** 200; `role` = `organizer`, `organizer`, `participant`; ID de sessão trocado.
- **Evidências:** respostas; cookie jars antes e depois (valores de sessão mascarados no relatório, só "diferente/igual").
- **Veredito:** _reservado ao avaliador_

#### CT-F01-003 — Rejeição de credenciais inválidas
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F01-003 · **Regras:** R13 · **Momento:** W1
- **Procedimento:** login com senha errada; login com e-mail inexistente; `me` depois de cada um.
- **Resultado esperado:** 401 `invalid_credentials` nos dois, com **a mesma** mensagem; `me` 401.
- **Reprovação:** mensagens diferentes que revelem qual campo errou; sessão criada.
- **Evidências:** respostas.
- **Veredito:** _reservado ao avaliador_

#### CT-F01-004 — Encerramento da sessão
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F01-004 · **Regras:** R13 · **Momento:** W1
- **Procedimento:** login do participante; `POST /api/auth/logout`; `GET /api/auth/me`; repetir a chamada a `me` com o cookie antigo copiado antes do logout; E2E: logout e acesso direto a uma página privada (ex.: `/me/tickets`, mesmo que ainda vazia).
- **Resultado esperado:** 204; 401 nas duas chamadas; UI leva a `/login`.
- **Evidências:** respostas; screenshot.
- **Veredito:** _reservado ao avaliador_

#### CT-F01-005 — Ausência de cadastro público de organizadores
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F01-005 · **Regras:** R13 · **Momento:** W1
- **Procedimento:** `register` com corpo contendo `"role":"organizer"`; `me`; procurar rota ou tela de cadastro de organizador (`grep -rni "organizer" frontend/src/features/auth`; `POST /api/auth/register/organizer` e `POST /api/organizer/register`).
- **Resultado esperado:** conta criada com `role="participant"`; nenhuma rota ou tela de cadastro de organizador (rotas → 404/401/403, nunca 2xx); `select count(*) from users where role='organizer'` = 2 (só a seed).
- **Evidências:** respostas; saída SQL; saída do `grep`.
- **Veredito:** _reservado ao avaliador_

#### CT-F01-006 — Proteção de funcionalidades privadas por papel
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F01-006, XAC-FND-F01-001 · **Regras:** R13 · **Momento:** W1 (rotas concretas reexecutadas nos XAC de F02–F07)
- **Dados:** rotas sonda `GET /api/organizer/events` e `GET /api/me/tickets` (podem ainda não ter controlador).
- **Procedimento:** chamar cada rota sonda com `anon.jar`, `part.jar` e `orgA.jar`.
- **Resultado esperado:**

| Rota | Visitante | Participante | Organizador |
|---|---|---|---|
| `/api/organizer/**` | 401 | 403 | passa (2xx ou 404 se sem controlador) |
| `/api/me/**` | 401 | passa | 403 |

- **Reprovação:** qualquer 2xx ou 404 onde se espera 401/403 (o papel tem de ser checado **antes** do roteamento).
- **Evidências:** tabela preenchida com os códigos observados.
- **Veredito:** _reservado ao avaliador_

#### CT-F01-007 — Autenticação de parceiro
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F01-007 · **Regras:** R13 · **Momento:** W1 (as 3 rotas reais em CT-F04-006)
- **Procedimento:** `GET /api/partner/events` (a rota pode ainda não existir) sem cabeçalho, com `X-Api-Key: invalida`, com a chave de um parceiro inativo (fixture: `UPDATE partner_credentials SET active=false` numa cópia inserida com hash conhecido) e com `$KEY`.
- **Resultado esperado:** sem, inválida e inativa → 401 com corpo exatamente `{"error":"unauthorized"}`; com `$KEY` → passa do filtro (2xx se F04 existir, senão 404 sem corpo `unauthorized`).
- **Evidências:** respostas com corpo.
- **Veredito:** _reservado ao avaliador_

#### CT-F01-008 — Proteção das credenciais
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F01-008 · **Momento:** W1
- **Procedimento:** `select email, password_hash from users`; `select key_hash from partner_credentials`; após CT-F01-002 e CT-F01-007, `docker compose -p $PROJECT logs api | grep -F "$SEED_PASSWORD"` e `grep -F "$KEY"`.
- **Resultado esperado:** `password_hash` com prefixo BCrypt (`{bcrypt}$2` ou `$2a$`/`$2b$`); `key_hash` hexadecimal de 64 caracteres diferente da chave; nenhuma ocorrência nos logs.
- **Evidências:** saída SQL (hashes truncados no relatório); saída do `grep`.
- **Veredito:** _reservado ao avaliador_

#### CT-F01-009 — Ator vem da sessão
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F01-009 · **Regras:** R13 · **Momento:** W1 (reforçado por XAC-F01-F03-002 em W3)
- **Procedimento:** com `part.jar`, `GET /api/auth/me?userId=<id do Organizador A>` e `GET /api/auth/me` com cabeçalho `X-User-Id: <id do Organizador A>`.
- **Resultado esperado:** as duas respostas devolvem o participante da sessão.
- **Evidências:** respostas.
- **Veredito:** _reservado ao avaliador_

#### CT-F01-010 — Contas da seed disponíveis
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-ENG-006 · **Momento:** W1 (e HML)
- **Procedimento:** conferir no README os e-mails e as variáveis; login das três contas (CT-F01-002); `select name, active from partner_credentials`.
- **Resultado esperado:** 2 organizadores (A e B), 1 participante, 1 parceiro ativo; credenciais documentadas no README; chave funciona (CT-F01-007).
- **Evidências:** trecho do README; saídas.
- **Veredito:** _reservado ao avaliador_

#### CT-F01-011 — Reexecução idempotente da seed
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-ENG-005 · **Momento:** W1 (e HML)
- **Procedimento:** contagens de `users` e `partner_credentials`; `npm run seed` duas vezes; contagens; `npm run down` e `npm run up` (volume preservado); contagens.
- **Resultado esperado:** contagens idênticas nas quatro leituras; logins continuam funcionando.
- **Evidências:** saídas.
- **Veredito:** _reservado ao avaliador_

## 13. Evidências obrigatórias

Respostas HTTP completas (status e corpo), saídas SQL, screenshots dos fluxos E2E, `reports/` dos gates. Nunca registrar senha ou chave em claro no relatório.

## 14. Mapeamento dos critérios individuais

| Critério | Regra | Item | Evidência | Momento |
|---|---|---|---|---|
| AC-F01-001 | R13 | CT-F01-001 | HTTP + E2E | W1 |
| AC-F01-002 | R13 | CT-F01-002 | HTTP | W1 |
| AC-F01-003 | R13 | CT-F01-003 | HTTP | W1 |
| AC-F01-004 | R13 | CT-F01-004 | HTTP + E2E | W1 |
| AC-F01-005 | R13 | CT-F01-005 | HTTP + SQL | W1 |
| AC-F01-006 | R13 | CT-F01-006 | tabela de códigos | W1 |
| AC-F01-007 | R13 | CT-F01-007 | HTTP | W1 |
| AC-F01-008 | — | CT-F01-008 | SQL + logs | W1 |
| AC-F01-009 | R13 | CT-F01-009 | HTTP | W1 |
| AC-ENG-006 | — | CT-F01-010 | README + SQL | W1, HML |
| AC-ENG-005 | — | CT-F01-011 | contagens | W1, HML |

## 15. Critérios cross-feature

Nenhum é responsabilidade deste contrato. Acesso concreto a eventos: XAC-F01-F02-001..003 ([F02](../F02-events/contract.md)); a ingressos: XAC-F01-F03-001/002 ([F03](../F03-purchases/contract.md)); API: XAC-F01-F04-001, XAC-M-001 ([F04](../F04-partner-api/contract.md)); check-in, cancelamento e painel: F05, F06, F07.

**Fundação (BRF-06):** XAC-FND-F01-001 → CT-F01-006 (W1).

## 16. Estratégia de avaliação

HTTP direto para regras de backend (a UI não é evidência de proteção); E2E só para cadastro, logout e redirecionamento.

## 17–19. Veredito, impedimentos e aprovação

[README §4](../README.md#4-regras-comuns-de-avaliação). Aprovação: CT-F01-001..011 em PASS. Itens de prefixo sem controlador **não** são BLOCKED: o filtro de papel é verificável sem controlador.

## 20–21. Relatório e reavaliação

[Template](../../templates/evaluation-report-template.md); reavaliação em nova sessão e novo arquivo, com todos os itens.
