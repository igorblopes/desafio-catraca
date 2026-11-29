# F02 — Gestão de eventos e vitrine · Contrato de avaliação

> Verifica criação, validação, publicação, edição, vitrine, página de gestão e isolamento entre organizadores. A redução de lotação **com ingressos reais** é avaliada no contrato de F03 (VAL-001); aqui ela é exercitada com fixture. Regras comuns: [README §4–§6](../README.md#4-regras-comuns-de-avaliação).

## 1–6. Identificação, versão, referências e escopo

| Campo | Valor |
|---|---|
| Feature / Wave | F02 / W2 |
| Versão do contrato | 0.2.0 ([CHG-002](../../changes/CHG-002-brief-reconciliation.md)) |
| PRD | [§15](../../PRD.md#15-f02--gestão-de-eventos-e-vitrine), [§25.2](../../PRD.md#252-f02), [§26.1](../../PRD.md#261-identidade--eventos-dep-001) |
| Spec | [spec.md](spec.md) |
| Escopo | AC-F02-001..016; XAC-F01-F02-001..003. Regras: R01–R05, R07, R13 |
| Fora | XAC-F02-F03-* (F03), XAC-F02-F04-001 (F04), XAC-F02-F05-001 (F05), XAC-F02-F06-* (F06), XAC-F02-F07-001 (F07) |

## 7–11. Pré-requisitos, ambiente, dados e preparação

| Item | Valor |
|---|---|
| Dependências integradas | FND, F01 `Concluída` |
| Ambiente | PROC-ENV, perfil padrão; sessões `orgA.jar`, `orgB.jar`, `part.jar`, `anon.jar` (PROC-SESSION) |
| Relógio | Datas relativas ao relógio do servidor; "futuro" = agora + 30 dias; "passado" = agora − 1 dia (ISO-8601 UTC) |
| Dados | Eventos criados pelo avaliador com nome `EVAL-F02-NNN-<item>`; fixtures de ocupação por [PROC-FIXTURE](../shared-test-procedures.md#5-proc-fixture--dados-por-sql-só-em-critérios-individuais) |
| Padrões dos itens | Campos não repetidos num item valem: Dependências = esta tabela; Pré-condições = PROC-ENV concluído e sessões abertas; Limpeza = nenhuma (evento novo por item; `down:clean` ao final); Veredito = _reservado ao avaliador_ |

## 12. Itens verificáveis

#### CT-F02-001 — Criação válida nasce rascunho
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F02-002 · **Regras:** R13 · **Momento:** W2
- **Dados:** `{"name":"EVAL-F02-001","startsAt":<futuro>,"venue":"Sala 1","capacity":5,"priceCents":10000}`.
- **Procedimento:** `call orgA.jar POST /api/organizer/events <dados>`; `select organizer_id, status from events where id=:id`.
- **Resultado esperado:** 201; `status="draft"`; `organizer_id` = id do Organizador A; campos ecoados iguais aos enviados.
- **Reprovação:** outro status; dono diferente.
- **Evidências:** resposta HTTP; saída SQL.

#### CT-F02-002 — Rejeição de dados inválidos
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F02-005, AC-F02-006 · **Regras:** R07 · **Momento:** W2
- **Dados:** variações do corpo válido: `capacity` = 0, −1, 2.5, `"5"`; `priceCents` = 0, −100, 10.5; `name` ausente; `venue` ausente; `startsAt` ausente ou `"amanhã"`.
- **Procedimento:** criar com cada variação; depois editar um evento válido (CT-F02-001) com `capacity` 0 e `priceCents` 0; contar eventos e reler o evento editado.
- **Resultado esperado:** 422 `invalid_request` em todas; nenhum evento novo; evento editado inalterado.
- **Reprovação:** qualquer 2xx; 500; alteração persistida.
- **Evidências:** tabela variação → status; contagens antes e depois.

#### CT-F02-003 — Data passada rejeitada na criação
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F02-003 · **Regras:** R01 · **Momento:** W2
- **Procedimento:** criar com `startsAt` = agora − 1 dia e = agora − 1 minuto.
- **Resultado esperado:** 422 nos dois; nada criado.
- **Evidências:** respostas; contagem.

#### CT-F02-004 — Data passada rejeitada na edição
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F02-004 · **Momento:** W2
- **Procedimento:** editar o evento de CT-F02-001 (rascunho) e um evento publicado com `startsAt` no passado; reler.
- **Resultado esperado:** 422 nos dois; `starts_at` inalterado.
- **Evidências:** respostas; SQL.

#### CT-F02-005 — Rascunho fora da vitrine e detalhe indisponível
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F02-001, AC-F02-016 · **Regras:** R02 (indício) · **Momento:** W2
- **Procedimento:** com o rascunho de CT-F02-001: `GET /api/public/events` (procurar o id); `GET /api/public/events/<id do rascunho>`; `GET /api/public/events/<uuid aleatório>`; `GET /api/public/events/abc`; E2E: abrir `/` como visitante.
- **Resultado esperado:** rascunho ausente da lista; os três detalhes → 404 `not_found`; página não mostra o rascunho.
- **Evidências:** respostas; screenshot.

#### CT-F02-006 — Publicação e visibilidade
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F02-007 · **Regras:** R02 (indício) · **Momento:** W2
- **Procedimento:** publicar o rascunho; `GET /api/public/events`; abrir `/` e `/events/<id>`; publicar de novo.
- **Resultado esperado:** 200 com `status="published"`; evento listado com `availableSeats=5`; segunda publicação 409 `invalid_transition`.
- **Evidências:** respostas; screenshot.

#### CT-F02-007 — Vitrine com evento esgotado (fixture)
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F02-008 · **Regras:** R07 · **Momento:** W2
- **Dados:** evento publicado com lotação 2; 2 ingressos `pending`/`confirmed` por fixture; 1 `declined` por fixture.
- **Procedimento:** `GET /api/public/events`; abrir `/`.
- **Resultado esperado:** evento listado com `availableSeats=0`; card com o texto exato "Ingressos esgotados" (`data-testid="sold-out-badge"`).
- **Reprovação:** evento ausente; vagas ≠ 0; `declined` contado.
- **Evidências:** resposta; screenshot; SQL da fixture.

#### CT-F02-008 — Página de gestão com URL própria
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F02-009 · **Momento:** W2
- **Procedimento:** E2E com Organizador A: abrir em aba nova, digitando a URL, `/organizer/events/<id>`; recarregar a página.
- **Resultado esperado:** página do evento carrega direto pela URL, com nome e status (`data-testid="management-status"`); a **edição acontece na própria página** (sem navegar para outra URL) e a ação de publicar aparece conforme o status.
- **Evidências:** screenshots.

#### CT-F02-009 — Edição válida e preço vigente
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F02-010 · **Regras:** R13 · **Momento:** W2
- **Procedimento:** editar evento publicado: nome, local, data futura e `priceCents` 15000; reler; `GET /api/public/events/<id>`.
- **Resultado esperado:** 200; novos valores persistidos e visíveis na vitrine (`priceCents=15000`). O efeito sobre ingressos existentes é avaliado em CT-F03-014.
- **Evidências:** respostas.

#### CT-F02-010 — Alteração de lotação com ocupação (fixture)
- **Tipo:** funcional · **Obrigatório** · **Critérios:** AC-F02-011, AC-F02-012, XAC-FND-F02-001 · **Regras:** R07 · **Momento:** W2 (versão com ingressos reais: CT-F03-021)
- **Dados:** evento publicado com lotação 5; 3 ingressos ocupando vaga (2 `pending`, 1 `confirmed`) e 2 `declined` por fixture.
- **Procedimento:** editar `capacity` para 8; depois 3; depois 2; reler após cada passo.
- **Resultado esperado:** 8 → 200; 3 → 200; 2 → 409 `capacity_below_occupied` com lotação final 3.
- **Reprovação:** 2 aceito; 3 rejeitado; `declined` contado como ocupado.
- **Evidências:** respostas; SQL.

#### CT-F02-011 — Lista só os eventos do próprio organizador
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F02-013, XAC-F01-F02-001 · **Regras:** R13 · **Momento:** W2
- **Dados:** A e B com pelo menos 1 rascunho e 1 publicado cada (criados pelas contas reais da seed).
- **Procedimento:** `GET /api/organizer/events` com `orgA.jar` e `orgB.jar`; E2E: lista em `/organizer/events` de cada um.
- **Resultado esperado:** cada um vê só os seus (todos os status); nenhum id do outro.
- **Evidências:** respostas; screenshots.

#### CT-F02-012 — Organizador B não acessa a gestão de A
- **Tipo:** segurança · **Obrigatório** · **Critérios:** AC-F02-014, AC-F02-015, XAC-F01-F02-002 · **Regras:** R13 · **Momento:** W2
- **Procedimento:** com `orgB.jar` contra um evento publicado e um rascunho de A: `GET /api/organizer/events/<id>`, `PUT` (nome, preço, lotação), `POST .../publish`; E2E: B abre `/organizer/events/<id de A>`; reler o evento de A.
- **Resultado esperado:** 404 `not_found` em todas as chamadas; nenhum dado de A na resposta nem na página; evento de A inalterado (comparar linha antes e depois).
- **Reprovação:** qualquer 2xx; 403 com dados; alteração.
- **Evidências:** respostas; screenshot; SQL antes e depois.

#### CT-F02-013 — Visitante e participante fora da área do organizador
- **Tipo:** segurança · **Obrigatório** · **Critérios:** XAC-F01-F02-003 · **Regras:** R13 · **Momento:** W2
- **Procedimento:** com `anon.jar` e `part.jar`: `GET/POST /api/organizer/events`, `PUT` e `publish` num evento de A; E2E: abrir `/organizer/events` como visitante e como participante.
- **Resultado esperado:** visitante 401, participante 403 em todas as rotas; UI redireciona o visitante ao login e mostra acesso negado ao participante; nenhum efeito.
- **Evidências:** tabela de códigos; screenshots.

#### CT-F02-014 — Página de gestão extensível (Comp)
- **Tipo:** documental · **Comp** · **Critérios:** CAP-F02-005 (origem PRD §21; PRISK-07) · **Momento:** W2
- **Procedimento:** inspecionar `managementSections` e o teste TS-F02-007; confirmar que a página de gestão não importa módulos de `checkin`, `cancellation` ou `dashboard`.
- **Resultado esperado:** registro de seções presente e testado; nenhuma importação de features futuras.
- **Evidências:** trechos de código; relatório do teste.

## 13. Evidências obrigatórias

Respostas HTTP (status e corpo), SQL antes e depois nas operações de escrita, screenshots dos itens E2E, `reports/` dos gates, SQL exato das fixtures.

## 14. Mapeamento dos critérios individuais

| Critério | Regra | Item | Evidência | Momento |
|---|---|---|---|---|
| AC-F02-001 | R02 (indício) | CT-F02-005 | HTTP + E2E | W2 |
| AC-F02-002 | R13 | CT-F02-001 | HTTP + SQL | W2 |
| AC-F02-003 | R01 | CT-F02-003 | HTTP | W2 |
| AC-F02-004 | R01 | CT-F02-004 | HTTP + SQL | W2 |
| AC-F02-005 | R07 | CT-F02-002 | HTTP | W2 |
| AC-F02-006 | R01 | CT-F02-002 | HTTP | W2 |
| AC-F02-007 | R02 | CT-F02-006 | HTTP + E2E | W2 |
| AC-F02-008 | R07 | CT-F02-007 | HTTP + E2E | W2 |
| AC-F02-009 | — | CT-F02-008 | E2E | W2 |
| AC-F02-010 | R13 | CT-F02-009 | HTTP | W2 |
| AC-F02-011 | R07 | CT-F02-010 | HTTP + SQL | W2 |
| AC-F02-012 | R07 | CT-F02-010 | HTTP + SQL | W2 |
| AC-F02-013 | R13 | CT-F02-011 | HTTP + E2E | W2 |
| AC-F02-014 | R13 | CT-F02-012 | HTTP + E2E | W2 |
| AC-F02-015 | R13 | CT-F02-012 | HTTP + SQL | W2 |
| AC-F02-016 | R02 | CT-F02-005 | HTTP | W2 |

## 15. Mapeamento dos critérios cross-feature

| Critério | Features | Item | Momento |
|---|---|---|---|
| XAC-F01-F02-001 | F01, F02 | CT-F02-011 | W2 |
| XAC-F01-F02-002 | F01, F02 | CT-F02-012 | W2 |
| XAC-F01-F02-003 | F01, F02 | CT-F02-013 | W2 |

Critérios dependentes de features futuras: redução de lotação com compras reais (XAC-F02-F03-004, 007) → contrato F03, W3; esgotado com compras reais (XAC-F02-F03-003) → F03; bloqueio pós-cancelamento (XAC-F02-F06-001, 002) → F06, W5.

**Fundação (BRF-06):** XAC-FND-F02-001 → CT-F02-010 (W2).

## 16. Estratégia de avaliação

HTTP para regras e isolamento (todas as rotas, não uma amostra); E2E para vitrine, URL de gestão e redirecionamentos.

## 17–19. Veredito, impedimentos e aprovação

[README §4](../README.md#4-regras-comuns-de-avaliação). Aprovação: CT-F02-001..014 em PASS.

## 20–21. Relatório e reavaliação

[Template](../../templates/evaluation-report-template.md). Reavaliação: todos os itens obrigatórios.
