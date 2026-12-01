# REMEDIATION-001 — Tratamento das não conformidades da AUDIT-001 (Passo 20.2)

> Registro do **responsável pelo tratamento** das não conformidades. Não é auditoria nem avaliação independente, e **não aprova** as próprias correções: a verificação é da nova auditoria (`audit-002`) e da revisão documental DOC-REVIEW-002, em contexto independente. Não declara o produto homologado. Nenhum relatório, evidência ou commit anterior foi alterado.

**Resultado: CORREÇÕES PARCIAIS.** As correções documentais e de estado ao alcance desta etapa foram feitas (NC-A02 obrigatória, NC-A03, NC-A06 e as complementares NC-02 a NC-06 e NC-08 da DOC-REVIEW-001). A não conformidade que reprova a auditoria, **NC-A01 (paralelismo da W4), não é corrigível retroativamente** e depende de decisão do mantenedor por CHG (§5). NC-A04, NC-A05, NC-A07, NC-A08 e NC-A09 ficam registradas com encaminhamento (§4).

## 1. Baseline (5.1)

| Campo | Valor |
|---|---|
| Relatório de origem | [AUDIT-001](audit-001.md) e [HO-AUDIT-001](HO-AUDIT-001-handoff.md); também [DOC-REVIEW-001](../validation/documentation-review-001.md) (NC-01 obrigatória, NC-02..08 complementares) |
| SHA auditado | `5d74a4753ed6514d8d4c5272e594edae3c6de02e` (merge do PR #35) |
| SHA atual da `main` no início | `7bd9caf39932982dac0ddda691aab09bd8278ec3` (merge do PR #36: só adiciona `docs/audit/**`; `git diff --stat 5d74a47 7bd9caf -- . ':!docs/audit'` vazio) |
| Branch de correção | `docs/audit-001-remediation`, a partir de `7bd9caf` |
| Data | 2026-11-30 (UTC) |
| Ferramenta / modelo | Claude Code, sessão na nuvem (thread de projeto do claude.ai) / `claude-opus-5-5` |
| Papel | responsável pelo tratamento das NCs; não implementou features, não avaliou, não auditou |
| NCs atribuídas | NC-A01..A09 (AUDIT-001); NC-01..08 (DOC-REVIEW-001; NC-01 = NC-A02) |
| Dependências | decisão do mantenedor sobre NC-A01 (CHG); push/PR pelo mantenedor (esta sessão não tem acesso de escrita ao GitHub) |
| Impedimentos | sem push da nuvem; API REST do GitHub bloqueada (CI lida pela página pública de Actions) |

## 2. Classificação (5.2)

| NC | Categoria | Requisito | Causa | Correção possível | Reavaliação |
|---|---|---|---|---|---|
| NC-A01 | Paralelismo não realizado | Brief, "Paralelismo e entrega" | a F05 só começou (`0f88384`, pai `452ce15`) depois da integração da F04 (`1149585`, 22:31Z de 29/11): execução sequencial da W4 | **não corrigível retroativamente**; só por decisão do mantenedor (CHG): nova wave paralela prospectiva real ou registro formal da não conformidade | EVAL-HML-002 (se houver nova wave) + audit-002 |
| NC-A02 = NC-01 | Lacuna de documentação (afirmação incorreta) | README correto | a reescrita do Passo 19 retirou a ressalva "F05 já atualizada com a `main`" e descreveu a base planejada como real | sim, documental | DOC-REVIEW-002 / audit-002 |
| NC-A03 | Project State inconsistente | estado bate com a realidade | o checkpoint IC-W4 não foi atualizado depois do EVAL-HML-001; `notes` escritas em passos anteriores nunca revisadas | sim (edição manual permitida de checkpoints e `notes`, guia do estado §6), sem marcar `PASSED` | `validate-state.mjs` + audit-002 |
| NC-A04 | Evidência insuficiente | evidência por item | `.gitignore` exclui `*.log`; relatórios citaram logs não versionados | **não** nos relatórios (imutáveis); só prospectiva | não (outras evidências cobrem os itens) |
| NC-A05 | Evidência insuficiente (independência) | contexto separado | ID de sessão do implementador não registrado em 5/8 handoffs | só prospectiva | não |
| NC-A06 = NC-06 | Artefato indisponível na `main` | complementar | F07 integrada pelo PR #31 (branch de avaliação), sem handoff de integração | sim (registro retroativo factual) | audit-002 |
| NC-A07 | Gates / governança | `main` verde e protegida | merges com CI vermelha; proteção não configurada (BLK-003) | CI: verificável; proteção: só o mantenedor | Passo 21 |
| NC-A08 | Lacuna de documentação | complementar | contratos nunca promovidos de "Rascunho 0.2.0"; CHG-008 proposto | decisão do mantenedor | não |
| NC-A09 | Artefato indisponível na `main` | complementar | HO-F01-001 / HO-F02-001 só em branches locais; pedido REQ-F03 renomeado em `f8990e3` | publicar os handoffs de bloqueio a partir das branches reais, ou registrar a ausência | não |
| NC-02 | Lacuna de documentação | pré-requisitos coerentes | README exigia Node ≥ 24; gates registrados rodaram com Node 22 | sim | DOC-REVIEW-002 |
| NC-03 | Referência quebrada | navegação | as-built §5.1 citava §13 (cancelamento) para o gateway (§12) | sim | DOC-REVIEW-002 |
| NC-04 | Lacuna de documentação | rótulo correto | "Alterações aprovadas" incluía CHG-008 proposto | sim | DOC-REVIEW-002 |
| NC-05 | Lacuna de documentação | AGENTS atual | instrução sobre `DenyAll*` já cumprida | sim | DOC-REVIEW-002 |
| NC-07 | Evidência insuficiente | complementar | verificações do Passo 19 com saída só em `artifacts/` (ignorado) | só registro (relatório do Passo 19 não é editado) | não |
| NC-08 | Lacuna de documentação | limitações conhecidas | macOS e WSL de usuário não validados e não citados no README §16 | sim | DOC-REVIEW-002 |
| H-P19-01 | Defeito do harness (texto) | complementar | lista `PLANNED` em `scripts/gates.sh` linha 135 não atualizada pelas features | **não alterado**: é código do harness, não documento; exige mudança pelo fluxo de correção com gates | — |

## 3. Correções realizadas (5.3, 5.9, 5.12)

| NC | Arquivo | Correção |
|---|---|---|
| NC-A02 / NC-01 | `README.md` §13 | o 1º parágrafo diz que as branches foram **planejadas** para partir de `a55a473`, que a F04 avançou até `b354484` e a F05 até `452ce15` (com a F04 já integrada) antes do primeiro commit, que a execução foi sequencial e que a ausência de conflito decorre disso; cita os comandos que comprovam |
| NC-A02 / NC-01 | `docs/architecture/as-built.md` §21 | "Baseline comum" → "Baseline planejada" + linha "Base real de cada branch"; "Ordem de integração" sem "fast-forward… sem conflito" como fato da wave; o parágrafo final cita a AUDIT-001 |
| NC-A03 | `project-state.json` | checkpoint `IC-W4`: `IN_PROGRESS` → **`FAILED`**, `commit` = `b00037f…` (commit avaliado no EVAL-HML-001), `evidence` com EVAL-HML-001, EVAL-F04-002, EVAL-F05-002, wave-04-evaluation-001, parallel-wave-04-integration e AUDIT-001, e uma nota. `notes` de FND, F01, F04 e F05 substituídas por texto atual (as antigas permanecem no histórico do Git). Nenhum status de feature, relatório, veredito ou impedimento alterado; BLK-006 e BLK-003 continuam `OPEN` |
| NC-A06 / NC-06 | `docs/features/F07-dashboard/handoff.md` (novo) | handoff de integração **retroativo**, declarado como tal, só com fatos do Git (`git ls-remote` dos PRs, `git diff --name-only cf98056 019a0a1`) e dos relatórios já commitados; nenhuma execução nova declarada |
| NC-06 | `README.md` §12; `as-built.md` §22 | explicação da integração da F07 pelo PR #31; a linha da F07 no mapa aponta para o handoff |
| NC-02 | `README.md` §2 | "Node.js LTS"; versões efetivamente usadas (22) e o `engines` `>=24` sem verificação por script |
| NC-03 | `as-built.md` §5.1 | §13 → §12 |
| NC-04 | `README.md` §12 | "Alterações aprovadas e propostas (CHG)", CHG-008 indicado como proposto |
| NC-05 | `AGENTS.md` §11.2 | a instrução sobre `DenyAll*`/`NoUsersYetConfiguration` marcada como histórica; §1 cita a AUDIT-001 |
| NC-08 | `README.md` §16 | parágrafo "Plataformas não validadas" (macOS real e WSL 2 de usuário), com link para `local-environment.md` §20 |
| coerência | `README.md` §16; `as-built.md` §23 | IC-W4 `FAILED`; paralelismo "reprovado na AUDIT-001, aguarda decisão" |

Não foram alterados: relatórios `EVAL-*`, `wave-04-evaluation-001`, XFV-001, consolidação do Passo 19, DOC-REVIEW-001, AUDIT-001 e todas as evidências; PRD, specs, planos e contratos; código e scripts.

## 4. NCs registradas sem correção nesta etapa

| NC | Situação | Encaminhamento |
|---|---|---|
| NC-A01 | **aberta** (BLK-006) | decisão do mantenedor (§5). A violação histórica da W4 permanece registrada em qualquer cenário |
| NC-A04 | aberta (histórica) | relatórios imutáveis não são editados. Regra prospectiva: novas avaliações versionam logs como `.txt` sanitizado em `evidence/` |
| NC-A05 | aberta (histórica) | regra prospectiva: handoffs de implementação registram o ID da sessão do implementador |
| NC-A07 | parcial | CI `ci` verde em `5d74a47` (execução #137, 8m38s), observado em https://github.com/igorblopes/desafio-catraca/actions?query=branch%3Amain; em `7bd9caf` (#140) em execução no momento deste registro. Proteção da `main` (BLK-003): ação do mantenedor em Settings → Rules |
| NC-A08 | aberta | decisão do mantenedor: aprovar ou rejeitar CHG-008 e decidir se os contratos 0.2.0 são promovidos; o rótulo "Rascunho 0.2.0" é fiel à versão dos documentos e não foi trocado sem essa decisão |
| NC-A09 | aberta | HO-F01-001 e HO-F02-001 existem só nas branches locais `docs/f01-eval-blocked` e `docs/f02-blocked` do mantenedor; publicá-los exige empurrar essas branches (ou um PR com os arquivos tal como estão nelas). Não foram recriados aqui. O renome de `REQ-F03` é histórico |
| NC-07 | registrada | as verificações do Passo 19 continuam sem evidência versionada; não reproduzidas aqui |
| H-P19-01 | registrada | correção de `scripts/gates.sh` pelo fluxo de correção do harness (com gates), fora desta etapa documental |

## 5. NC-A01: opções legítimas (decisão do mantenedor)

O que **não** se pode fazer: alterar datas, criar commits vazios ou artificiais, reescrever histórico, reabrir os PRs #18/#21, declarar a W4 paralela ou criar uma wave "retroativa". O brief exige que "pelo menos uma wave de duas ou mais features" seja implementada em paralelo, provada pela lista de commits dos PRs (primeiro commit de cada PR anterior ao último dos outros). As waves W0–W6 do PRD estão todas concluídas; só a W4 tinha duas features.

| Opção | O que envolve | Atende o critério? | Riscos |
|---|---|---|---|
| **A. Nova wave paralela prospectiva (CHG-009)** | O mantenedor aprova **antes de começar** um CHG que acrescenta ao PRD uma wave W7 com duas ou mais mudanças **reais e já registradas como pendentes**, de features diferentes, sem dependência entre si. Candidatas existentes no repositório: H-P19-01 (resumo do `gates.sh`, FND) e a divergência `GET /api/auth/me` → `unauthorized` × `unauthenticated` (HO-F01-001, F01), ou outra que o mantenedor considere necessária. Cada uma com spec/contrato atualizados pela gestão de alterações, branch e worktree próprias, trabalho **ao mesmo tempo** (sessões abertas em paralelo), commits reais ao longo do trabalho, avaliação independente própria e PR próprio; depois `check-parallelism.mjs`, EVAL-HML-002 e audit-002 | pode atender, se o auditor aceitar a W7 como wave de features do PRD; a W4 continua registrada como sequencial | trabalho pequeno pode parecer criado só para a prova: o CHG precisa justificar a necessidade de cada item; cada mudança de código exige gates e nova avaliação; tempo adicional |
| **B. Registrar formalmente a não conformidade (CHG-009)** | O mantenedor aceita entregar com o critério "Paralelismo e entrega" não atendido; o CHG registra a causa, a evidência e a decisão; BLK-006 fica como não conformidade aceita | **não** | a entrega fica incompleta nesse critério do brief; nenhuma mudança de código |
| C. Nova feature de produto em paralelo | acrescentar escopo novo (ex.: endurecimento de segurança, as-built §23) em duas features paralelas | pode atender | escopo fora do brief, risco de regressão perto da entrega; difícil justificar como necessário |

**Recomendação do responsável pelo tratamento:** opção **A**, restrita a mudanças já registradas como pendentes e justificadas no CHG, porque é o único caminho legítimo para que o critério possa ser comprovado com trabalho real; se o mantenedor não considerar essas mudanças necessárias, a opção **B** é a que preserva a integridade. A decisão é do mantenedor; nada foi iniciado.

## 6. Validação das correções (5.13)

Evidência: [remediation-001/evidence/01-checks.txt](remediation-001/evidence/01-checks.txt).

| NC | Correção | Evidência | Resultado local | Reavaliação necessária |
|---|---|---|---|---|
| NC-A02 | README §13, as-built §21 | `git log -1 --format=%P 0f88384` = `452ce15`; `git merge-base --is-ancestor 1149585 452ce15` = 0; `grep` mostra que "ambas a partir do mesmo commit" e "Baseline comum" não existem mais | coerente com o Git | DOC-REVIEW-002 / audit-002 |
| NC-A03 | estado | `validate-state.mjs --summary` = 0; `--final` falha por IC-W4 `FAILED`, HML `PLANNED`, BLK-003 e BLK-006 (coerente com a realidade) | consistente | audit-002 |
| NC-A06 | handoff F07 | `ls-remote` sem PR para `d5a9744`; `git diff --name-only cf98056 019a0a1` | fatos conferidos | audit-002 |
| NC-02..05, 08 | textos | conferência de links Markdown dos arquivos alterados | links resolvem | DOC-REVIEW-002 |
| imutabilidade | — | `check-report-immutability.mjs` | OK, 1.320 arquivos protegidos íntegros | — |

Esses resultados não constituem aprovação independente.

## 7. Quality gates (5.14)

| Campo | Valor |
|---|---|
| Comando oficial | `./scripts/gates.sh` (perfil full) |
| Execução nesta sessão | **NOT_RUN**. Só documentos e `project-state.json` mudaram; nenhum arquivo de código, teste, script ou Compose foi alterado (`git diff --stat 7bd9caf HEAD -- backend frontend scripts tests docker-compose*.yml package.json` vazio). O ambiente na nuvem exige adaptações extensas de proxy para os gates completos |
| Verificações executadas | `validate-state.mjs --summary` (0) e `check-report-immutability.mjs` (0), as mesmas que o GATE-15 usa |
| Execução oficial esperada | a CI `ci` do PR desta branch (job `quality gates (full)`), quando o mantenedor abrir o PR; o resultado deve ser registrado pela audit-002 |
| Limitação | sem resultado de gates full para o novo SHA até a CI rodar |

## 8. Versionamento (5.15)

Branch `docs/audit-001-remediation`, base `7bd9caf`. Commits, na ordem: `docs(readme)`, `docs(architecture)`, `docs(agents)`, `docs(F07)`, `chore(state)` e o commit deste registro (`docs(audit)`). O SHA candidato é o último commit da branch, informado no [handoff](HO-REMEDIATION-001-handoff.md) e na mensagem ao mantenedor (um arquivo não pode conter o hash do próprio commit). Sem push desta sessão: o mantenedor faz `git push -u origin docs/audit-001-remediation` e abre o PR.

## 9. Impacto

| Artefato | Alteração | Avaliação afetada | Próxima ação |
|---|---|---|---|
| `README.md` | §2, §12, §13, §16 | nenhuma avaliação de feature | DOC-REVIEW-002, audit-002 |
| `as-built.md` | §5.1, §21, §22, §23 | nenhuma | DOC-REVIEW-002 |
| `AGENTS.md` | §1, §11.2 | nenhuma | DOC-REVIEW-002 |
| `F07-dashboard/handoff.md` | novo | nenhuma (F07 continua com EVAL-F07-001) | audit-002 |
| `project-state.json` | IC-W4 `FAILED`; `notes` | IC-W4 (sem nova avaliação; só reflete EVAL-HML-001) | audit-002; EVAL-HML-002 se houver nova wave |
| contratos, PRD, specs | nenhuma | — | CHG-009 se o mantenedor escolher a opção A ou B |

## 10. Resultado

**CORREÇÕES PARCIAIS.** NC-A02 (obrigatória) e NC-A03, NC-A06, NC-02..06, NC-08 tratadas; NC-A01 aberta, dependente de decisão do mantenedor; demais registradas. A auditoria **não** está aprovada. O Passo 21 não deve começar enquanto NC-A01 não tiver tratamento formal (CHG) e a nova auditoria não for executada em contexto independente.

## 11. Adendo (2026-12-01): decisão sobre a NC-A01

Depois deste registro, o mantenedor escolheu primeiro a nova wave paralela (opção A), aprovou a proposta FND ∥ F01, que teve a aplicação suspensa porque a F01 depende da FND no PRD, e, depois de um levantamento sem trabalho real elegível em F04, F05 e F06, decidiu **registrar a não conformidade** (opção B). Todo o percurso está em [CHG-009](../changes/CHG-009-parallel-wave-w7.md) §6–§9. Resultado: NC-A01 **tratada formalmente, não corrigida**; o critério "Paralelismo e entrega" continua não atendido; BLK-006 continua `OPEN` e o IC-W4 continua `FAILED`. README, as-built, AGENTS e a `action` do BLK-006 foram alinhados a essa decisão. As seções anteriores deste registro não foram alteradas.
