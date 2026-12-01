# Diagnóstico da falha do GATE-13 na 1ª execução dos gates (intervenção diagnóstica, separada da execução oficial)

Execução oficial: `./scripts/gates.sh` em 43709e3, id 20261201t095734z-704ebe, saída 1, GATE-13 28/29.
Teste: `tests/e2e/specs/f07-dashboard.spec.ts:204` [CT-F07-017][XAC-M-008][R07], rodada 2.
Sintoma: depois das 30 compras simultâneas pela API de parceiros (feitas com `orgA.page.request`, que compartilha os cookies do navegador do organizador), `GET /api/auth/me` passa a responder 401 (nginx 10:03:41.026Z) e a página de gestão mostra o formulário "Entrar"; o `getByTestId('dashboard-metrics')` não aparece. Rodada 1 do mesmo teste passou (convergiu em 4419 ms). 5×202 e 25×409 foram observados nos logs do `api` nas duas rodadas.

Reprodução determinística no ambiente do avaliador (curl, produto em http://localhost:8080):
1. login do Organizador A (cookie JSESSIONID + XSRF) → `GET /api/auth/me` = 200
2. `GET /api/partner/events` com `X-Api-Key` válida **e o mesmo cookie JSESSIONID** → 200 com `Set-Cookie: JSESSIONID=<novo id>`
3. `GET /api/auth/me` com o cookie antigo → 401 (3/3 tentativas)
Controle: o mesmo passo 2 **sem** chave (401 unauthorized) não altera a sessão (me = 200, 3/3).

Causa provável (não comprovada no código): a cadeia de segurança de parceiros (`SecurityConfiguration.partnerChain`, STATELESS) aplica uma estratégia de sessão ao autenticar pela chave (troca do id da sessão HTTP existente, padrão de proteção contra fixação de sessão do Spring Security), invalidando o id antigo da sessão da pessoa. Com 30 respostas concorrentes, cada uma com um `Set-Cookie` diferente, o id que sobra no navegador pode já ter sido trocado → sessão perdida (corrida; por isso a rodada 1 passou e a CI de 43709e3 passou).
Classificação: defeito do produto (F01/F04, efeito colateral da API de parceiros sobre sessões de pessoas) que torna o GATE-13 não determinístico (teste instável). Impacto no uso real: baixo (clientes da API de parceiros não enviam cookie de sessão de navegador); impacto no harness: o comando oficial de gates pode falhar na `main`.
