# FND — Fundação e harness · Contrato de avaliação

> Como um avaliador independente decide se a fundação está pronta para sustentar as features: esquema, primitivas de concorrência e de estado, fronteiras entre módulos e harness reproduzível. Regras comuns de veredito e protocolo do avaliador: [README §4–§6](../README.md#4-regras-comuns-de-avaliação).

## 1–5. Identificação e referências

| Campo | Valor |
|---|---|
| Feature / Wave | FND / W0 |
| Objetivo da avaliação | Comprovar CAP-FND-001..006 por comportamento observável e por inspeção quando a garantia é estrutural |
| Versão do contrato | 0.2.1 ([CHG-003](../../changes/CHG-003-fnd-contract-text.md)) |
| PRD | [§13.1](../../PRD.md#131-fnd--fundação-e-harness-entrega-transversal), [§27.1](../../PRD.md#271-fundação-w0), [§27.2](../../PRD.md#272-harness-engineering) |
| Spec | [spec.md](spec.md) |

## 6. Escopo

Entra: AC-FND-001..006; AC-ENG-001, 002, 003, 004, 005 (mecanismo), 008 (higiene na W0), 009. Fica para outros contratos: contas da seed e AC-ENG-006 (F01), AC-ENG-007 (F03), governança e homologação (HML).

## 7. Pré-requisitos

Commit candidato registrado em `project-state.json`; branch `feature/FND-foundation`; gates G1–G3 e G7 verdes na execução do implementador (o avaliador reexecuta).

## 8–9. Ambiente e configurações

Máquina Linux ou macOS com Docker, Git e Node.js LTS ([RST-05](../../PRD.md#11-restrições)). [PROC-ENV](../shared-test-procedures.md#2-proc-env--ambiente-de-avaliação). Perfil padrão. Comandos [PLANEJADO]: `npm run up`, `down`, `down:clean`, `gates`, `seed`, `db:sql`.

## 10. Dados de teste

Nenhum dado de produto. Fixtures SQL descritas em cada item (inserem `users` e `events` mínimos).

## 11. Preparação

1. Clone **novo** em diretório vazio (CT-FND-007 depende disso). 2. `cp .env.example .env`. 3. Seguir a ordem dos itens.

**Padrões dos itens:** campos não repetidos num item valem: Dependências = nenhuma feature; Pré-condições = PROC-ENV concluído; Dados = nenhum além do descrito; Limpeza = nenhuma (`down:clean` ao final); Veredito = _reservado ao avaliador_.

## 12. Itens verificáveis

#### CT-FND-001 — Esquema e restrições
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-FND-001 · **Regras:** R07, R12 (estruturais) · **Momento:** W0 · **Dependências:** —
- **Pré-condições:** ambiente no ar (PROC-ENV 1–3).
- **Dados:** 1 usuário organizador, 1 participante e 1 evento inseridos por SQL.
- **Procedimento:** 1. `npm run db:sql -- "\d tickets"` e `"\d events"`. 2. Tentar INSERT de ingresso com `status='approved'`. 3. Tentar dois ingressos com o mesmo `code`. 4. Tentar `channel='partner'` sem `partner_id`. 5. Tentar `checked_in=true` com `checked_in_at` nulo. 6. Tentar evento com `capacity=0` e com `price_cents=0`. 7. INSERT válido de ingresso `pending` com `buyer_email` nulo e canal `storefront`.
- **Resultado esperado:** as 5 tabelas existem; colunas `status`, `checked_in`, `checked_in_at`, `channel`, `price_cents`, `code`, `buyer_email` presentes; passos 2–6 falham com `23514` ou `23505`; passo 7 insere 1 linha.
- **Reprovação:** qualquer inserção inválida aceita; coluna ausente; status diferente dos 5 literais aceito.
- **Evidências:** saída dos comandos SQL com códigos de erro.
- **Limpeza:** `down:clean` ao final da avaliação.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-002 — Matriz de transições de ingresso
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-FND-002 · **Regras:** R10, R11 (estruturais) · **Momento:** W0
- **Pré-condições:** gates executáveis.
- **Dados:** os testes TS-FND-002 do repositório.
- **Procedimento:** 1. `npm run gates -- --only=G2,G3`. 2. Abrir o relatório JUnit e listar os casos da matriz. 3. Conferir que existem casos para as **20 células** (5 estados × aprovação, recusa, cancelamento do evento, check-in). 4. Conferir, por SQL, um caso de cada tipo: criar ingresso `cancelled` por fixture e chamar a aprovação pelo teste de integração (ou inspecionar o teste correspondente e seu resultado).
- **Resultado esperado:** as 4 transições permitidas e o check-in em `confirmed` afetam 1 linha; as demais 15 células afetam 0 linhas; check-in não altera `status`.
- **Reprovação:** célula ausente nos testes; célula proibida com 1 linha; check-in alterando `status`.
- **Evidências:** relatório JUnit; lista das 20 células com o nome do teste.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-003 — Lock do evento
- **Tipo:** concorrência · **Obrigatório** · **Critérios:** AC-FND-003 · **Regras:** R07 · **Momento:** W0
- **Procedimento:** 1. Rodar os testes TS-FND-003/004 (gate G3). 2. Prova direta: em dois `psql` (`docker compose -p $PROJECT exec db psql ...`), sessão 1 `BEGIN; SELECT * FROM events WHERE id=:e FOR UPDATE;`; sessão 2 executa o mesmo e deve ficar bloqueada; sessão 1 `COMMIT`; sessão 2 prossegue. 3. Inspecionar que o isolamento configurado é `READ COMMITTED` e que existe `lock_timeout` de 5 s (`SHOW` dentro de uma transação de teste ou configuração).
- **Resultado esperado:** TS-FND-003 (sem transação → exceção) e TS-FND-004 (serialização) verdes; prova direta reproduz o bloqueio; isolamento `READ COMMITTED`.
- **Reprovação:** lock obtido fora de transação; isolamento diferente.
- **Evidências:** relatório JUnit; transcrição das duas sessões com horário; trecho de configuração.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-004 — Contagem de ocupação
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-FND-004 · **Regras:** R07 · **Momento:** W0
- **Dados:** evento com 1 ingresso de cada status (fixture).
- **Procedimento:** rodar TS-FND-005; comparar com `select count(*) from tickets where event_id=:e and status in ('pending','confirmed')`.
- **Resultado esperado:** `OccupancyQuery` devolve 2, igual ao SQL.
- **Reprovação:** contagem incluir `declined`, `cancelled` ou `refunded`.
- **Evidências:** relatório JUnit; saída SQL.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-005 — Fronteiras entre módulos (ArchUnit)
- **Tipo:** documental + integração · **Obrigatório** · **Critérios:** AC-FND-005 · **Momento:** W0
- **Procedimento:** 1. `npm run gates -- --only=G2` no commit avaliado. 2. Num **worktree descartável**, adicionar uma classe em `tickets.web` que chama diretamente o SQL de escrita de `tickets` (fora de `TicketLifecycle`) e rodar G2. 3. Repetir com uma classe de `events.web` acessando `events.persistence`. 4. Descartar o worktree.
- **Resultado esperado:** passo 1 verde; passos 2 e 3 **falham** no G2 apontando a regra violada. Regras presentes: sem ciclos; acesso só por `api`; escrita de `tickets` só por `TicketLifecycle`; lock só por `EventLocks`; `web` sem `persistence`.
- **Reprovação:** regra ausente; violação não detectada.
- **Evidências:** saídas do G2 (verde e as duas falhas esperadas); diff das classes de prova.
- **Limpeza:** remover o worktree descartável.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-006 — Dinheiro e relógio
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-FND-006 · **Regras:** R12 (estrutural) · **Momento:** W0
- **Procedimento:** rodar TS-FND-007; buscar `double`/`float` em tipos de dinheiro (`grep -rn "double\|float" backend/src/main/java/**/shared`); conferir que `Clock` é injetado (nenhum `Instant.now()` sem `Clock` em código de domínio: `grep -rn "Instant.now()"`).
- **Resultado esperado:** 10000+10000+15000 = 35000 e formatação `R$ 350,00`; nenhum ponto flutuante para dinheiro; nenhum `Instant.now()` fora de `Clock`.
- **Evidências:** relatório JUnit; saída dos `grep`.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-007 — Subida por um comando a partir de clone limpo
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-ENG-001 · **Momento:** W0 (reexecutado na HML)
- **Pré-condições:** diretório recém-clonado; nenhum container do projeto.
- **Procedimento:** `npm run up`; medir duração; `curl -s $BASE/api/health`; `curl -s -o /dev/null -w "%{http_code}" $BASE/`.
- **Resultado esperado:** um único comando, código de saída 0; health `UP`; página inicial 200. Nenhum passo manual além de `cp .env.example .env` (permitido se documentado no README).
- **Reprovação:** exigir passo não documentado, ferramenta além de Docker/Git/Node, ou falhar.
- **Evidências:** saída completa do comando; respostas.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-008 — Encerramento por um comando
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-ENG-002 · **Momento:** W0 (reexecutado na HML)
- **Procedimento:** `npm run down`; `docker ps -a --filter label=com.docker.compose.project=$PROJECT`.
- **Resultado esperado:** nenhum container do projeto (volumes podem permanecer; `down:clean` remove também volumes).
- **Evidências:** saídas.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-009 — Gates unificados e relatórios
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-ENG-003, AC-ENG-004 · **Momento:** W0
- **Procedimento:** com o ambiente principal **no ar**, rodar `npm run gates`; listar `reports/`; conferir que o projeto dos gates é outro (`docker ps` durante a execução mostra `catraca-gates-*`) e não publica portas.
- **Resultado esperado:** G1–G7 executados por um comando, código 0; `reports/` com JUnit XML e resumo por gate; ambiente principal intacto; nenhum container `catraca-gates-*` ao final.
- **Reprovação:** gate ausente; gate que depende de passo manual; interferência com o ambiente principal.
- **Evidências:** saída do comando; árvore de `reports/`.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-010 — Mecanismo de seed idempotente
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-ENG-005 (mecanismo; dados em CT-F01-011) · **Momento:** W0
- **Procedimento:** contar linhas de todas as tabelas; `npm run seed`; contar de novo; `npm run seed`; contar de novo.
- **Resultado esperado:** as três contagens iguais; comando termina com 0.
- **Evidências:** três saídas de contagem.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-011 — Higiene: segredos e logs
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-ENG-008 (parte da W0) · **Momento:** W0 (repetido em cada wave pelo G7)
- **Procedimento:** 1. `git ls-files | grep -E "^\.env$"` deve ser vazio. 2. `.gitignore` contém `.env`. 3. Rodar o teste LOG-01 (G7). 4. Varredura simples por padrões de 16 dígitos e por `CATRACA_SEED_PARTNER_KEY` nos logs: `docker compose -p $PROJECT logs api | grep -E "[0-9]{16}"`.
- **Resultado esperado:** `.env` não versionado; G7 verde; nenhuma ocorrência.
- **Evidências:** saídas.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-012 — `AGENTS.md` e arquivo de estado
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-009; AC-ENG-020 (criação) · **Momento:** W0
- **Procedimento:** abrir `AGENTS.md` e `project-state.json`.
- **Resultado esperado:** `AGENTS.md` cobre, cada um com seção própria: fronteiras de módulo, contratos compartilhados e regra "só aditiva", protocolo do avaliador, imutabilidade dos relatórios, convenção de branches e worktrees, comandos de subir, derrubar e gates e o mapa dos artefatos (conteúdo mínimo do [brief](../../brief.md)); `CLAUDE.md` aponta para o `AGENTS.md`. `project-state.json` lista cada feature com status e caminho do relatório mais recente, com a FND em estado coerente (`node scripts/governance/validate-state.mjs` = 0).
- **Reprovação:** algum dos tópicos ausente.
- **Evidências:** cópia dos arquivos no commit avaliado.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-013 — Isolamento entre worktrees (Comp)
- **Tipo:** integração · **Comp** (prepara AC-ENG-017/018) · **Critérios:** — (origem ADR-012, PRD §24.1) · **Momento:** W0
- **Procedimento:** dois clones do mesmo commit em pastas diferentes; rodar `npm run gates` nos dois ao mesmo tempo.
- **Resultado esperado:** os dois terminam verdes; nomes de projeto distintos; nenhum conflito de porta, rede ou volume.
- **Evidências:** saídas com horários sobrepostos.
- **Veredito:** _reservado ao avaliador_

#### CT-FND-014 — Interfaces compartilhadas disponíveis
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-FND-001 (leitura de ingressos, CAP-FND-005); suporte a CAP-FND-002..004 · **Momento:** W0
- **Procedimento:** comparar as assinaturas em `events.api`, `tickets.api` e `identity.api` com a [spec §19](spec.md#19-interfaces-de-integração); rodar o teste de `TicketQueries` (busca por id, por código, por participante).
- **Resultado esperado:** todas as operações da spec presentes (nomes podem variar só se o handoff registrar o mapeamento); testes verdes.
- **Reprovação:** operação ausente ou com semântica diferente (ex.: `cancelAllForEvent` alterando `declined`).
- **Evidências:** lista das assinaturas; relatório JUnit.
- **Veredito:** _reservado ao avaliador_

## 13. Evidências obrigatórias

Por item, conforme acima, em `docs/features/FND-foundation/evaluations/evidence/EVAL-FND-NNN/`. Sempre: hash do commit, saída de `npm run gates`, `reports/`.

## 14. Mapeamento dos critérios

| Critério | Regra | Item | Evidência | Momento |
|---|---|---|---|---|
| AC-FND-001 | R07, R12 | CT-FND-001, CT-FND-014 | SQL + JUnit | W0 |
| AC-FND-002 | R10, R11 | CT-FND-002 | JUnit (20 células) | W0 |
| AC-FND-003 | R07 | CT-FND-003 | JUnit + sessões psql | W0 |
| AC-FND-004 | R07 | CT-FND-004 | JUnit + SQL | W0 |
| AC-FND-005 | — | CT-FND-005 | G2 verde + 2 falhas esperadas | W0 |
| AC-FND-006 | R12 | CT-FND-006 | JUnit + grep | W0 |
| AC-ENG-001 | — | CT-FND-007 (e CT-HML-013) | saída do `up` | W0, HML |
| AC-ENG-002 | — | CT-FND-008 (e CT-HML-013) | `docker ps` | W0, HML |
| AC-ENG-003, 004 | — | CT-FND-009 | `reports/` | W0 |
| AC-ENG-005 | — | CT-FND-010 (mecanismo), CT-F01-011 (dados) | contagens | W0, W1 |
| AC-ENG-008 | — | CT-FND-011 (e G7 em cada wave) | saídas | W0 |
| AC-ENG-009 | — | CT-FND-012 | arquivo | W0 |
| AC-ENG-020 | — | CT-FND-012 (criação), CT-HML-008 (coerência) | arquivo | W0, HML |

## 15. Critérios cross-feature

Não aplicável (nenhum XAC envolve a FND).

## 16. Estratégia de avaliação

Comportamento primeiro (SQL e prova de lock direta); inspeção de código só onde a garantia é estrutural (CT-FND-005, 006, 014). A prova negativa de ArchUnit é obrigatória: um gate verde sozinho não prova que as regras existem.

## 17–19. Veredito, impedimentos e aprovação

Regras do [README §4](../README.md#4-regras-comuns-de-avaliação). Se o ambiente não subir (CT-FND-007 FAIL), os itens que dependem dele ficam BLOCKED e a avaliação é REPROVADA. Aprovação: CT-FND-001..014 em PASS.

## 20. Modelo de relatório

[evaluation-report-template.md](../../templates/evaluation-report-template.md).

## 21. Reavaliação

Nova sessão, novo arquivo `EVAL-FND-<NNN+1>`, novo commit; todos os itens obrigatórios são reexecutados (a fundação afeta tudo).
