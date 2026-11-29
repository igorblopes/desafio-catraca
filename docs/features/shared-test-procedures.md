# Catraca — Procedimentos compartilhados de avaliação

> Procedimentos que vários contratos usam: preparar o ambiente, abrir uma sessão HTTP, criar eventos de teste, inserir fixtures, medir tempo e executar o **teste oficial de concorrência** (R07). Ficam aqui para que cada contrato só diga "execute PROC-X com estes dados". Tudo o que é comando do projeto é **[PLANEJADO]** ([README §3.3](README.md#33-comandos-existentes--planejados)); nada foi executado neste passo.

> **Legenda de cores:** ⬜ Fundação e harness · 🟩 Feature sequencial · 🟦 Feature paralela · 🟧 Checkpoint · 🟥 Risco

---

## 1. Variáveis usadas nos procedimentos

| Variável | Valor | Origem |
|---|---|---|
| `BASE` | `http://localhost:${CATRACA_HTTP_PORT:-8080}` | `.env` local [PLANEJADO TASK-FND-009] |
| `API` | igual a `BASE` (a API é servida pelo Nginx em `/api`) | [ADR-012](../adrs/ADR-012-local-infrastructure.md) |
| `KEY` | Chave de parceiro da seed (`CATRACA_SEED_PARTNER_KEY`) | README do projeto [PLANEJADO TASK-F01-007] |
| `ORG_A_EMAIL`, `ORG_B_EMAIL`, `PART_EMAIL`, `SEED_PASSWORD` | Contas da seed (proposta: `organizador.a@catraca.test`, `organizador.b@catraca.test`, `participante@catraca.test`; senha em `CATRACA_SEED_PASSWORD`) | Sup; README do projeto |
| `PROJECT` | Nome do projeto Compose do worktree (`catraca-<pasta>`) | [architecture.md §24](../architecture.md#24-infraestrutura-local) |

> [!NOTE]
> As credenciais são **de desenvolvimento** e ficam no README e no `.env.example`. O avaliador as lê de lá; os contratos nunca dependem de valores literais de senha ou chave.

---

## 2. PROC-ENV — Ambiente de avaliação

| Passo | Ação | Resultado esperado |
|---|---|---|
| 1 | `git clone <repo> eval-<F>-NNN && cd eval-<F>-NNN && git checkout <commit>` [EXISTENTE] | Worktree limpo no commit avaliado |
| 2 | `cp .env.example .env` e, se a porta 8080 estiver ocupada, definir `CATRACA_HTTP_PORT` [PLANEJADO] | — |
| 3 | `npm run up` [PLANEJADO] | Termina com código 0; `curl -s $BASE/api/actuator/health` ou rota de saúde documentada retorna `UP` |
| 4 | Conferir modo padrão: `npm run db:sql -- "select 1"` funciona e `docker compose -p $PROJECT exec api env | grep SPRING_PROFILES_ACTIVE` **não** contém `test` | Gateway com tempos oficiais |
| 5 | Ao final: `npm run down:clean` [PLANEJADO] | `docker ps -a --filter label=com.docker.compose.project=$PROJECT` vazio |

**Isolamento:** cada avaliação usa o próprio clone/worktree e o próprio projeto Compose. Cada item cria **eventos novos** (nome com sufixo `EVAL-<F>-NNN-<item>`), por isso itens não interferem entre si e a limpeza por item é opcional; a limpeza final é `down:clean`.

**Gates como evidência:** `npm run gates` [PLANEJADO] grava em `reports/` (JUnit XML, relatório Playwright, `concurrency/*.txt`, recorte de logs). O avaliador copia esses arquivos para a pasta de evidências da avaliação.

---

## 3. PROC-SESSION — Sessão HTTP de pessoa (cookie + CSRF)

Usado para exercitar rotas internas sem navegador. Rotas: [README §3.4](README.md#34-rotas); proteção CSRF: [security.md §6](../architecture/security.md).

```bash
# [EXISTENTE] curl; rotas [PLANEJADO F01]
login() {  # uso: login <jar> <email> <senha>
  curl -s -c "$1" -b "$1" "$BASE/api/auth/me" -o /dev/null            # obtém cookie XSRF-TOKEN
  XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' "$1")
  curl -s -c "$1" -b "$1" -H "X-XSRF-TOKEN: $XSRF" -H "Content-Type: application/json" \
       -d "{\"email\":\"$2\",\"password\":\"$3\"}" "$BASE/api/auth/login"
}
call() {   # uso: call <jar> <METODO> <rota> [json]
  XSRF=$(awk '$6=="XSRF-TOKEN"{print $7}' "$1")
  curl -s -w "\nHTTP %{http_code}\n" -c "$1" -b "$1" -X "$2" -H "X-XSRF-TOKEN: $XSRF" \
       -H "Content-Type: application/json" ${4:+-d "$4"} "$BASE$3"
}
```

Sessões padrão dos contratos: `orgA.jar` (Organizador A), `orgB.jar` (Organizador B), `part.jar` (participante da seed), `part2.jar` (participante cadastrado na avaliação), `anon.jar` (sem login).

---

## 4. PROC-EVENT — Evento de teste publicado

```bash
# cria e publica; imprime o id (rotas [PLANEJADO F02])
new_event() {  # uso: new_event <jar> <nome> <capacidade> <precoCents>
  STARTS=$(node -e 'console.log(new Date(Date.now()+30*864e5).toISOString())')
  ID=$(call "$1" POST /api/organizer/events \
     "{\"name\":\"$2\",\"startsAt\":\"$STARTS\",\"venue\":\"Local de teste\",\"capacity\":$3,\"priceCents\":$4}" \
     | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>console.log(JSON.parse(s.split("\nHTTP")[0]).id))')
  call "$1" POST "/api/organizer/events/$ID/publish" > /dev/null
  echo "$ID"
}
```

Antes de F02 (W0, W1) não há rota de evento: itens dessas waves usam PROC-FIXTURE.

---

## 5. PROC-FIXTURE — Dados por SQL (só em critérios individuais)

Fixture = dado inserido diretamente no banco para isolar a feature de outra que ainda não existe. **Aceita em critério individual, nunca como evidência de XAC** ([README §4.1](README.md#41-resultados-por-item)).

```sql
-- [PLANEJADO] via: npm run db:sql -- "<SQL>"   (nomes de colunas: data-model.md + DIV-P04-05/06)
-- ingresso confirmado de canal vitrine para o evento :ev e o participante da seed
INSERT INTO tickets (id, code, event_id, participant_id, channel, price_cents, status, checked_in, created_at, status_changed_at)
SELECT gen_random_uuid(), 'FIX' || substr(md5(random()::text),1,5), :ev, u.id, 'storefront', 10000, 'confirmed', false, now(), now()
FROM users u WHERE u.email = :part_email;
-- evento cancelado (fixture de F05/F07 antes de F06)
UPDATE events SET status = 'cancelled', cancelled_at = now() WHERE id = :ev;
```

Regra de registro: toda fixture usada entra no relatório (SQL exato e linhas afetadas).

---

## 6. PROC-CONC-OFFICIAL — Teste oficial de concorrência (R07)

Fonte: [P04] 7.32 e XAC-M-005. Responsável: [contrato F04](F04-partner-api/contract.md) (CT-F04-019); reexecutado na HML e, com o painel, por CT-F07-017.

```mermaid
flowchart LR
    A["Evento novo lotação 5 publicado"]:::seq --> B["30 POST simultâneos via API"]:::par --> C["Contar códigos HTTP"]:::chk --> D["Validar corpos 409 sold_out"]:::chk --> E["Consultar ingressos e ocupação"]:::chk --> F["Repetir em outro evento novo"]:::seq
    classDef seq fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef par fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef chk fill:#FFEDD5,stroke:#EA580C,color:#7C2D12
```

**Procedimento por rodada (R = 1 e R = 2):**

1. `EVENT_ID=$(new_event orgA.jar "CONC-R$R-EVAL-<id>" 5 10000)` — evento **novo** a cada rodada.
2. Registrar o `EVENT_ID` e o instante de início (`date -u +%FT%T.%3NZ`).
3. Disparar o comando oficial, salvando também os corpos:

```bash
# [EXISTENTE] comando oficial do [P04]; salvar a saída em conc-R$R-codes.txt
seq 30 | xargs -P 30 -I{} curl -s -o /dev/null \
  -w "%{http_code}\n" \
  -X POST "$API/api/partner/events/$EVENT_ID/purchases" \
  -H "X-Api-Key: $KEY" \
  -H "Content-Type: application/json" \
  -d '{"buyerEmail":"carga{}@example.com","cardNumber":"4000000000000001"}' \
  | sort | uniq -c
```

4. Salvar os corpos de cada resposta usando a forma aceita do passo 3b (abaixo), que mantém o disparo idêntico.
5. Validar que os 409 são `sold_out`: imediatamente após, enviar **uma** compra extra e conferir `409` com corpo `{"error":"sold_out"}`; e conferir no log `purchase.rejected` com `reason=sold_out` para o `EVENT_ID`: exatamente 25 ocorrências (`npm run logs` filtrado) [PLANEJADO].
6. Contar ingressos: `npm run db:sql -- "select status, count(*) from tickets where event_id='$EVENT_ID' group by status"`.
7. Aguardar com polling (a cada 500 ms, limite 10 s) até `GET /api/partner/events` mostrar `availableSeats = 0` para o evento e as 5 compras aceitas estarem `confirmed` (`GET /api/partner/tickets/{id}` para os 5 `ticketId` registrados pela variante do passo 3b abaixo).
8. Repetir de 1 a 7 com R = 2.

**3b — coleta dos `ticketId` sem alterar o disparo:** executar o comando oficial com `-o "out-{}.json"` no lugar de `-o /dev/null` (mesmos 30 processos, mesma barreira). A contagem de códigos continua vindo de `-w`. Essa é a forma aceita da rodada; o comando literal do passo 3 é a referência.

| Verificação por rodada | Esperado | Reprova se |
|---|---|---|
| Códigos HTTP | exatamente `5 202` e `25 409` | qualquer outra contagem; qualquer 5xx, 4xx diferente de 409, `000` (timeout) |
| Corpo dos 202 | `ticketId`, `code`, `status = "pending"` | campo ausente ou outro status |
| Corpo dos 409 | `{"error":"sold_out"}` (todos os 25 arquivos `out-*.json` com 409) | outro código |
| Ingressos no banco | 5 linhas para o evento; `pending + confirmed ≤ 5` | > 5 ingressos ou ingresso sem resposta 202 correspondente |
| Correspondência | cada `ticketId` dos 202 existe no banco e vice-versa | divergência |
| Após processamento (≤ 10 s) | 5 `confirmed`, `availableSeats = 0` | menos de 5 `confirmed` em 10 s; vagas ≠ 0 |
| Painel (quando F07 existir) | Confirmados 5, Vagas disponíveis 0 em até 10 s | divergência (item CT-F07-017) |

A aprovação exige **as duas rodadas** PASS. Uma rodada só não prova a estratégia.

**Evidências:** `conc-R1-codes.txt`, `conc-R2-codes.txt`, os 60 `out-*.json`, saída SQL de contagem, saída das consultas pós-processamento com horário.

### 6.1 Testes complementares de concorrência (não são cenários oficiais do brief)

| ID | Cenário | Contrato | Esperado |
|---|---|---|---|
| CONC-03 | 15 compras pela vitrine + 15 pela API simultâneas, lotação 5 | CT-F04-020 (XAC-M-006) | 5 aceitas no total; ocupadas = 5 |
| CONC-04 | 20 compras enquanto a lotação é reduzida de 10 para 5 | CT-F03-022 (XAC-F02-F03-007) | Em nenhuma amostra ocupadas > lotação |
| CONC-05 | 10 check-ins simultâneos do mesmo código | CT-F05-008 | 1 "Entrada liberada", 9 "Ingresso já utilizado" |
| CONC-06 | Cancelamento × worker × check-in | CT-F06-016 (XAC-M-007) | Nenhum ingresso ativo após o commit |
| CONC-08 | Recusas (`0002`) concorrentes com compras em evento quase lotado | CT-F03-007 (Comp) | Nunca ocupadas > lotação; vaga liberada reaproveitável |
| CONC-09 | Cancelamento concorrente com rajada de compras | CT-F06-015 (XAC-F03-F06-005) | Toda compra 202 termina `cancelled`/`refunded`; as posteriores 404 |
| CONC-10 | Cancelamento concorrente com edição de lotação/preço | CT-F06-017 (Comp) | Evento termina `cancelled`; nenhuma edição aplicada depois do commit |

Disparo simultâneo: `xargs -P` ou `Promise.all` em script Node; sempre com eventos novos.

---

## 7. PROC-TIME — Medição temporal (gateway e cancelamento)

Fonte: [P04] 7.33; [async-processing.md §3.4](../architecture/async-processing.md).

| Momento | Como registrar |
|---|---|
| `t_req` envio da compra | `date -u +%s.%3N` imediatamente antes do `curl` |
| `t_resp` resposta HTTP | `curl -w "%{time_total}"` somado a `t_req` |
| `created_at` criação do ingresso | `tickets.created_at` (SQL) |
| `due_at` resposta prevista do gateway | `payment_jobs.due_at` (SQL) |
| `status_changed_at` aplicação do resultado | `tickets.status_changed_at` (SQL) |
| `t_obs` observação do novo status pelo cliente | primeiro polling que viu o status final |
| `t_cancel` cancelamento | instante da resposta 200 do cancelamento e `events.cancelled_at` |

**Regras:**

- Polling a cada **250 ms** com **limite explícito**: 8 s para faixa rápida, 45 s para faixa lenta, 10 s para cancelamento. Estourar o limite = FAIL ("atraso além do contrato"), não espera indefinida.
- Nada de `sleep` como verificação: `sleep` só entre pollings.
- **Faixa do gateway** (decisão do gateway): `due_at − created_at` ∈ [2,000 s; 4,000 s] (rápida) ou [30,000 s; 40,000 s] (lenta).
- **Latência de aplicação** (worker): `status_changed_at − due_at` ∈ [0 s; 1,0 s] (polling de 500 ms + transação; margem documentada em async-processing §3.4).
- **Observação do cliente:** status ainda `pending` em toda observação com `t_obs − t_resp < 2,0 s` (rápida) ou `< 30,0 s` (lenta); status final observado até `t_resp + 5,0 s` (rápida; exigência do brief) ou `t_resp + 41,0 s` (lenta).
- **Resposta HTTP:** `t_resp − t_req < 1,0 s` em todas as compras (a resposta não aguarda o gateway).
- **Diferenciar atraso de falha:** status final errado = FAIL de comportamento; status certo fora da janela = FAIL temporal; ambiente sem resposta = BLOCKED com log.
- **Modo:** gates de desenvolvimento podem usar o perfil `test` (100–300 ms / 1–1,5 s). **Itens de contrato com tag `[tempo oficial]` exigem o modo padrão** (PROC-ENV passo 4).
- Pagamento lento + cancelamento: após **45 s** da compra o ingresso continua `cancelled` ([P04] 7.27). Cancelamento: nenhum `pending`/`confirmed` em até **10 s** de `t_cancel`.

**Evidência temporal:** tabela com os sete instantes por ingresso, mais a saída SQL que os comprova.
