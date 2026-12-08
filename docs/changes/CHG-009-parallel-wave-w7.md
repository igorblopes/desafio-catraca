# CHG-009 — Tratamento da NC-A01 (paralelismo da W4): registro formal da não conformidade

> **Supersedido pelo [CHG-012](CHG-012-parallel-wave-w7.md) (2026-12-08):** o mantenedor decidiu buscar o critério com uma nova wave paralela real (W7 = F04 ∥ F05). O registro abaixo é preservado sem alteração.

> **Status: DECIDIDA — NÃO CONFORMIDADE REGISTRADA E ACEITA PELO MANTENEDOR (§9).** Histórico deste registro, preservado abaixo: proposta de uma wave W7 FND ∥ F01 (§1–§5), aprovada pelo mantenedor (§6), aplicação suspensa por conflito com o grafo de dependências (§7), levantamento sem trabalho real elegível em F04/F05/F06 (§8) e decisão final (§9). Nenhuma mudança de PRD, spec, contrato ou código foi aplicada por este CHG; nenhum trabalho de wave foi iniciado.

## 1. Registro

| Campo | Valor |
|---|---|
| Data (UTC) / autor (papel) | 2026-12-01 · responsável pelo tratamento das NCs (Passo 20.2), sem aprovação registrada |
| Motivação | NC-A01 da [AUDIT-001](../audit/audit-001.md) / BLK-006: a W4 foi executada em sequência (a F05 começou sobre `452ce15`, já com a F04 integrada), então o critério do brief "Paralelismo e entrega" não está comprovado. O fato é histórico e **não** será alterado. O mantenedor decidiu buscar o critério **prospectivamente**, com uma nova wave de trabalho real, planejada antes de começar |
| Trabalho real escolhido | duas pendências **já registradas no repositório antes deste CHG**, de features diferentes e sem dependência entre si (§2) |
| Artefatos afetados e versões (na aplicação) | `docs/PRD.md` 0.x → próxima versão (§23 linha W7, §24.5, AC-ENG-017..019 com a W7 no escopo, histórico); `FND-foundation/spec.md`, `plan.md`, `contract.md` 0.2.0 → 0.3.0; `F01-identity/spec.md`, `plan.md`, `contract.md` 0.2.0 → 0.3.0; `HML-homologation/contract.md` 0.2.0 → 0.3.0 (checkpoint IC-W7); `project-state.json` (checkpoint `IC-W7`, `wave-7-start`); README §13 e as-built §21 depois da execução |
| Requisitos relacionados | brief "Entrega em waves, com uma em paralelo" e "Paralelismo e entrega"; AC-ENG-017, 018, 019; R13 não é afetada |
| Features afetadas | FND (harness) e F01 (identidade). Provides/Consumes: nenhuma interface muda; a resposta de `GET /api/auth/me` sem sessão muda só no corpo (`error`), mantendo 401 |
| Compatibilidade | aditiva para contratos (itens novos, nenhum retirado); comportamento: só o código de erro de uma rota sem sessão |
| Reavaliação necessária | FND e F01: **nova avaliação independente de todos os itens** dos contratos 0.3.0 (governança §16); IC-W7: novo relatório `EVAL-HML-NNN` com CT-HML-005..007 aplicados à W7; depois DOC-REVIEW-002 e audit-002 |
| Aprovação necessária | **mantenedor humano** (wave, PRD e contratos) |
| Aprovação registrada | — (pendente) |

## 2. Escopo da W7

