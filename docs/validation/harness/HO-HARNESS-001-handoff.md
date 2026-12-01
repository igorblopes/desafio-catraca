# HO-HARNESS-001 — Handoff da validação do harness em clone limpo (Passo 21 → correção → nova execução do Passo 21)

| Campo | Valor |
|---|---|
| Tipo | avaliação (validação operacional do harness) |
| Origem | Passo 21, avaliador independente (Claude Code, app desktop em Remote Control na máquina do mantenedor, `claude-opus-5-5`), 2026-12-01 09:52Z–10:20Z |
| Destino | responsável pelas correções (fluxo de correção, [docs/agents/correction.md](../../agents/correction.md)); depois, nova execução do Passo 21 e só então o Passo 22 |
| Repositório | https://github.com/igorblopes/desafio-catraca |
| **SHA validado** | `43709e3a68844cf9c8715d3ddaaa414c2712e317` (`main`, merge do PR #37) |
| Relatório | [evaluation-001.md](evaluation-001.md) — **HARNESS REPROVADO — CORREÇÕES NECESSÁRIAS** (17 PASS, 1 FAIL, 1 BLOCKED obrigatórias; 7 PASS complementares) |
| Branch deste registro | `docs/harness-eval-001` (base `43709e3`); só documentação, sem mudança no estado |

## 1. Ambiente usado

- Windows 11 Pro 10.0.26300, Git Bash (bash 5.3.15), Docker Desktop 4.96.3 (Engine 29.9.2, Compose v5.6.1, backend WSL 2), Git 2.55.0.windows.2, Node.js v26.13.0.
- Isolamento: **mesma máquina do desenvolvimento**, diretório novo `D:\Projetos\Fullcycle\catraca-p21-eval\`, clone real do GitHub (`catraca-clean`), projeto Compose e volume novos, nenhuma variável do projeto no shell, nenhum `.env`. Cache de build aquecido na rodada oficial.
- Sem distribuição WSL 2 de usuário nem Linux/macOS disponíveis: plataforma oficial do avaliador **não exercitada** (HARNESS-015 BLOCKED).

## 2. Comandos e endereços (README)

| Item | Valor |
|---|---|
| Subida | `./scripts/up.sh` (ou `npm run up`) |
| Encerramento | `./scripts/down.sh` (ou `npm run down`); dados preservados; apagar: `./scripts/reset.sh --yes` |
| Gates | `./scripts/gates.sh` (ou `npm run gates`) |
| Web | http://localhost:8080/ |
| API | `$API=http://localhost:8080`, rotas `$API/api/partner/...` |
| Credenciais locais | README §5 (Organizador A, Organizador B, Participante; chave `X-Api-Key` do Parceiro Demo) — valores simulados |
| Gateway | `simulated`, perfis `default,seed`, faixas 2–4 s e 30–40 s, worker 500 ms |

## 3. Resultados

| Operação | Comando | Duração | Saída | Resultado |
|---|---|---|---|---|
| Clone | `git clone --branch main …` | ~3 s | 0 | `43709e3`, árvore limpa |
| 1ª subida | `./scripts/up.sh` | 26 s | 0 | READY; migration 1.001; seed `users_created=3` |
| Gates (oficial) | `./scripts/gates.sh` | 445 s | **1** | 16/17; GATE-13 28/29 (F-H21-01) |
| Encerramento | `./scripts/down.sh` | 7 s | 0 | 0 containers, 0 redes, porta 8080 sem resposta, volume preservado |
| 2ª subida | `./scripts/up.sh` | 24 s | 0 | READY; sem migration nova; seed `users_created=0` |
| Gates (repetição) | `./scripts/gates.sh` | 437 s | 0 | 17/17, 29/29 E2E |
| Encerramento final (2×) | `./scripts/down.sh` | 6 s / 3 s | 0 / 0 | 2ª: "já está encerrado" |

- Seed: as 3 contas e a chave funcionaram antes e depois do reinício; 1 linha por e-mail; `seed.sh` extra sem linhas novas. Dados do 1º ciclo preservados.
- Smoke: evento lotação 2 / R$ 100,00; vitrine 0001 confirmado em 3,2 s; API 202 → confirmado em 2,6 s; painel 2 / 0 / 0 vagas / R$ 200,00; repetido após o reinício.
- Gateway nos tempos oficiais: 0001/0002/outros em 2,0–4,0 s agendados; 0003 37,7 s; 0004 39,3 s.
- Complementares: 2º clone na porta 8090 sem cache de camadas (69 s, sem interferência); teste negativo dos gates (saída 1); CI da `main` em `43709e3` verde.

## 4. Falha a corrigir

**F-H21-01** — uma requisição autenticada à API de parceiros que leva o cookie `JSESSIONID` de uma pessoa troca o id da sessão e o id antigo passa a dar 401. Reprodução determinística por curl no relatório §28. Efeito: CT-F07-017 (`tests/e2e/specs/f07-dashboard.spec.ts:204`, 30 compras pela API com o contexto do organizador) falha quando o id final no navegador já foi trocado; GATE-13 não determinístico.

Ação sugerida (não executada aqui; o avaliador não corrige):

1. Branch `fix/<ID>-partner-session` a partir da `main`.
2. Fazer a cadeia `/api/partner/**` não tocar a sessão HTTP existente (sem criar, ler ou trocar id) **ou**, se o comportamento for aceito, isolar o teste para não compartilhar cookies — a decisão é do mantenedor, pois a primeira opção muda o produto.
3. Teste de regressão: chamada de parceiro autenticada com cookie de sessão válido → `/api/auth/me` continua 200 e nenhum `Set-Cookie: JSESSIONID` na resposta de parceiro.
4. `./scripts/gates.sh` completo, de preferência repetido algumas vezes para afastar a intermitência.
5. Avaliação independente da correção; integração por PR com merge commit.
6. Nova execução do Passo 21 em clone limpo (`docs/validation/harness/evaluation-002.md`), de preferência em Linux, macOS ou WSL 2 de usuário (fecha HARNESS-015).

## 5. Pendências e limitações

- HARNESS-015 BLOCKED: falta execução em Linux/macOS/WSL 2.
- OBS-H21-01: clone numa pasta com o mesmo nome de um ambiente anterior reaproveita o volume dele após `down.sh` (identificador = nome da pasta; dono verificado só por containers).
- OBS-H21-02/03: textos do resumo dos gates (lista PLANNED) e do `up.sh` (contagem de migrations).
- Governança: `audit-002` ainda não executada (prevista antes do Passo 21 em `remediation-001`); BLK-003 (`main` sem proteção) e BLK-006 abertos; IC-W4 `FAILED`, HML `PLANNED`.
- Os bancos e dados desta avaliação (volumes `catraca-catraca-clean_db-data` e `catraca-catraca-clean-2_db-data` na máquina do mantenedor) **não** servem de ambiente limpo para o Passo 22.

## 6. O que não foi feito

Nenhuma correção de código, script, Dockerfile, migration, seed ou teste; nenhum relatório anterior alterado; nenhuma limpeza global do Docker; nenhum container de outro projeto tocado; Passos 22–24 não iniciados. O produto **não** está homologado.
