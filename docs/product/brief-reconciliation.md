# Catraca — Reconciliação dos documentos com o brief

> Comparação do [brief](../brief.md), recebido em 2026-11-29, com os documentos produzidos sem ele (Passos 01–08). **Aprovado em 2026-11-29 e aplicado** ([CHG-002](../changes/CHG-002-brief-reconciliation.md)). O texto abaixo é a análise que propôs as mudanças, que dependiam de aprovação do mantenedor ([agent-governance.md §20](../development/agent-governance.md#20-controle-de-alterações)). Impedimento associado: BLK-004 no [project-state.json](../../project-state.json).

| Campo | Valor |
|---|---|
| Data | 2026-11-29 |
| Comparado | PRD §8, §22, §25, §26, §32; contratos FND (trechos), F01–F05 e HML por inteiro, F06 e F07 pelos resultados esperados; trechos das specs, da arquitetura, dos ADRs 003 e 005 e dos procedimentos de teste |
| Limite | Não é releitura linha a linha de todos os documentos. A aplicação das mudanças faz a segunda passada, documento a documento |

---

## 1. O que o brief confirma

Sem mudança de comportamento: atores e cadastro (nome, e-mail, senha); status e valores da API; R02, R03, R05, R06, R08; R07 (mensagem e `sold_out`); precedência e mensagens de R10; cancelamento só de evento publicado, em até 10 s, sem efeito de resposta tardia (R11); indicadores de R12; isolamento de R13; tabela do gateway e cartão de 16 dígitos; rotas, campos, códigos e ordem dos erros da API de parceiros; lista de fora de escopo; wave paralela com PRs; relatórios imutáveis; arquivo de estado.

## 2. Divergências que exigem mudança

| ID | O brief exige | Os documentos dizem | Impacto se não mudar | Mudança proposta | Artefatos afetados |
|---|---|---|---|---|---|
| **BRF-01** | R04, R10, R12: editar, publicar, cancelar, **check-in** e **painel** na página de gestão do evento (passos 10–14 do avaliador) | Check-in, painel e edição em páginas próprias (`/organizer/events/:id/check-in`, `/dashboard`, `/edit`), com links | Fluxo do avaliador pode falhar nos passos 10 e 14 | Uma página `/organizer/events/:eventId` com edição, ações, campo de check-in e painel; as features registram **seções** nela (CAP-F02-005). Rotas do backend não mudam | architecture §21; specs, planos e contratos de F02, F05, F06, F07; PRD AC-F02-009, AC-F05-013, AC-F07-001 |
| **BRF-02** | Cartão `0001` fica confirmado **em até 5 segundos** (aceite de Produto; passos 5 e 8) | Atraso sorteado em 2–5 s mais até 0,5 s de polling; o contrato aceita até 6 s | Compra pode confirmar depois de 5 s e reprovar, mesmo com o contrato aprovado | Sortear a faixa rápida em 2–4 s (continua "entre 2 e 5 segundos") e exigir confirmação observada em ≤ 5,0 s | async-processing §3.4; PROC-TIME; CT-F03-006, 007, 010; CT-F04-016; `application.yml` e a verificação do GATE-01 |
| **BRF-03** | "O relatório mais recente de cada feature aprova **todos** os itens do contrato" | Item complementar (`Comp`) pode ficar em FAIL; relatório de checkpoint reexecuta só parte dos itens | Entrega reprovada no critério de Avaliação e estado | `COMPLETED` exige todos os itens em PASS, inclusive `Comp`; toda avaliação de checkpoint reexecuta o contrato inteiro. Aprovação parcial continua só como estado intermediário | features/README §4; governança §10 e §18; guia de estado; validador e testes; contratos F04, F05 e HML |
| **BRF-04** | Na interface aparece o **rótulo** (pendente, confirmado, recusado, cancelado, estornado); em "Meus ingressos", evento, status e código (R09) | AC-F03-015 e CT-F03-015 conferem o status literal da API na tela e não conferem evento nem código | Tela pode ser aprovada mostrando `pending` ou sem o código | A tela mostra o rótulo em português; o contrato confere rótulo, evento e código | architecture §21; spec e contrato de F03; PRD AC-F03-015 |
| **BRF-05** | Cada regra R01–R13 citada em pelo menos um critério do PRD | R01, R03–R06, R08 e R09 sem texto e sem citação | Critério de Especificação reprovado | Citar: R01 em AC-F02-002..006; R03 em AC-F02-010..012 e AC-F03-014; R04 em AC-F02-009, AC-F05-013, AC-F07-001; R05 em AC-F03-001, AC-F06-011, AC-F07-006; R06 em AC-F03-001, 002, 004 e AC-F04-003; R08 em AC-F03-006..010; R09 em AC-F03-003, 015. Preencher "Regras" nos contratos | PRD §25 e §32; requirements.md; specs e contratos |
| **BRF-06** | Cada dependência do grafo tem pelo menos um critério cross-feature | O grafo mostra a FND alimentando as features, sem critério cross-feature para essas arestas | Critério de Especificação reprovado | Acrescentar um critério `XAC-FND-*` por feature que consome capacidade da FND, mapeado no contrato da consumidora | PRD §22 e §26; contratos F01–F07; matriz de rastreabilidade |
| **BRF-07** | Fluxo oficial de 18 passos e seções obrigatórias do README | CT-HML-012 bloqueado; CT-HML-010 com conteúdo pendente; CT-HML-008 e CT-FND-012 citam `docs/project-state.md` | Homologação não pode ser executada | Um subitem por passo em CT-HML-012; CT-HML-010 com as seções Como rodar, Endereços, Credenciais, Mapa dos artefatos (com links dos PRs) e Decisões (stack, R07, gateway assíncrono, isolamento da avaliação); trocar o caminho do estado | contratos HML e FND; PRD §32.5; matriz §7 |

## 3. Pendências que o brief resolve

| Pendência | Resposta do brief |
|---|---|
| OPEN-A04 (validade do cartão) | Exatamente 16 dígitos |
| OPEN-P-04 (formato de `startsAt`) | ISO-8601 com deslocamento, como no exemplo; fuso livre |
| OPEN-P-06 / OPEN-A03 (cancelar rascunho) | Só evento publicado pode ser cancelado; a proposta de rejeitar se mantém |
| OPEN-P-12 / OPEN-A13 (ingresso usado no cancelamento) | Todo confirmado vira estornado, inclusive com check-in |
| OPEN-P-07 (tela de "Evento cancelado") | Pode aparecer no lugar do campo, na página de gestão (ver BRF-01) |
| OPEN-A12 (visitante compra?) | Não: a compra é do participante ou do parceiro |
| DIV-P04-05 (colunas e limites do evento) | R01: nome, data e hora, local, lotação ≥ 1, preço > 0. O brief não pede descrição. O data-model passa a `name`, sem `description`, `CHECK (price_cents > 0)`; não contraria a decisão do ADR-003 |

## 4. Decisões que o brief deixa com o projeto

| ID | Proposta |
|---|---|
| DIV-P04-06 | Código do ingresso com 8 caracteres |
| DIV-P04-07 | Migrations `V1_0NN` (FND) e `V1_1NN` (F01) |
| DEC-05 | Coluna `buyer_email` criada já na FND |

## 5. Ambiente

O brief diz: "No Windows, desenvolva no WSL". O desenvolvimento até aqui usou Git Bash no Windows, e a máquina não tinha distribuição WSL instalada (relatório do Passo 06). A CI roda os gates em Linux. Recomendação: instalar o WSL 2 com Ubuntu e a integração do Docker Desktop antes de implementar as features. Não é pré-requisito das mudanças documentais acima.

## 6. Próximo passo

Com a aprovação de BRF-01..07 e das decisões da §4: aplicar as mudanças com versão incrementada e registro em `docs/changes/`, resolver BLK-004 e retomar a FND.
