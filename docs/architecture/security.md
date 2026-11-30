# Catraca — Arquitetura de segurança

> Autenticação de participantes, organizadores e parceiros; autorização no backend com isolamento por dono (R13); proteção contra IDOR/BOLA, CSRF e XSS; tratamento de dados sensíveis; matriz de autorização e threat model simplificado. Decisão: [ADR-008](../adrs/ADR-008-security.md). Ponto de entrada: [architecture.md](../architecture.md).

> [!NOTE]
> **Documento de planejamento (Passo 02), mantido como histórico.** A implementação verificada na `main` (2026-11-30) está em [as-built.md](as-built.md) (§16), com a matriz de acesso implementada.

> **Legenda de cores:** 🟦 Entrada · 🟩 Domínio · 🟧 Assíncrono · 🟪 Dados · 🟨 Externo · 🟥 Risco · ⬜ Infraestrutura

---

## 1. Fronteiras de confiança

```mermaid
flowchart LR
    subgraph INTERNET["Não confiável"]
        B["Navegador"]:::entrada
        P["Sistema do parceiro"]:::ext
    end
    subgraph EDGE["Borda"]
        N["Nginx<br/>mesma origem, proxy /api"]:::infra
    end
    subgraph APP["Backend (confiável)"]
        F1["Cadeia de filtros 1: /api/partner/**<br/>chave de API, sem sessão, sem CSRF"]:::risco
        F2["Cadeia de filtros 2: /api/**<br/>sessão por cookie + CSRF"]:::risco
        AZ["Autorização no serviço<br/>dono do recurso"]:::proc
    end
    DB[("PostgreSQL<br/>rede interna do Compose")]:::dados

    B --> N
    P --> N
    N --> F1
    N --> F2
    F1 --> AZ
    F2 --> AZ
    AZ --> DB

    classDef entrada fill:#DBEAFE,stroke:#2563EB,color:#1E3A8A
    classDef proc fill:#DCFCE7,stroke:#16A34A,color:#14532D
    classDef dados fill:#F3E8FF,stroke:#9333EA,color:#581C87
    classDef ext fill:#FEF9C3,stroke:#CA8A04,color:#713F12
    classDef risco fill:#FEE2E2,stroke:#DC2626,color:#7F1D1D
    classDef infra fill:#F3F4F6,stroke:#6B7280,color:#1F2937
```

O banco não publica porta no modo do avaliador (só na rede interna), exceto se o desenvolvedor ativar explicitamente uma porta de depuração.

---

## 2. Alternativas de autenticação

| Critério | 🟩 Sessão de servidor + cookie `HttpOnly` | JWT em `localStorage` | JWT em cookie | API Key |
|---|---|---|---|---|
| Logout real | ✅ invalida a sessão | ❌ token vale até expirar (precisa denylist) | ❌ idem | n/a |
| Exposição a XSS | Cookie inacessível ao JS | 🟥 token legível por script | Cookie `HttpOnly` | n/a |
| CSRF | Precisa de token CSRF (Spring pronto) | Não se aplica | Precisa | Não se aplica (sem cookie) |
| Complexidade | Baixa (padrão do Spring Security) | Média (assinatura, rotação, refresh) | Média | Baixa |
| Escala horizontal | Sessão em memória prende a 1 instância (ok no MVP) | Stateless | Stateless | Stateless |
| Adequado a | Usuários no navegador | SPA + APIs de terceiros | — | Sistema a sistema |

**Decisão:** **sessão de servidor com cookie** para pessoas (participante e organizador) e **API Key** para parceiros. JWT não traz benefício num monólito de mesma origem e piora logout e exposição a XSS.

---

## 3. Autenticação