| | W7-a — FND (harness) | W7-b — F01 (identidade) |
|---|---|---|
| Pendência de origem | H-P19-01 ([consolidação do Passo 19](../validation/documentation-consolidation.md); as-built §23; README §16): o resumo de `./scripts/gates.sh` lista como `PLANNED` (linha 135) suítes que já existem e rodam | divergência registrada no [HO-F01-001](../features/F01-identity/handoffs/HO-F01-001-implementation.md) e na [spec da F01](../features/F01-identity/spec.md) (B-F01-04 e §20): `GET /api/auth/me` sem sessão devolve 401 `{"error":"unauthorized"}`, mas a spec define 401 `unauthenticated` |
| Por que é necessário | o resumo dos gates é lido pelo avaliador no fluxo oficial (passo 17) e hoje afirma algo falso sobre a cobertura | a implementação não cumpre a própria spec; a divergência foi registrada "sem CHG" e continua aberta |
| Mudança | substituir a lista fixa `PLANNED` por um texto verdadeiro (remover itens já cobertos; manter só o que de fato não tem suíte automatizada, como o fluxo oficial do avaliador), sem mudar a lista de gates, os perfis nem os códigos de saída | só `GET /api/auth/me` sem sessão passa a responder 401 `{"error":"unauthenticated"}`. **Inalterado:** 401 `unauthorized` da API de parceiros (fixado pelo brief, passo 16), demais rotas privadas, 403 por papel. Exige tocar a `SecurityConfiguration` da FND **só nesse ponto**, autorizado por este CHG |
| Itens de contrato novos | `CT-FND-015`: o resumo (`summary.txt` e `summary.json`) não declara `PLANNED` nenhuma suíte que exista e rode no perfil full; verificação automatizada em `tests/` | `CT-F01-012`: `GET /api/auth/me` sem sessão → 401 com `"error":"unauthenticated"`; mesma chamada a `/api/partner/events` sem chave continua 401 `unauthorized`; teste de integração com o ID no nome |
| Arquivos previstos | `scripts/gates.sh`, um teste novo em `tests/governance/` ou `tests/infrastructure/` | `backend/.../identity/web/*` (ponto de entrada de autenticação), teste em `backend/src/test/...` |
| Conflito esperado entre as duas | nenhum arquivo em comum além de `project-state.json` (cada uma só na própria entrada) | idem |

Fora do escopo: qualquer outra mudança de produto, de contratos compartilhados ou do contrato da API de parceiros.

## 3. Regras de execução (como a simultaneidade é garantida sem artifício)

1. **Antes de começar**, num PR próprio e sequencial: aplicar este CHG (PRD, specs, planos, contratos 0.3.0, HML 0.3.0), registrar a aprovação, criar o checkpoint `IC-W7` (`PLANNED`) no estado e marcar o commit da `main` resultante com a tag anotada `wave-7-start`. Pré-requisito: o PR de `docs/audit-001-remediation` já mergeado.
2. As duas branches, `fix/FND-gates-summary` e `fix/F01-me-unauthenticated`, saem de `wave-7-start`, cada uma na própria worktree, com `CATRACA_ENV` e porta próprios.
3. Duas **sessões de implementação distintas abertas ao mesmo tempo** (duas threads), cada uma com o seu ID de sessão registrado no handoff (atende também a NC-A05).
4. O primeiro commit de cada branch é **trabalho real**: o teste de regressão do novo item, falhando, escrito primeiro (teste antes do código). Commits pequenos e frequentes durante o trabalho, empurrados à medida que são feitos.
5. **Nenhuma das duas faz o commit candidato final enquanto a outra não tiver empurrado o seu primeiro commit.** Esta é a única regra de sincronização; ela decorre do planejamento e não exige nenhum commit sem conteúdo.
6. Proibido: commit vazio, commit só para registrar data, alterar datas (`GIT_*_DATE`, `--date`, `--amend` de data), rebase de branch publicada, squash no merge.
7. Cada feature: gates full = 0 no candidato, handoff de implementação, pedido de avaliação, `state.mjs transition <F> … --reason "CHG-009"` (reabre `COMPLETED`).
8. Avaliação independente de **cada** feature em sessão nova, com o contrato 0.3.0 inteiro, gerando `EVAL-FND-002` e `EVAL-F01-002`. Item reprovado volta para correção e nova avaliação.
9. PRs próprios, com merge commit. Depois dos dois merges: gates full na `main`, `check-parallelism.mjs --github igorblopes/desafio-catraca --pr FND=<n> --pr F01=<n>` gravando a evidência em `docs/development/evidence/parallel-wave-07-prs.json`, e um avaliador independente do checkpoint IC-W7 (`EVAL-HML-NNN`, CT-HML-005..007 aplicados à W7).
10. README §13 e as-built §21 passam a listar a W7 com os PRs **e** mantêm o registro da W4 como executada em sequência.

