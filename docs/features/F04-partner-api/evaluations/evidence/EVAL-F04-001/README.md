# Evidências — EVAL-F04-001

Produzidas pelo avaliador independente na sessão `session_01F7PWCQqeu5gU7fxYG2e4dU`, ambiente `eval-f04` (porta 8094, modo padrão), commit `33094de4e3e5c518936d951341c53df28df70aab`. Relatório: [EVAL-F04-001-20261129.md](../../EVAL-F04-001-20261129.md).

| Arquivo / pasta | Conteúdo |
|---|---|
| `00-env.txt` | commit, árvore limpa, diff contra a `main`, versões, perfis do `api`, saúde |
| `00-sessions.txt` | 30 participantes de carga cadastrados (`pNN-eval-f04-001@catraca.test`) |
| `CT-F04-0NN.txt` | um arquivo por item, com comandos, respostas completas e SQL |
| `CT-F04-003/004-tentativa1-descartada.txt` | 1ª tentativa descartada: erro do script do avaliador (variável perdida num subshell e nome de tabela errado no SQL); refeita com evento novo |
| `timing/` | CT-F04-016: JSON com `t_req`, `t_resp` e cada observação; SQL com `created_at`, `due_at`, `status_changed_at` |
| `conc/R1`, `conc/R2`, `conc-R*-codes.txt` | CT-F04-019: saída do comando oficial, 60 corpos `out-*.json`, ids aceitos × banco, linhas de log, polling pós-processamento |
| `npm-eval-concurrency*.log` | corroboração com `npm run eval:concurrency` (não substitui `conc/`) |
| `mixed/M1..M3` | CT-F04-020: 30 corpos por evento, códigos por canal, SQL |
| `ui/` | CT-F04-014(b): captura da vitrine do visitante e log do Playwright |
| `gates/` | `./scripts/gates.sh` completo no commit avaliado: `summary.json`, `summary.txt`, console, JUnit de `PartnerApiContractIT` e `PartnerApiConcurrencyIT`, ASYNC-07 |
| `E-logs-higiene.txt` | complementar: log completo do `api` sem cartão, chave ou e-mail de comprador |
| `scripts/` | scripts do avaliador |

**Sanitização.** Números de cartão de teste aparecem como `4000********NNNN` nas evidências e nos scripts commitados (a execução usou os cartões de teste do brief). Chave do parceiro e senha da seed foram trocadas por marcadores em `scripts/env.sh` (valores no README do projeto, seção "Credenciais"); a senha dos participantes de carga também. A chave inativa `chave-inativa-eval-f04-001` só existiu no banco descartável da avaliação.