| Tema | Decisão |
|---|---|
| Cadastro de participante | `POST /api/auth/register` (rota interna proposta): nome, e-mail, senha. Cria `users(role='participant')` e já autentica. Campos e regras de senha exatos: **PENDENTE (brief)** |
| Login | `POST /api/auth/login` com e-mail e senha; Spring Security cria sessão; **ID de sessão é trocado** no login (proteção contra fixação de sessão, padrão do Spring) |
| Organizadores | Autenticam-se pelo mesmo login. **Não há auto-cadastro de organizador**: são criados pela seed. *Suposição*: o texto do Passo 02 lista "Cadastro de participantes" e "Autenticação de organizadores", sem cadastro de organizador. Confirmar no brief |
| Logout | `POST /api/auth/logout`: invalida a sessão e apaga o cookie |
| Senhas | `DelegatingPasswordEncoder` (BCrypt padrão, custo ≥ 10). Nunca logadas, nunca retornadas |
| Sessão | Em memória do backend; cookie `HttpOnly`, `SameSite=Lax`, `Secure` quando servido por HTTPS; expiração por inatividade 30 min (proposta) |
| Parceiros | Cabeçalho com a chave (**nome do cabeçalho e formato: PENDENTE (brief)**); comparação do SHA-256 com `partner_credentials.key_hash`; chave ausente/inválida/inativa → **401 `unauthorized`** antes de qualquer outra validação |
| Credenciais de desenvolvimento | Só em `.env.example` e na seed, marcadas como de desenvolvimento; nenhuma credencial real; `.env` no `.gitignore` |

---

## 4. Autorização

### 4.1 Princípios

1. **Toda** autorização acontece no backend. Esconder um botão no frontend é conveniência, não proteção (R13).
2. **Duas camadas:** (a) **por rota/papel** na configuração do Spring Security (`/api/organizer/** → ROLE_ORGANIZER`, `/api/me/** → ROLE_PARTICIPANT`, `/api/partner/** → parceiro`); (b) **por dono** dentro do serviço de aplicação.
3. **Dono no `WHERE`:** consultas do organizador incluem `organizer_id = :actorId` (ex.: `findOwnedEvent(eventId, actorId)`). Recurso de outro dono é **indistinguível de inexistente** → 404. Proposta para OPEN-010; o brief pode exigir 403.
4. **Fonte do ator:** `identity.api.CurrentActor` (id, papel) obtido da sessão; **nunca** de parâmetro da requisição.
5. **IDs não enumeráveis** (UUID) reduzem, mas **não substituem**, a checagem de dono.

### 4.2 Matriz de autorização

Legenda: ✅ permitido · 🔒 só sobre recursos próprios · ❌ negado (401 sem sessão, 403 papel errado, 404 recurso de outro dono)

| Operação | Visitante | Participante | Organizador | Parceiro |
|---|---|---|---|---|
| Ver vitrine e detalhe de evento publicado | ✅ | ✅ | ✅ | — |
| Cadastrar-se | ✅ | — | — | — |
| Login / logout | ✅ / — | ✅ | ✅ | — |
| Comprar pela vitrine | ❌ (precisa de conta; OPEN-001) | ✅ | ❌ (proposta: área separada) | — |
| Ver "Meus ingressos" | ❌ | 🔒 `participant_id = ator` | ❌ | — |
| Criar evento | ❌ | ❌ | ✅ (dono = ator) | ❌ |
| Listar / ver / editar / publicar / alterar lotação ou preço | ❌ | ❌ | 🔒 `organizer_id = ator` | ❌ |
| Cancelar evento | ❌ | ❌ | 🔒 | ❌ |
| Check-in | ❌ | ❌ | 🔒 evento do ator (OPEN-003) | ❌ |
| Painel do evento | ❌ | ❌ | 🔒 | ❌ |
| `GET /api/partner/events` | ❌ 401 | ❌ 401 | ❌ 401 | ✅ eventos publicados |
| `POST /api/partner/events/{eventId}/purchases` | ❌ 401 | ❌ 401 | ❌ 401 | ✅ |
| `GET /api/partner/tickets/{ticketId}` | ❌ 401 | ❌ 401 | ❌ 401 | ✅ **ingressos de qualquer canal** (conforme o texto do Passo 02; não restringir) |

### 4.3 IDOR / BOLA na URL de gestão

A página de gestão tem URL própria (ex.: `/organizer/events/{eventId}`). O ataque típico é o Organizador B colar o `eventId` do Organizador A. Defesa:

```text
GET /api/organizer/events/{eventId}
    actor = CurrentActor.require(ORGANIZER)                 # 401/403
    ev = events.findOwned(eventId, actor.id)                # WHERE id=? AND organizer_id=?
    se vazio -> 404                                          # igual a inexistente
```

