# CHG-007 — F04: corrida no teste `listingMatchesStorefront` (CT-F04-002)

| Campo | Valor |
|---|---|
| Data (UTC) / autor (papel) | 2026-11-29 · agente de correção (diagnóstico dos gates), aprovado pelo mantenedor na conversa do projeto |
| Motivação | O GATE-06 reprovou em 2 de 3 execuções na máquina do mantenedor (`20261129t232741z-cc20c7`, `20261129t233249z-199ea2`) com `PartnerApiContractIT.listingMatchesStorefront`: um único evento aparecia com 9 vagas na API de parceiros e 10 na vitrine. O teste compara as vagas de **todos** os eventos do banco de teste em duas chamadas HTTP seguidas. Um ingresso `pending` criado pelo `PurchaseIT` (atraso simulado de 272 ms) era recusado pelo gateway entre as duas chamadas (log: `payment.result_applied ... outcome=declined` durante o `PartnerApiContractIT`), liberando a vaga só na segunda leitura. As duas rotas usam o mesmo `EventQueryService`: não há defeito de produto |
| Artefatos afetados | `backend/src/test/java/br/com/catraca/partnerapi/PartnerApiContractIT.java` (só o teste `listingMatchesStorefront`) |
| Mudança | Antes das duas leituras, o teste espera (até 10 s, o mesmo limite dos outros testes do gateway) que não haja nenhum pagamento agendado (`payment_jobs.state = 'scheduled'`) no banco de teste. Ingressos `pending` inseridos direto por fixtures, sem pagamento agendado, não mudam de estado e não precisam de espera. Os testes de integração rodam em sequência, então nenhum ingresso novo surge entre a espera e as leituras |
| Código de produção | inalterado |
| Critérios reduzidos | nenhum: a comparação continua cobrindo o conjunto completo de eventos e as vagas de cada um, como exige o CT-F04-002 |
| Reavaliação necessária | nenhuma do contrato da F04; o teste passa a ser determinístico |
| Aprovação necessária | mantenedor (revisão do PR desta correção) |
