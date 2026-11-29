# ADR-008 — Autenticação e autorização

| Campo | Valor |
|---|---|
| Identificador | ADR-008 |
| Data | 2026-11-28 |
| Status | **Accepted** — aceito pelo mantenedor em 2026-11-29 ([CHG-001](../changes/CHG-001-accept-adrs.md)) |
| Depende de | [ADR-002](ADR-002-technology-stack.md) |
| Relacionados | [ADR-009](ADR-009-module-integration.md), [ADR-012](ADR-012-local-infrastructure.md) |
| Detalhe (fonte de verdade) | [security.md](../architecture/security.md) |

## Contexto

Pessoas (visitante, participante, organizador) usam o navegador; parceiros usam a API com chave. R13 (indicada no Passo 02): autorização no backend; organizador A não acessa eventos de B; participantes e visitantes fora da área do organizador; participante só vê seus ingressos; parceiro consulta ingressos de qualquer canal.

## Problema

Escolher mecanismos proporcionais ao MVP e garantir isolamento por dono contra IDOR/BOLA.

## Direcionadores

ASR-009, ASR-011.

## Requisitos relacionados

R13; INV-011, INV-014; RNF-001..003; contrato `401 unauthorized`.

## Alternativas

Sessão de servidor com cookie; JWT (localStorage ou cookie); API Key. Comparação: [security.md §2](../architecture/security.md#2-alternativas-de-autenticação).

## Critérios

Logout efetivo, exposição a XSS, CSRF, complexidade, adequação ao canal.

## Decisão

- Pessoas: **sessão Spring Security** com cookie `HttpOnly`/`SameSite=Lax`, CSRF com `CookieCsrfTokenRepository`, BCrypt via `DelegatingPasswordEncoder`, troca de ID de sessão no login.
- Parceiros: **API Key** em cabeçalho (nome PENDENTE), hash SHA-256 em `partner_credentials`, cadeia de filtros própria, sem sessão e sem CSRF, 401 antes de tudo.
- Autorização em duas camadas: papel por rota + dono no `WHERE` (`findOwned`/`lockOwnedForUpdate`). Recurso alheio → **404** (proposta para OPEN-010).
- Organizadores criados por seed (suposição: sem auto-cadastro de organizador).
- Sem CORS (mesma origem via Nginx).

## Justificativa

Usa padrões prontos do Spring Security, com logout real e menor superfície de XSS; a chave é o mecanismo natural sistema a sistema.

## Consequências

- ➕ Simples, seguro por padrão, testável.
- ➖ Sessão em memória → uma instância do backend (ok no MVP); reinício desloga usuários.

## Riscos

Rota nova sem checagem de dono → teste AUTHZ-01 percorre todas as rotas do organizador; brief exigir 403 em vez de 404.

## Estratégia de validação

AUTHZ-01..03, API-01, SEC-01, LOG-01 ([testing-strategy.md §8](../architecture/testing-strategy.md#8-matriz-risco--teste)).

## Referências

Spring Security Reference; OWASP API Security Top 10 2023 (API1 BOLA).

## Condições para revisar

Múltiplas instâncias (sessão em JDBC/Redis); parceiro chamando do navegador (CORS); brief impor outro esquema de autenticação.