## 4. Tratamento dos critérios AC-ENG-017..019 e do histórico da W4

- O texto e o rigor dos critérios **não mudam** (mesmas desigualdades; merge sem squash; PRs no README). Muda só o escopo: "W4 ou W7 (CHG-009)". O brief exige "pelo menos uma wave"; nenhuma exigência é reduzida.
- EVAL-HML-001 (IC-W4 REPROVADA) e o checkpoint `IC-W4` = `FAILED` **permanecem**. A W7 não apaga nem "corrige" a W4; o README e a auditoria devem continuar mostrando as duas.
- BLK-006 só pode ser resolvido pelo integrador depois de um relatório IC-W7 aprovado, com `--resolution` citando esse relatório; caso contrário continua aberto.

## 5. Riscos e limitações

| Risco | Tratamento |
|---|---|
| Auditor entender que duas correções pequenas não são "features implementadas em paralelo" | o CHG declara a origem de cada item antes deste registro; cada uma tem item de contrato novo, teste, avaliação e PR próprios; a decisão final é da audit-002, e o README não declara o critério atendido antes dela |
| Mudança de comportamento em `/api/auth/me` afetar o frontend | o cliente HTTP do frontend reage ao status 401, não ao campo `error`; o avaliador da F01 reexecuta as jornadas E2E de login/logout |
| Tocar a `SecurityConfiguration` | só a resposta de `/api/auth/me` sem sessão; CT-F01-006/007 e o 401 `unauthorized` da API de parceiros são reavaliados |
| Custo | duas avaliações completas (FND 15 itens, F01 12 itens), IC-W7, gates na `main` e nova auditoria |

## 6. Aprovação

| Quem | Quando (UTC) | Onde | Decisão |
|---|---|---|---|
| Igor (mantenedor) | 2026-12-01 09:42Z | cartão de decisão da thread do projeto ("Aprovar e aplicar") | aprovada como proposta; **aplicação suspensa** (§7) |

Depois da aprovação, a aplicação (§3, passo 1) é feita num commit `docs(changes): apply CHG-009 …` que muda o status para APROVADA/APLICADA e registra a aprovação nesta tabela.

## 7. Aplicação suspensa: conflito com o grafo de dependências (2026-12-01)

Ao aplicar o CHG (contratos 0.3.0 e reabertura das features no estado), o próprio harness recusou a combinação:

```
$ node scripts/governance/state.mjs transition F01 IN_PROGRESS --branch fix/F01-me-unauthenticated --reason "CHG-009 …"
[state] RECUSADO o estado resultante é inválido:
  - F01: status IN_PROGRESS exige a dependência FND integrada (está IN_PROGRESS)
  - F01: a wave W1 não pode começar com FND (W0) ainda em IN_PROGRESS
```

A causa é de especificação, não da ferramenta: no PRD (§22 e `dependsOn` do estado) a **F01 depende da FND**. Uma wave paralela com duas features ligadas por uma aresta do grafo não é compatível com o PRD, mesmo que as duas mudanças não compartilhem arquivos. Este CHG errou ao escolher o par; o erro é do autor da proposta.

Nada foi aplicado: PRD, specs, planos, contratos e estado continuam como em `docs/audit-001-remediation`. Pares sem aresta de implementação no grafo atual: F04, F05 e F06 entre si (o PRD já registra que a F06 poderia ser a terceira feature paralela da W4, OPEN-P-09). A continuação depende de nova decisão do mantenedor: revisar o escopo deste CHG para um desses pares, com trabalho real pendente de cada feature, ou desistir da wave e registrar a NC-A01 formalmente.

## 8. Levantamento de trabalho real em F04, F05 e F06 (2026-12-01)

Pedido pelo mantenedor depois da suspensão (§7). Fontes lidas: spec, plano, `handoff.md`, handoffs de implementação e de avaliação, relatórios EVAL mais recentes e anteriores de cada feature, XFV-001 §20 (O-1..O-3), as-built §23 e o brief.

