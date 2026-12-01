# CHG-010 — FND: a cadeia de parceiros não pode trocar a sessão de uma pessoa (F-H21-01)

| Campo | Valor |
|---|---|
| Data (UTC) / autor (papel) | 2026-12-01 · responsável pelas correções do Passo 21.2 (papel implementador, fluxo de correção), sessão própria na máquina do mantenedor |
| Motivação | A validação do harness em clone limpo ([evaluation-001](../validation/harness/evaluation-001.md), F-H21-01) reprovou porque o GATE-13 falhou 28/29 na `main` `43709e3`: o CT-F07-017 perdeu a sessão do organizador. O avaliador reproduziu por curl: uma chamada a `/api/partner/**` com chave válida **e** o cookie `JSESSIONID` de uma pessoa responde com `Set-Cookie: JSESSIONID=<novo id>` e o id antigo passa a dar 401. Causa raiz (confirmada por teste de integração e pelo bytecode do Spring Security 7.1.3): `sessionManagement(s -> s.sessionCreationPolicy(STATELESS))` na cadeia de parceiros liga o `SessionManagementFilter`; com o parceiro autenticado pela chave e uma sessão HTTP existente, a estratégia padrão contra fixação de sessão (`ChangeSessionIdAuthenticationStrategy`) chama `changeSessionId()` nessa sessão. Isso contraria a FND spec §23 ("cadeia 1 `/api/partner/**` … sem sessão") e o [ADR-008](../adrs/ADR-008-security.md) ("cadeia de filtros própria, sem sessão") |
| Artefatos afetados e versões | `backend/src/main/java/br/com/catraca/identity/web/SecurityConfiguration.java` (classe fechada na FND: só a cadeia 1, uma linha `sessionFixation(none)` e o javadoc); teste novo `backend/src/test/java/br/com/catraca/identity/PartnerChainSessionIT.java`. Spec, plano, contrato, PRD e ADRs **inalterados** (a correção alinha o código ao que eles já dizem) |
| Requisitos relacionados | ADR-008; FND spec §23 (segurança, rotas); R07/XAC-M-008 via CT-F07-017; CT-F01-002 (troca do id no **login**, cadeia 2 — inalterada) |
| Features afetadas (Provides/Consumes) | FND (dona da `SecurityConfiguration`); F01 (`PartnerKeyFilter`, `PartnerAuthenticator`: sem mudança); F04 (consumidora da cadeia 1: sem mudança de contrato); F07 (CT-F07-017 deixa de depender de corrida) |
| Compatibilidade | aditiva no comportamento visível: respostas de parceiro deixam de emitir `Set-Cookie: JSESSIONID` quando o pedido traz cookie de sessão; status, corpos e cabeçalhos do contrato fixo da F04 iguais |
| Alterações nos critérios e itens de contrato | nenhuma; nenhum item criado, alterado ou retirado |
| Alterações nos testes | +1 IT com 3 casos (`[F-H21-01]`): chamada única com chave + cookie mantém o id e `/api/auth/me` = 200 (também pelo id original em outro cliente); 30 chamadas simultâneas idem; só cookie, sem chave = 401 literal sem mexer na sessão. Nenhum teste existente alterado, desabilitado ou enfraquecido; o CT-F07-017 fica como está |
| Impacto em waves | nenhum; contratos compartilhados continuam com a mesma interface (mudança de configuração, não de API) |
| Reavaliação necessária | nova avaliação independente da FND no candidato (todos os itens, conforme o fluxo de correção), com atenção à cadeia de parceiros; reexecução pontual recomendada de CT-F01-002, CT-F01-007, itens de autenticação da F04 e CT-F07-017 (repetido); depois, nova execução do Passo 21 em clone limpo (`docs/validation/harness/evaluation-002.md`). Relatórios anteriores de F01, F04 e F07 continuam válidos: seus contratos e comportamentos não mudaram |
| Aprovação necessária | mantenedor humano (mudança em classe fechada da FND, comportamento de segurança) — revisão do PR desta correção |
| Aprovação registrada | pendente (PR da branch `fix/FND-partner-session`) |

## Alternativas consideradas

| Alternativa | Por que não |
|---|---|
| Isolar o teste E2E (contexto de requisição sem cookies) | Esconde o defeito: a cadeia "sem sessão" continuaria invalidando sessões de pessoas; mudaria o CT-F07-017 para acomodar o produto |
| Remover `sessionCreationPolicy(STATELESS)` | Voltaria a ler/gravar o contexto de segurança na sessão HTTP na cadeia de parceiros (o padrão é `HttpSessionSecurityContextRepository`), o oposto do "sem sessão" |
| Envolver o pedido no `PartnerKeyFilter` para esconder a sessão | Contorno frágil no filtro da F01 para um problema de configuração da cadeia |
