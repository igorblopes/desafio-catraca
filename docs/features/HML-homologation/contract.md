# HML — Homologação final e governança · Contrato de avaliação

> Contrato **transversal**: reúne as verificações que não pertencem a uma feature de produto — processo SDD, avaliação independente, imutabilidade dos relatórios, evidência de paralelismo, arquivo de estado, entrega pública e homologação final na `main`. Os itens de paralelismo são executados no checkpoint IC-W4; os demais, na homologação (HML), depois de W6. Regras comuns: [README §4–§6](../README.md#4-regras-comuns-de-avaliação).

> **Legenda de cores:** 🟧 Checkpoint e homologação · 🟦 Wave paralela · 🟥 Pendência

## 1–6. Identificação, versão, referências e escopo

| Campo | Valor |
|---|---|
| Escopo | AC-ENG-010..026; reexecução de AC-ENG-001, 002, 005, 007; reexecução de todos os XAC e do fluxo oficial na `main` |
| Versão do contrato | 0.2.0 ([CHG-002](../../changes/CHG-002-brief-reconciliation.md)) |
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
- **Procedimento:** para cada feature de `project-state.json`, conferir o relatório mais recente, o PR e os gates.
- **Resultado esperado:** todas as features `COMPLETED`, com o caminho do relatório mais recente existente; `COMPLETED` ⇔ relatório mais recente `APROVADA` (todos os itens) + PR integrado + gates verdes; `node scripts/governance/validate-state.mjs --final` = 0.
- **Evidências:** tabela de conferência.

#### CT-HML-009 — Repositório público e tudo na `main`
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-022, AC-ENG-023 · **Momento:** HML
- **Procedimento:** clonar sem credenciais; listar branches remotas abertas com trabalho não integrado.
- **Resultado esperado:** clone anônimo funciona; todos os artefatos (docs, código, relatórios, estado) na `main`.
- **Evidências:** saída do clone.

#### CT-HML-010 — README completo
- **Tipo:** documental · **Obrigatório** · **Critérios:** AC-ENG-024 · **Momento:** HML
- **Procedimento:** conferir no README as seções do "Entregável" do [brief](../../brief.md): **Como rodar** (pré-requisitos e comandos de subir, derrubar e gates); **Endereços** (`$WEB` e `$API`); **Credenciais** (organizador A, organizador B, participante da seed e chave de parceiro); **Mapa dos artefatos** (PRD, pasta de cada feature com spec, plano, contrato e relatórios, arquivo de estado, `AGENTS.md` e links dos PRs da wave paralela); **Decisões** (stack e por quê, como a R07 foi garantida sob concorrência, como a resposta assíncrona do gateway foi implementada e como a avaliação foi isolada do implementador).
- **Resultado esperado:** as cinco seções presentes e completas; repositório público com tudo na `main`.
- **Evidências:** checklist.

#### CT-HML-011 — Gates e XAC reexecutados na `main`
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-ENG-025 · **Momento:** HML
- **Procedimento:** no clone novo, `npm run gates` (G1–G7); reexecutar todos os itens de contrato que cobrem XAC (lista na [matriz](../../product/contract-traceability.md#5-critérios-cross-feature-consolidados)), inclusive CT-F04-019 (duas rodadas) e CT-F06-011.
- **Resultado esperado:** gates verdes; todos os itens PASS.
- **Evidências:** `reports/`; resultados por item.

#### CT-HML-012 — Fluxo oficial do avaliador (18 passos)
- **Tipo:** integração · **Obrigatório** · **Critérios:** AC-ENG-026 · **Momento:** HML
- **Procedimento:** executar na ordem, na `main`, em clone limpo, os 18 passos do [brief](../../brief.md) ("Fluxo do avaliador"), com os comandos do próprio brief. O texto do brief prevalece sobre o resumo abaixo.
- **Resultado esperado:** todos os passos com o resultado descrito. Qualquer verificação dos passos 1 a 17 que falhe reprova o item.
- **Evidências:** saída de cada comando, respostas HTTP com horário, capturas das telas e a tabela abaixo preenchida.

| Passo | Ação | Esperado | Resultado |
|---|---|---|---|
| 1 | Clone em pasta vazia e comando de subida do README | Produto acessível em `$WEB`, seed carregada, sem outro passo | _reservado ao avaliador_ |
| 2 | A cria E1 (lotação 2, R$ 100,00, mês seguinte) sem publicar | Deslogado, vitrine e `GET /api/partner/events` não mostram E1 | _reservado ao avaliador_ |
| 3 | A tenta criar evento com a data de ontem | Criação rejeitada | _reservado ao avaliador_ |
| 4 | A publica E1 | Aparece na vitrine e na API com `availableSeats` 2 e `priceCents` 10000 | _reservado ao avaliador_ |
| 5 | Participante novo (cadastro pela interface) compra E1 com `…0001` | "Meus ingressos": pendente e, em até 5 s, confirmado; código C1 | _reservado ao avaliador_ |
| 6 | Compra pela API com `…0004` | 202 `pending` (`$T2`, C2); `availableSeats` 0 | _reservado ao avaliador_ |
| 7 | Antes de 30 s, compra pela API com `…0001` | 409 `sold_out`; vitrine mostra "Ingressos esgotados" ao participante | _reservado ao avaliador_ |
| 8 | Aos 45 s do passo 6; compra T3 com `…0001` | `$T2` `declined`, `availableSeats` 1; T3 `confirmed` em até 5 s | _reservado ao avaliador_ |
| 9 | A reduz E1 para 1; muda preço para R$ 150,00 e lotação para 3; compra T4 | Redução rejeitada; mudança aceita; painel 3 / 0 / 0 / 0 / R$ 350,00 / 0 | _reservado ao avaliador_ |
| 10 | Check-in em E1: C1, C1, C2, `ZZZZZZZZ`; copiar a URL de gestão | "Entrada liberada", "Ingresso já utilizado", "Ingresso não confirmado", "Ingresso inválido para este evento"; Check-ins 1 | _reservado ao avaliador_ |
| 11 | B lista eventos e abre a URL de E1; B cria E2 e compra C3; participante e deslogado abrem a URL; A usa C3 em E1 | Nenhum dado de E1 para B, participante e deslogado; C3 "Ingresso inválido para este evento" | _reservado ao avaliador_ |
| 12 | A publica E3 (5, R$ 50,00) com a gestão aberta; compra T5 `…0003` e T6 `…0001`; cancela antes de 30 s | T6 confirmado antes do cancelamento | _reservado ao avaliador_ |
| 13 | Conferir E3 após cancelar | Fora da vitrine e da API; compra 404 `event_not_available`; em até 10 s T6 `refunded` e T5 `cancelled`; gestão não permite editar | _reservado ao avaliador_ |
| 14 | Aos 45 s de T5; check-in de C6; painel | T5 continua `cancelled`; "Evento cancelado"; painel 0 / 0 / 0 / 0 / R$ 0,00 / 1 | _reservado ao avaliador_ |
| 15 | 30 compras simultâneas em E4 (lotação 5) e de novo em E5 | Exatamente 5 × 202 e 25 × 409; em até 10 s Confirmados 5 e vagas 0 | _reservado ao avaliador_ |
| 16 | As três rotas sem chave e com chave errada; cartão "123"; ingresso inexistente | 401 `unauthorized`; 422 `invalid_request`; 404 `ticket_not_found` | _reservado ao avaliador_ |
| 17 | Gates; derrubar; `docker ps`; subir de novo | Gates passam; nenhuma porta nem container; sobe sem erro; credenciais funcionam | _reservado ao avaliador_ |
| 18 | Conferir pelo mapa do README os artefatos e os PRs; `git log` de um relatório | Critérios de Especificação, Avaliação e estado e Paralelismo atendidos; cada relatório em um único commit | _reservado ao avaliador_ |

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
| AC-ENG-026 | CT-HML-012 | HML |
| AC-ENG-001, 002, 005 | CT-HML-013 | HML |
| AC-ENG-007 | CT-HML-014 | HML |

## 16–21. Estratégia, veredito e reavaliação

Avaliador de homologação em sessão nova, sem participação em nenhuma implementação. IC-W4 gera um relatório `EVAL-HML-NNN` só com CT-HML-005..007 (os demais NOT_RUN). Homologação aprovada só com CT-HML-001..014 em PASS. O relatório final de homologação executa o contrato inteiro. Reavaliação em novo arquivo.
