# Correção 001 do harness — Passo 21.2 (F-H21-01)

> Relatório do **responsável pelas correções** (papel implementador, fluxo de correção). As execuções aqui são **evidências do implementador**, não avaliação independente. O relatório de origem, [evaluation-001.md](evaluation-001.md), fica intacto.

| Campo | Valor |
|---|---|
| Data (UTC) | 2026-12-01, 10:27Z–11:05Z |
| Executor | Claude Code (app desktop, Remote Control na máquina do mantenedor), sessão separada da do avaliador do Passo 21 |
| Relatório de origem | [evaluation-001.md](evaluation-001.md) (HARNESS REPROVADO — CORREÇÕES NECESSÁRIAS), handoff [HO-HARNESS-001](HO-HARNESS-001-handoff.md) |
| SHA avaliado no Passo 21 | `43709e3a68844cf9c8715d3ddaaa414c2712e317` |
| SHA da `main` no início | `18daa8dd2f656d9a562ef088f806454b907ce6b6` (só documentação depois de `43709e3`: PR #38) |
| Branch de correção | `fix/FND-partner-session` (a partir de `18daa8d`) |
| **SHA candidato** | `8035afac42f3623b706aceb00c75a05333006598` |
| Falhas atribuídas | F-H21-01 (FAIL, HARNESS-008). HARNESS-015 (BLOCKED, plataforma WSL 2/Linux/macOS) **não** é defeito de código: fica para a reavaliação |
| Ambiente | Windows 11 Pro 10.0.26300, Git Bash, Docker Desktop (Engine 29.9.2, Compose 5.6.1), Node v26.13.0; Java, Maven, PostgreSQL e Playwright só em containers |
| Dependências novas | nenhuma (nem no host, nem no `pom.xml`/`package.json`) |

## 1. Resumo executivo

- **Falhas recebidas:** 1 (F-H21-01). Observações OBS-H21-01..04 não são falhas e não foram tratadas (§8).
- **Falhas reproduzidas:** 1, de forma determinística, por teste de integração novo (vermelho na `main`) e pelo roteiro curl do avaliador (401 em 3/3 e depois de 30 chamadas simultâneas).
- **Causa identificada:** defeito do produto na cadeia de segurança de parceiros (`SecurityConfiguration.partnerChain`, FND), não do harness: a declaração `sessionCreationPolicy(STATELESS)` liga o `SessionManagementFilter` do Spring Security 7.1.3, cuja proteção padrão contra fixação de sessão chama `changeSessionId()` na sessão HTTP existente quando a chave autentica o pedido. O gate só ficou instável porque o CT-F07-017 manda 30 dessas chamadas com o cookie do organizador.
- **Correção:** `sessionFixation(none)` só na cadeia de parceiros (que não tem login a proteger); cadeia de pessoas inalterada. Registro em [CHG-010](../../changes/CHG-010-partner-chain-session.md). Nenhum teste existente alterado.
- **Situação:** 3 execuções completas de `./scripts/gates.sh` com saída 0 (17/17, GATE-13 29/29), duas delas em clone limpo no candidato; ciclo up → seed → curl → down → up → seed → down sem erro. FND em `AWAITING_EVALUATION` com o candidato `8035afa`. **Não** há avaliação independente desta correção.

## 2. Reprodução (Etapa 5.2)

| Comando | Ambiente | Esperado | Observado | Saída | Evidência |
|---|---|---|---|---|---|
| `mvnw … failsafe:integration-test -Dit.test=PartnerChainSessionIT` (imagem `backend-tests`, `db-test`) | `main` `18daa8d` + teste novo | id de sessão igual depois da chamada de parceiro | 2 de 3 casos falham: id trocado (`Optional[9500…]` ≠ `EB4C…`) na chamada única e nas 30 simultâneas; o caso "só cookie" passa | 1 | [regression-test/red-main-18daa8d+test.txt](correction-001/regression-test/red-main-18daa8d+test.txt) |
| [repro.sh](correction-001/repro/repro.sh) `http://localhost:8097` (roteiro do avaliador, §28) | clone da branch em `18daa8d`, `CATRACA_ENV=p212-before`, porta 8097 | `me` = 200 depois da chamada de parceiro | 1ª chamada: `Set-Cookie: JSESSIONID` e `me` com o id original = **401**; segue 401 nas demais e após 30 simultâneas | — | [repro/repro-before-fix-main-18daa8d.txt](correction-001/repro/repro-before-fix-main-18daa8d.txt) |

O ambiente `p212-before` foi criado só para isso e removido depois com `CATRACA_ENV=p212-before ./scripts/reset.sh --yes` (apenas o volume dele).

## 3. Causa raiz (Etapa 5.3)

| Falha | Sintoma | Causa raiz | Componente | Impacto |
|---|---|---|---|---|
| F-H21-01 | GATE-13 28/29 em 1 de 2 execuções: CT-F07-017 perde a sessão do organizador depois de 30 compras pela API de parceiros feitas com `orgA.page.request` (mesmos cookies do navegador) | Em `SecurityConfiguration.partnerChain`, `sessionCreationPolicy(STATELESS)` registra a propriedade em `SessionManagementConfigurer.propertiesThatRequireImplicitAuthentication` (verificado com `javap` em `spring-security-config-7.1.3.jar`), o que adiciona o `SessionManagementFilter`. Com autenticação não anônima (o `PartnerKeyFilter` roda antes) e sem contexto no repositório (`STATELESS` = atributo de request), o filtro chama a estratégia padrão `ChangeSessionIdAuthenticationStrategy`, que troca o id de qualquer sessão HTTP existente. O id antigo deixa de existir → 401. Sem chave (anônimo), o filtro não age — por isso o controle do avaliador não mudava a sessão | FND — `identity.web.SecurityConfiguration` (cadeia 1). O `PartnerKeyFilter` (F01) e a F04 estão corretos | Produto: chamadas de parceiro com cookie de pessoa derrubam a sessão da pessoa (impacto real baixo: clientes de API não mandam cookie de navegador). Harness: o comando oficial de gates fica não determinístico na `main` |

Não é problema de harness, Docker, timing ou ambiente: a reprodução é determinística e independe da ordem de subida.

## 4. Matriz de correções

| Falha | Causa raiz | Correção | Evidência | Resultado local |
|---|---|---|---|---|
| F-H21-01 | proteção contra fixação de sessão do Spring Security ativa numa cadeia que deveria ser "sem sessão" (FND spec §23, ADR-008) | `.sessionFixation(fixation -> fixation.none())` na cadeia de parceiros, com javadoc explicando o porquê ([e98d4c9](#7-versionamento)); teste de regressão `PartnerChainSessionIT` (3 casos) | [regression-test/green-fix.txt](correction-001/regression-test/green-fix.txt) (53 testes de identity/partnerapi verdes), [repro/repro-after-fix.txt](correction-001/repro/repro-after-fix.txt), gates abaixo | corrigida localmente; **aguardando reavaliação** |

Alternativas descartadas (detalhe no CHG-010): isolar os cookies no E2E (esconderia o defeito e mudaria o teste para acomodar o produto); remover `STATELESS` (voltaria a usar a sessão HTTP na cadeia de parceiros).

### Testes de regressão (Etapa 5.15)

`backend/src/test/java/br/com/catraca/identity/PartnerChainSessionIT.java`, rodado no GATE-06:

1. chave válida + cookie de sessão → 200, id inalterado no cliente, `/api/auth/me` = 200, e o id original continua válido num cliente novo;
2. 30 chamadas simultâneas (utilitário `ConcurrentExecution`) com o mesmo cookie → todas 200, id inalterado, `me` = 200;
3. só cookie, sem chave → 401 literal `{"error":"unauthorized"}` e sessão intacta (garante que o cookie não autentica a API de parceiros).

O CT-F07-017 continua igual e volta a cobrir o cenário de ponta a ponta.

## 5. Resultados operacionais (Etapa 5.16, evidências do implementador)

| Operação | Comando | Resultado | Evidência |
|---|---|---|---|
| Gates (1ª) | `./scripts/gates.sh` na pasta de trabalho, `e98d4c9` + ajuste de comentário do teste (commit `8035afa`) | saída 0; 17/17; GATE-06 251/251; GATE-13 29/29 (`20261201t103143z-612345`) | [gates/gates-1-e98d4c9.txt](correction-001/gates/gates-1-e98d4c9.txt) |
| Clone limpo | `git clone --branch fix/FND-partner-session` (do repositório local) em pasta nova, sem `.env` | `8035afa`, árvore limpa | — |
| 1ª subida | `./scripts/up.sh` | saída 0, 26 s; READY; migrations OK; seed OK; gateway `simulated` (tempos oficiais, perfis `default,seed`) | [lifecycle/up-1.txt](correction-001/lifecycle/up-1.txt) |
| Seed | `./scripts/db-sql.sh "select email, role …"` | Organizador A/B (`organizer`), Participante (`participant`), "Parceiro Demo" ativo | [lifecycle/seed-1.txt](correction-001/lifecycle/seed-1.txt) |
| Smoke | `curl /api/health`; [repro.sh](correction-001/repro/repro.sh) | `{"status":"UP"}`; login 200; chave+cookie → 200 **sem** `Set-Cookie: JSESSIONID`, `me` = 200 (3/3 e após 30 simultâneas); sem chave → 401 e `me` = 200 | [lifecycle/health-1.txt](correction-001/lifecycle/health-1.txt), [repro/repro-after-fix.txt](correction-001/repro/repro-after-fix.txt) |
| Encerramento | `./scripts/down.sh` | saída 0; nenhum container nem rede do projeto; volume preservado; porta 8080 sem resposta | [lifecycle/down-1.txt](correction-001/lifecycle/down-1.txt), [lifecycle/after-down-1.txt](correction-001/lifecycle/after-down-1.txt) |
| 2ª subida | `./scripts/up.sh` | saída 0; READY; sem duplicação (3 usuários, 3 e-mails distintos, 1 parceiro); repro = 200 | [lifecycle/up-2.txt](correction-001/lifecycle/up-2.txt), [lifecycle/seed-2.txt](correction-001/lifecycle/seed-2.txt), [repro/repro-after-fix-2.txt](correction-001/repro/repro-after-fix-2.txt) |
| Encerramento final | `./scripts/down.sh` | saída 0; 0 containers do projeto | [lifecycle/down-2.txt](correction-001/lifecycle/down-2.txt) |
| Gates (2ª e 3ª) | `./scripts/gates.sh` no clone limpo, `8035afa` | saída 0 e 0; 17/17; GATE-13 29/29 nas duas; 450 s e 446 s (`20261201t104157z-ec88d3`, `20261201t104927z-e34295`) | [gates/gates-2-8035afa.txt](correction-001/gates/gates-2-8035afa.txt), [gates/gates-3-8035afa.txt](correction-001/gates/gates-3-8035afa.txt) |

Depois das execuções, o ambiente do clone foi removido com `./scripts/reset.sh --yes` (só o volume `catraca-catraca-p212_db-data`, criado aqui). Nenhuma limpeza global do Docker; nenhum recurso de outro projeto tocado. Três execuções verdes reduzem, mas não eliminam por si, a dúvida de intermitência; o argumento principal é que a causa foi removida e o teste de regressão a cobre de forma determinística.

## 6. Impacto (Etapa 5.17)

| Componente | Alteração | Contrato afetado | Reavaliação necessária |
|---|---|---|---|
| FND — `SecurityConfiguration` (cadeia 1) | `sessionFixation(none)`; javadoc | nenhum item alterado; alinha o código à FND spec §23 e ao ADR-008 | **sim**: nova avaliação da FND no candidato (fluxo de correção: todos os itens) |
| F01 — `PartnerKeyFilter`, login/sessão | nenhuma; a troca de id no **login** (CT-F01-002) é da cadeia 2 e continua | nenhum | não obrigatória; recomendada reexecução pontual de CT-F01-002 e CT-F01-007 |
| F04 — API de parceiros | nenhuma no código; respostas deixam de trazer `Set-Cookie: JSESSIONID` quando o pedido tem cookie de pessoa (fora do contrato fixo) | nenhum (status, corpos e cabeçalhos do contrato iguais; `PartnerApiContractIT` 18/18) | não obrigatória; recomendada reexecução dos itens de autenticação |
| F07 — painel | nenhuma; o CT-F07-017 passa a ser determinístico | nenhum | não obrigatória; CT-F07-017 deve ser observado nas execuções de gates da reavaliação do harness |
| Persistência, migrations, seed, gateway, assíncrono, transações | nenhuma | — | — |
| Harness (scripts, Compose, Dockerfiles, gates) | nenhuma | — | nova execução do Passo 21 (`evaluation-002`) em clone limpo |

Relatórios anteriores de F01, F04, F06 e F07 e a XFV-001 continuam válidos para o que verificaram. Documentação atualizada: [as-built §segurança](../../architecture/as-built.md) (linha "API Key"). README, AGENTS.md, guias operacionais e catálogo de gates não precisaram de mudança (nenhum comando mudou).

## 7. Versionamento

| Item | Valor |
|---|---|
| Branch | `fix/FND-partner-session` |
| SHA original | avaliado `43709e3`; base da branch `18daa8d` |
| Commits | `999372b` test(FND): reproduce partner call rotating the person session (F-H21-01) · `e98d4c9` fix(FND): keep person sessions untouched by the partner chain · `8035afa` test(FND): cite the security section of the FND spec in the regression test · depois do candidato, só documentação/estado: CHG-010, este relatório, handoff, pedido de avaliação, `project-state.json` |
| SHA candidato | `8035afac42f3623b706aceb00c75a05333006598` |
| Pull Request | a abrir pelo mantenedor depois do push (template do repositório); **sem merge** antes da avaliação independente |
| Estado | FND `COMPLETED → IN_PROGRESS` (regressão na `main`) `→ AWAITING_EVALUATION` com o candidato; `validate-state.mjs` = 0 |

## 8. Limitações e o que não foi tratado

- **HARNESS-015 (BLOCKED):** continua sem execução em Linux, macOS ou WSL 2 de usuário; a máquina só tem Windows + Git Bash e instalar uma distribuição é proibido nesta etapa. Não é correção de código.
- **OBS-H21-01** (volume reaproveitado por clone com o mesmo nome de pasta), **OBS-H21-02/03** (textos do resumo dos gates e do `up.sh`) e **OBS-H21-04** (governança: `audit-002`, BLK-003, BLK-006) não são falhas do relatório e ficaram fora do escopo. A OBS-H21-03 aparece de novo nesta execução ("1 migration(s) aplicada(s)" na 2ª subida).
- O clone limpo foi feito do repositório local (a branch ainda não está no GitHub), na mesma máquina do desenvolvimento, com cache de imagens aquecido.
- Esta é a validação do implementador; **não** é avaliação independente. O produto **não** está homologado e o Passo 22 não foi iniciado.

## 9. Resultado final

**CORREÇÕES IMPLEMENTADAS — AGUARDANDO REAVALIAÇÃO.**

Próximos passos: (1) push da branch e PR; (2) avaliação independente da FND no candidato `8035afa` (sessão nova, [pedido](../../features/FND-foundation/evaluations/requests/REQ-FND-20261201-8035afa.md)); (3) integração por merge commit; (4) nova execução do Passo 21 em outro clone limpo, de preferência em Linux/macOS/WSL 2, sem reutilizar dados ou configurações desta correção, gerando `docs/validation/harness/evaluation-002.md`.
