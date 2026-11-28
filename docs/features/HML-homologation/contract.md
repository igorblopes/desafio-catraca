# HML — Homologação final e governança · Contrato de avaliação

> Contrato **transversal**: reúne as verificações que não pertencem a uma feature de produto — processo SDD, avaliação independente, imutabilidade dos relatórios, evidência de paralelismo, arquivo de estado, entrega pública e homologação final na `main`. Os itens de paralelismo são executados no checkpoint IC-W4; os demais, na homologação (HML), depois de W6. Regras comuns: [README §4–§6](../README.md#4-regras-comuns-de-avaliação).

> **Legenda de cores:** 🟧 Checkpoint e homologação · 🟦 Wave paralela · 🟥 Pendência

## 1–6. Identificação, versão, referências e escopo

| Campo | Valor |
|---|---|
| Escopo | AC-ENG-010..026; reexecução de AC-ENG-001, 002, 005, 007; reexecução de todos os XAC e do fluxo oficial na `main` |
| Versão do contrato | 0.1.0 |
| PRD | [§27](../../PRD.md#27-requisitos-transversais-de-engenharia), [§29](../../PRD.md#29-estratégia-de-avaliação-independente), [§31](../../PRD.md#31-definition-of-done) |
| Responsável pelo relatório | Avaliador independente de homologação; relatórios em `docs/features/HML-homologation/evaluations/EVAL-HML-NNN-*.md` |

## 7–11. Pré-requisitos, ambiente e dados

| Item | Valor |
|---|---|
| IC-W4 (CT-HML-005..007) | F04 e F05 com PRs integrados na `main` |
| HML (demais) | Todas as features com relatório mais recente sem FAIL e PRs integrados |
| Ambiente | Clone **novo** do repositório público, em máquina Linux ou macOS com Docker, Git e Node LTS; modo padrão |
| Ferramentas | `git`, `gh` ou navegador para os PRs (leitura pública) |
| Padrões dos itens | Pré-condições = PROC-ENV em clone novo; Limpeza = `down:clean`; Veredito = _reservado ao avaliador_ |

## 12. Itens verificáveis

#### CT-HML-001 — Artefatos SDD completos
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-010, AC-ENG-011 · **Momento:** HML
- **Procedimento:** conferir `docs/PRD.md`, e para FND e F01–F07 os arquivos `spec.md`, `plan.md`, `contract.md`; conferir na [matriz de rastreabilidade](../../product/contract-traceability.md) que todo AC e XAC tem item.
- **Resultado esperado:** 24 documentos presentes; nenhum critério sem item.
- **Evidências:** listagem; trecho da matriz.

#### CT-HML-002 — Separação de contexto em toda avaliação
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-012 · **Momento:** HML
- **Procedimento:** abrir todos os relatórios `EVAL-*`; comparar a sessão do avaliador com a sessão do implementador registrada no handoff de cada feature.
- **Resultado esperado:** nenhum relatório produzido pela sessão que implementou a feature; campo de separação de contexto preenchido em todos.
- **Evidências:** tabela relatório × sessão.

#### CT-HML-003 — Avaliações baseadas no contrato, com evidência
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-013, AC-ENG-014 · **Momento:** HML
- **Procedimento:** para cada relatório, conferir os campos do template e, por amostragem de 3 itens por relatório, que o arquivo de evidência citado existe.
- **Resultado esperado:** campos obrigatórios presentes (data, commit, ferramenta, modelo, resultado por item, evidências, veredito); evidências existentes.
- **Evidências:** checklist por relatório.

#### CT-HML-004 — Imutabilidade e reavaliação
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-015, AC-ENG-016 · **Momento:** HML (e G7 em cada wave)
- **Procedimento:** `for f in docs/features/*/evaluations/EVAL-*.md; do echo "$f $(git log --format=%H --follow -- "$f" | wc -l)"; done`; conferir que reprovações têm relatório posterior com commit diferente.
- **Resultado esperado:** cada relatório com exatamente 1 commit; toda reprovação seguida de novo relatório; relatório mais recente de cada feature APROVADA.
- **Evidências:** saída do laço; sequência por feature.

#### CT-HML-005 — Branches independentes da wave paralela
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-017 · **Momento:** IC-W4
- **Procedimento:** `git log --oneline wave-3-done..<merge de F04>` e idem para F05; conferir o ponto de partida comum (`git merge-base`).
- **Resultado esperado:** duas branches com commits próprios; ambas partem de `wave-3-done`.
- **Evidências:** saídas.

#### CT-HML-006 — Implementação simultânea comprovada
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-018 · **Momento:** IC-W4
- **Procedimento:** datas de commit (`git log --format=%cI`) do primeiro e do último commit exclusivo de cada branch.
- **Resultado esperado:** primeiro(F04) < último(F05) **e** primeiro(F05) < último(F04).
- **Reprovação:** qualquer desigualdade falsa.
- **Evidências:** as quatro datas.

#### CT-HML-007 — PRs integrados sem squash
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-019 · **Momento:** IC-W4 (README na HML)
- **Procedimento:** abrir os PRs de F04 e F05; conferir `merged` e que os commits individuais estão na `main` (`git branch --contains <commit>`); conferir os links no README.
- **Resultado esperado:** dois PRs `merged`; commits individuais presentes na `main` (proposta DEC-08); links no README.
- **Evidências:** URLs; saídas.

#### CT-HML-008 — Arquivo de estado coerente
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-020, AC-ENG-021 · **Momento:** HML
- **Procedimento:** para cada linha de `docs/project-state.md`, conferir o relatório mais recente, o PR e os gates.
- **Resultado esperado:** `Concluída` ⇔ relatório mais recente APROVADA + PR integrado + gates verdes; nenhuma divergência.
- **Evidências:** tabela de conferência.

#### CT-HML-009 — Repositório público e tudo na `main`
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-022, AC-ENG-023 · **Momento:** HML
- **Procedimento:** clonar sem credenciais; listar branches remotas abertas com trabalho não integrado.
- **Resultado esperado:** clone anônimo funciona; todos os artefatos (docs, código, relatórios, estado) na `main`.
- **Evidências:** saída do clone.

#### CT-HML-010 — README completo
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-024 · **Momento:** HML
- **Procedimento:** conferir no README: URLs do produto e da API; credenciais da seed; chave de parceiro; comandos; mapa dos artefatos; links dos PRs de F04 e F05; justificativas técnicas (links para ADRs). Conteúdo mínimo do brief: **PENDENTE**.
- **Resultado esperado:** todos os itens presentes.
- **Evidências:** checklist.

#### CT-HML-011 — Gates e XAC reexecutados na `main`
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-ENG-025 · **Momento:** HML
- **Procedimento:** no clone novo, `npm run gates` (G1–G7); reexecutar todos os itens de contrato que cobrem XAC (lista na [matriz](../../product/contract-traceability.md#5-critérios-cross-feature-consolidados)), inclusive CT-F04-019 (duas rodadas) e CT-F06-011.
- **Resultado esperado:** gates verdes; todos os itens PASS.
- **Evidências:** `reports/`; resultados por item.

#### CT-HML-012 — Fluxo oficial do avaliador (18 passos)
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-ENG-026 · **Momento:** HML
- **Procedimento:** **PENDENTE** — o conteúdo dos 18 passos está no brief, que não foi lido. Quando o brief chegar, este item ganha versão nova com um subitem por passo, mapeado na [matriz §7](../../product/contract-traceability.md#7-fluxo-oficial-do-avaliador).
- **Resultado esperado:** todos os passos executados com sucesso na `main`.
- **Situação atual:** item **BLOCKED** por pendência do brief; a homologação não pode ser aprovada sem ele.

#### CT-HML-013 — Clone limpo: subir, seed 2×, encerrar
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-ENG-001, 002, 005 (reexecução) · **Momento:** HML
- **Procedimento:** CT-FND-007, CT-F01-011 e CT-FND-008 no clone novo.
- **Resultado esperado:** como nos itens originais.
- **Evidências:** saídas.

#### CT-HML-014 — Tempos oficiais na homologação
- **Tipo:** assíncrono · **Obrigatório** · **Critérios:** AC-ENG-007, AC-F03-011 (reexecução) · **Momento:** HML
- **Procedimento:** CT-F03-006, CT-F03-008 e CT-F06-011 no modo padrão.
- **Resultado esperado:** faixas oficiais e observação aos 45 s.
- **Evidências:** tabelas temporais.

## 13–15. Evidências e mapeamento

| Critério | Item | Momento |
|---|---|---|
| AC-ENG-010, 011 | CT-HML-001 | HML |
| AC-ENG-012 | CT-HML-002 | HML |
| AC-ENG-013, 014 | CT-HML-003 | HML |
| AC-ENG-015, 016 | CT-HML-004 | HML |
| AC-ENG-017 | CT-HML-005 | IC-W4 |
| AC-ENG-018 | CT-HML-006 | IC-W4 |
| AC-ENG-019 | CT-HML-007 | IC-W4 |
| AC-ENG-020, 021 | CT-HML-008 | HML |
| AC-ENG-022, 023 | CT-HML-009 | HML |
| AC-ENG-024 | CT-HML-010 | HML |
| AC-ENG-025 | CT-HML-011 | HML |
| AC-ENG-026 | CT-HML-012 (BLOCKED) | HML |
| AC-ENG-001, 002, 005 | CT-HML-013 | HML |
| AC-ENG-007 | CT-HML-014 | HML |

## 16–21. Estratégia, veredito e reavaliação

Avaliador de homologação em sessão nova, sem participação em nenhuma implementação. IC-W4 gera um relatório `EVAL-HML-NNN` só com CT-HML-005..007 (os demais NOT_RUN). Homologação aprovada só com CT-HML-001..014 em PASS; enquanto CT-HML-012 estiver BLOCKED, o veredito máximo é "APROVADA PARCIALMENTE". Reavaliação em novo arquivo.