A mesma função `findOwned`/`lockOwnedForUpdate` é usada por **todas** as operações do organizador (editar, publicar, lotação, preço, cancelar, check-in, painel). O teste AUTHZ-01 percorre todas as rotas do organizador com o usuário B ([testing-strategy.md](testing-strategy.md#8-matriz-risco--teste)).

---

## 5. Validação de entrada e erros

- Bean Validation (`jakarta.validation`) nos DTOs; regras de domínio (data no passado, lotação ≥ ocupadas) nos serviços.
- Formato de erro **interno** (vitrine/organizador): proposto `{ "error": "<codigo>", "message": "<texto>" }`. Formato da API de parceiros: **o do brief (PENDENTE)**; não reutilizar o interno se divergir.
- `@RestControllerAdvice` por cadeia: nenhuma stack trace ou mensagem do banco chega ao cliente; 500 retorna mensagem genérica + `requestId`.

## 6. CSRF, XSS e CORS

| Ameaça | Mitigação |
|---|---|
| CSRF nas rotas com cookie | `CookieCsrfTokenRepository` do Spring Security (cookie `XSRF-TOKEN` lido pelo SPA e enviado em `X-XSRF-TOKEN`) + `SameSite=Lax` |
| CSRF na API de parceiros | Desativado em `/api/partner/**` (sem cookie, autenticação por cabeçalho) |
| XSS | React escapa por padrão; proibido `dangerouslySetInnerHTML`; cabeçalho `Content-Security-Policy: default-src 'self'` no Nginx |
| CORS | **Desnecessário**: SPA e API na mesma origem via Nginx. Nenhuma política CORS aberta. Se um parceiro chamar do navegador (não previsto), reavaliar |

## 7. Threat model simplificado (STRIDE resumido)

| Ativo | Ameaça | Fronteira | Mitigação | Teste |
|---|---|---|---|---|
| Eventos de um organizador | 🟥 IDOR/BOLA: B lê/altera evento de A | Navegador → backend | Dono no `WHERE`, 404 | AUTHZ-01 |
| Área do organizador | Participante/visitante acessa | Navegador → backend | Regra por papel na cadeia de filtros | AUTHZ-02 |
| Ingressos de participante | Participante B vê ingressos de A | Navegador → backend | `participant_id = ator` | AUTHZ-03 |
| API de parceiros | Chamada sem chave / chave adivinhada | Internet → backend | Chave de alta entropia, hash, 401 | API-01 |
| Lotação | Overbooking por concorrência | — | [concurrency.md](concurrency.md) | CONC-01..04 |
| Sessão | Roubo via XSS, fixação | Navegador | `HttpOnly`, troca de ID no login, CSP | SEC-01 |
| Senhas | Vazamento do banco | Dados | BCrypt | revisão |
| Dados de cartão | Persistência/log do número | Backend | Só `last4`; filtro de log | LOG-01 |
| Receita | Manipulação por resposta tardia | Worker | Transição condicional | ASYNC-04 |
| Disponibilidade | Rajada de compras | Internet | Fora do escopo do MVP (sem rate limit); registrar como risco | — |

## 8. Dados sensíveis e logs

**Nunca** aparecem em log, resposta de erro ou banco (salvo indicado):

| Dado | Regra |
|---|---|
| Senhas | Nunca logadas; banco só com hash |
| Número completo do cartão | Nunca persistido nem logado; só `last4` |
| Chave de parceiro | Nunca logada; banco só com SHA-256; log usa `partnerId` |
| ID de sessão, token CSRF | Nunca logados |
| E-mail e nome | Não logados em eventos de rotina; usar `userId` |

Implementação proposta: DTOs com `toString()` que mascara; teste LOG-01 procura padrões de cartão e de chave nos logs dos gates.

## 9. Referências

Não acessadas em tempo real nesta sessão.

- Spring Security Reference — *Session Management*, *CSRF* (SPA com `CookieCsrfTokenRepository`), *Password Storage* (`DelegatingPasswordEncoder`). https://docs.spring.io/spring-security/reference/
- OWASP API Security Top 10 (2023) — *API1: Broken Object Level Authorization*. https://owasp.org/API-Security/
- OWASP Cheat Sheet Series — *Session Management*, *CSRF Prevention*, *Logging*. https://cheatsheetseries.owasp.org/