| Feature | Ponto encontrado | Avaliação |
|---|---|---|
| F04 | `startsAt` sai em UTC (`Z`), não no fuso do organizador do exemplo do brief (EVAL-F04-001 §7) | **não é pendência**: o brief diz "Fuso horário: use o que preferir" (linha 187); o contrato e a spec usam `Z` |
| F04 | `npm run eval:concurrency --base <url>` marca banco e log como `NOT_RUN` (HO-F04-001; EVAL-F04-001 §7; EVAL-F06-001 C9) | limitação **documentada por desenho** do script de avaliação; sem `--base` o script passa. Mudança possível, mas não necessária ao produto nem a nenhum critério |
| F04, F05 | "evento cancelado só por fixture até a F06" (handoffs) | **resolvida**: a F06 existe e os XAC correspondentes passaram (EVAL-F06-001, XFV-001) |
| F05 | normalização do código no check-in (O-3 da XFV-001) | comportamento extra não contratual, sem ação |
| F06 | nenhuma pendência registrada; observações do EVAL-F06-001 §10 são conformidades | — |

**Conclusão do levantamento:** não há, em duas dessas features, trabalho pendente real e necessário ao projeto. Montar uma wave com as mudanças acima seria criar trabalho para produzir a prova de paralelismo, o que a regra do Passo 20.2 proíbe ("uma nova wave somente poderá ser utilizada se envolver trabalho efetivamente paralelo, necessário ao projeto e compatível com o PRD"). Recomendação: tratar a NC-A01 pela opção B (registro formal da não conformidade neste CHG), salvo se o mantenedor indicar trabalho real que não está registrado no repositório.

## 9. Decisão final: registro formal da não conformidade (2026-12-01)

| Campo | Valor |
|---|---|
| Decisão | **Opção B** da [REMEDIATION-001 §5](../audit/remediation-001.md#5-nc-a01-opções-legítimas-decisão-do-mantenedor): entregar com a NC-A01 registrada; nenhuma nova wave |
| Quem / quando / onde | Igor (mantenedor), 2026-12-01 09:47Z, cartão de decisão da thread do projeto ("Registrar a NC formalmente"), depois do levantamento da §8 |
| Critério afetado | brief, "Paralelismo e entrega", 1º item: primeiro commit de cada PR da wave anterior ao último dos outros. AC-ENG-017/018 (PRD), CT-HML-005/006 |
| Situação do critério | **NÃO ATENDIDO.** Este registro não o torna atendido, não reduz o critério e não altera PRD, contratos, relatórios ou datas |
| Fato histórico | a W4 foi planejada em paralelo (mesma base `wave-3-done`, branches, worktrees e PRs próprios), mas executada em sequência: a F05 começou (`0f88384`, pai `452ce15`) depois da integração da F04 (`1149585`). Evidências: EVAL-HML-001, `parallel-wave-04-prs.json`, AUDIT-001 §22 |
| Causa | a sessão da F05 só foi iniciada depois que a F04 já tinha sido concluída e integrada; não houve controle que impedisse a integração da F04 antes do primeiro commit da F05 |
| Por que não há nova wave | todas as waves do PRD estão concluídas; o par FND ∥ F01 é inválido no grafo (§7); F04, F05 e F06 não têm trabalho real pendente (§8). Uma wave agora seria trabalho criado só para a prova |
| Efeito no estado | BLK-006 continua `OPEN` (crítico) com esta decisão na `action`; checkpoint IC-W4 continua `FAILED`; `validate-state.mjs --final` continua falhando por isso, o que é coerente com a realidade |
| Efeito na documentação | README §1, §13 e §16, as-built §21 e §23 e AGENTS §1 e §18 citam este CHG e dizem que o critério **não** foi atendido |
| Lição registrada | numa wave paralela, nenhum PR da wave é integrado antes de todas as branches terem o primeiro commit publicado (regra a incluir na governança §11 em uma revisão futura) |
| Reavaliação | nenhuma avaliação de feature; a audit-002 verifica este registro e a coerência dos documentos |
