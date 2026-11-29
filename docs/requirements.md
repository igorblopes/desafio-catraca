# Catraca — Documento de Engenharia de Requisitos (Passo 01)

> [!WARNING]
> **Documento PARCIAL.** O brief original *"Catraca: do brief ao produto em modo agente"* **não estava disponível** na pasta do projeto nem na biblioteca do projeto quando este documento foi produzido.
> Por decisão do responsável (Igor), o documento foi criado mesmo assim, usando **apenas** as informações contidas na mensagem de instrução do Passo 01. Tudo o que depende do texto do brief está marcado como **PENDENTE (brief indisponível)**. Nenhum conteúdo do brief foi reconstruído por suposição.

---

## 1. Identificação e versionamento do documento

| Campo | Valor |
|---|---|
| Projeto | Catraca |
| Documento | `docs/requirements.md` |
| Etapa | Passo 01 — Análise do brief e engenharia de requisitos |
| Versão | 0.1.0-parcial |
| Data | 2026-11-28 |
| Autor | Agente de engenharia de requisitos (Claude), a pedido de Igor |
| Status | **PARCIALMENTE CONCLUÍDO** |
| Fonte primária esperada | Brief *"Catraca: do brief ao produto em modo agente"* — **AUSENTE** |
| Fonte efetivamente usada | Mensagem de instrução do Passo 01 (doravante **[P01]**) |
| Próxima revisão | Versão 1.0.0, quando o brief for adicionado ao repositório |

### 1.1 Convenções de classificação

| Classificação | Significado neste documento |
|---|---|
| **Explícita** | Determinada diretamente pelo brief. *Nesta versão nenhuma informação pode ser marcada assim, pois o brief não foi lido.* |
| **Indicada [P01]** | Citada na mensagem do Passo 01 como conteúdo do brief, mas **ainda não confirmada** no texto original. Deve ser promovida a *Explícita* ou corrigida na v1.0. |
| **Derivada** | Consequência lógica de informação Indicada/Explícita. Sempre traz justificativa e referência. |
| **Proposta** | Recomendação do agente que depende de aprovação. |
| **Em aberto** | Questão que exige decisão futura (ver seção 21). |
| **PENDENTE** | Conteúdo que só pode ser escrito com o brief em mãos. |

### 1.2 Histórico

| Versão | Data | Mudança |
|---|---|---|
| 0.1.0-parcial | 2026-11-28 | Estrutura completa de 24 seções; conteúdo restrito ao [P01]; lacunas marcadas como PENDENTE. |

---

## 2. Resumo executivo

O Catraca é uma plataforma de venda de ingressos para pequenos eventos (shows, workshops, meetups) **[P01]**. Uma tentativa anterior falhou porque as funcionalidades funcionavam isoladamente mas ficavam inconsistentes quando integradas: venda acima da lotação, check-in em evento cancelado, ingressos estornados contados como receita e falta de validação independente **[P01]**.

O produto será reconstruído do zero com Spec-Driven Development, Harness Engineering, desenvolvimento paralelo por agentes e avaliação independente **[P01]**. O foco central é que as **regras de negócio continuem válidas quando funcionalidades interagem**.

**Estado deste documento:** a estrutura, os atores, os estados, os invariantes candidatos, as interações, os cenários de exceção e os requisitos de engenharia foram catalogados a partir do [P01]. Ficam **PENDENTES** até o brief ser disponibilizado: o texto das regras R01–R13, o contrato fixo da API de parceiros, o contrato do gateway simulado, os critérios de aceite oficiais, os 18 passos do fluxo do avaliador, as mensagens/códigos de erro literais e as seções Tecnologias e restrições, Fora de escopo, Entregável e Dicas finais.

---

## 3. Contexto e objetivos do produto

### 3.1 Problema de negócio — Indicada [P01]

Organizadores de pequenos eventos precisam vender ingressos, controlar a lotação e a entrada, e acompanhar a receita. A versão anterior violava regras quando as funcionalidades se combinavam:

| # | Falha anterior [P01] | Regra/invariante afetado (ver seção 13) |
|---|---|---|
| F1 | Venda de ingressos acima da lotação | INV-001, INV-002 |
| F2 | Check-in permitido em evento cancelado | INV-009 |
| F3 | Ingressos estornados contabilizados como receita | INV-012 |
| F4 | Ausência de validação independente | RE-017, RE-018 |

### 3.2 Objetivo do produto

- **Indicada [P01]:** vender ingressos de pequenos eventos garantindo a integridade das regras de negócio de ponta a ponta.
- **PENDENTE:** texto da seção *Objetivo* do brief.

### 3.3 Proposta de valor — Derivada

Confiabilidade das regras (lotação, cancelamento, receita, entrada) mesmo sob concorrência e integração entre canais (vitrine e API de parceiros). *Justificativa:* é o oposto direto das falhas F1–F3 [P01].

### 3.4 Principais fluxos de negócio — Derivada [P01]

Áreas funcionais citadas no [P01] (Etapa 6.4): identidade, eventos, vitrine, compras, pagamentos, ingressos, API de parceiros, check-in, cancelamento e painel.

```mermaid
flowchart LR
    classDef org fill:#dbeafe,stroke:#1d4ed8,color:#1e3a8a
    classDef buy fill:#dcfce7,stroke:#15803d,color:#14532d
    classDef ext fill:#fef3c7,stroke:#b45309,color:#78350f
    classDef ops fill:#fce7f3,stroke:#be185d,color:#831843

    O[Organizador cria evento<br/>Rascunho]:::org --> P[Publica evento]:::org
    P --> V[Vitrine]:::buy
    P --> API[API de parceiros]:::ext
    V --> C[Compra]:::buy
    API --> C
    C --> G[Gateway simulado<br/>assíncrono]:::ext
    G --> T[Ingresso<br/>pending → confirmed / declined]:::buy
    T --> CI[Check-in]:::ops
    T --> D[Painel / Receita]:::ops
    P --> X[Cancelamento do evento]:::org
    X --> T2[Ingressos → cancelled / refunded<br/>em até 10 s]:::ops
```

### 3.5 Limites do sistema — Derivada

- **Dentro:** gestão de eventos, vitrine, compra, ingressos, check-in, cancelamento, painel e API de parceiros.
- **Fora (sistema externo):** gateway de pagamento **simulado** [P01]. Se o simulador faz parte da entrega ou é fornecido pronto está em OPEN-004.

### 3.6 Resultados esperados

- **Indicada [P01]:** nenhuma das falhas F1–F4 se repete; entrega na branch `main` de repositório público, com evidências de paralelismo e avaliação independente (seção 11).
- **PENDENTE:** seção *Entregável* do brief.

---

## 4. Escopo e fora de escopo

| Item | Situação |
|---|---|
| Escopo funcional (áreas da seção 3.4) | Indicada [P01] |
| Lista literal do escopo do brief | **PENDENTE** |
| Seção *Fora de escopo* do brief | **PENDENTE** |
| Seção *Tecnologias e restrições* | **PENDENTE** |

> [!NOTE]
> Este documento **não adiciona** funcionalidades além das citadas no [P01]. Qualquer item fora dessa lista deve ser tratado como fora de escopo até a leitura do brief.

---

## 5. Glossário e linguagem ubíqua

Termos listados no [P01]. As definições abaixo usam somente o que o [P01] afirma; o restante fica PENDENTE para usar a linguagem literal do brief.

| Termo | Definição nesta versão | Classificação |
|---|---|---|
| Evento | Show, workshop ou meetup oferecido no Catraca; ciclo de vida Rascunho → Publicado → Cancelado; possui lotação e preço. | Indicada [P01] |
| Organizador | Usuário que cria e gerencia seus próprios eventos; não acessa eventos de outros organizadores. | Indicada [P01] |
| Participante | Usuário que compra ingressos e os possui; isolado de outros participantes. | Indicada [P01] (isolamento: Etapa 6.2) |
| Visitante | Pessoa não autenticada que navega pela vitrine. | Derivada (nome do ator [P01]; permissões PENDENTE) |
| Parceiro | Sistema/empresa externa que compra ingressos pela API de parceiros autenticando-se com chave. | Indicada [P01] |
| Compra | Ato de adquirir ingresso(s) por um canal (vitrine ou API); preserva o preço histórico. | Indicada [P01] |
| Ingresso | Direito de entrada em um evento; status `pending`, `confirmed`, `declined`, `cancelled`, `refunded`; check-in é atributo separado. | Indicada [P01] |
| Lotação | Número máximo de vagas de um evento; pode ser alterada, mas há reduções inválidas. | Indicada [P01] |
| Vaga ocupada | Vaga consumida por ingresso `pending` ou `confirmed`. | Indicada [P01] |
| Vaga disponível | Lotação − vagas ocupadas; é zero para evento cancelado. | Indicada [P01] |
| Gateway de pagamento | Serviço **simulado** e assíncrono que aprova ou recusa pagamentos conforme o final do cartão. | Indicada [P01]; detalhes PENDENTE |
| Check-in | Liberação da entrada a partir de um ingresso; só uma vez por ingresso. | Indicada [P01] |
| Cancelamento | Do **evento**: estado terminal que leva os ingressos a `cancelled`/`refunded` em até 10 s. | Indicada [P01] |
| Estorno | Devolução do pagamento de um ingresso confirmado; status `refunded`; não conta como receita. | Indicada [P01] (critério exato de `cancelled` × `refunded`: OPEN-008) |
| Receita | Soma considerando **exclusivamente** ingressos `confirmed`, pelo preço histórico. | Indicada [P01] |

---

## 6. Atores e responsabilidades

### 6.1 Atores de negócio

| ID | Ator | Responsabilidades | Funcionalidades acessíveis | Restrições | Relacionamentos |
|---|---|---|---|---|---|
| ACT-01 | Visitante | Navegar pela vitrine | Vitrine (leitura) | Não compra sem identificação (Derivada; OPEN-001) | Torna-se Participante ao se identificar |
| ACT-02 | Participante | Comprar e possuir ingressos | Vitrine, compra, seus ingressos | Vê apenas os próprios ingressos [P01] | Compra ingressos de eventos de Organizadores |
| ACT-03 | Organizador | Criar, editar, publicar e cancelar eventos; fazer check-in; ver painel | Eventos, check-in, painel | Acessa apenas os próprios eventos [P01] | Dono de Eventos |
| ACT-04 | Parceiro | Comprar ingressos via API | API de parceiros | Autentica-se por chave; precedência de validações PENDENTE | Compra em nome de quem? (OPEN-005) |

### 6.2 Sistemas externos

| ID | Sistema | Papel | Observação |
|---|---|---|---|
| EXT-01 | Gateway de pagamento simulado | Aprova/recusa pagamentos de forma assíncrona | Contrato comportamental PENDENTE (seção 15.2) |

> [!NOTE]
> Quem executa o check-in (Organizador, operador de portaria ou outro) não está definido no [P01]. A atribuição ao Organizador é **Proposta** e está registrada em OPEN-003.

---

## 7. Matriz de permissões

Legenda: ✅ permitido · ❌ proibido · 🔒 só sobre recursos próprios · ❓ PENDENTE/Em aberto

| Ação | Visitante | Participante | Organizador | Parceiro |
|---|---|---|---|---|
| Ver eventos publicados na vitrine | ✅ (Derivada) | ✅ | ❓ | ❓ (OPEN-005) |
| Ver evento em Rascunho | ❌ | ❌ | 🔒 | ❌ |
| Criar evento | ❌ | ❌ | ✅ | ❌ |
| Editar / publicar evento | ❌ | ❌ | 🔒 (não se cancelado) | ❌ |
| Cancelar evento | ❌ | ❌ | 🔒 | ❌ |
| Comprar ingresso | ❓ (OPEN-001) | ✅ | ❓ | ✅ via API |
| Ver ingressos | ❌ | 🔒 | 🔒 (dos seus eventos) | ❓ |
| Realizar check-in | ❌ | ❌ | 🔒 (Proposta, OPEN-003) | ❓ |
| Ver painel / receita | ❌ | ❌ | 🔒 | ❌ |

**Isolamento (Indicado [P01]):**

- Organizador A **não** pode ler, editar, publicar, cancelar, fazer check-in nem ver painel de eventos do Organizador B (INV-011).
- Participante A **não** pode ver nem usar ingressos do Participante B (INV-014).
- A resposta esperada a um acesso indevido (ex.: não encontrado × proibido) é **PENDENTE** (OPEN-010).

---

## 8. Regras de negócio

> Texto literal do [brief](brief.md), copiado em 2026-11-29 (CHG-002). Antes disso esta seção estava pendente. Em caso de diferença, vale o brief.

### R01

Um evento tem nome, data e hora de início, local, lotação (inteiro, mínimo 1) e preço (em reais, maior que zero). A data de início precisa estar no futuro, ao criar e ao editar.

### R02

Todo evento nasce como rascunho. Só evento publicado e não cancelado aparece na vitrine e na listagem da API de parceiros e aceita compras.

### R03

A lotação nunca pode ficar menor que as vagas ocupadas (R05). Mudança de preço vale só para as compras feitas depois dela.

### R04

Cada evento tem uma página de gestão com endereço (URL) próprio, onde o organizador edita, publica, cancela, faz o check-in e vê o painel.

### R05

Vagas ocupadas são os ingressos pendentes mais os confirmados. Vagas disponíveis são a lotação menos as vagas ocupadas; em evento cancelado, são zero.

### R06

Cada compra é de um ingresso, feita pelo participante na vitrine ou pelo parceiro na API. A compra nasce pendente, já ocupa vaga e é respondida sem esperar o gateway.

### R07

Sem vaga disponível, a compra é recusada: a vitrine exibe `Ingressos esgotados` (no lugar da compra ou como resposta à tentativa) e a API responde `sold_out`. As vagas ocupadas nunca passam da lotação, nem com compras simultâneas.

### R08

Quando o gateway aprova, o ingresso fica confirmado. Quando recusa, fica recusado e a vaga é liberada.

### R09

Cada ingresso tem um código único, usado no check-in. Em "Meus ingressos", o participante vê o evento, o status e o código de cada ingresso que comprou.

### R10

Na página de gestão do evento, o organizador informa o código de um ingresso. A primeira situação verdadeira da lista abaixo, seguindo a ordem, define a mensagem exibida. Em evento cancelado, a mensagem `Evento cancelado` pode aparecer no lugar do campo de check-in; se o campo continuar disponível, vale a lista.
1. O código não existe ou é de outro evento: `Ingresso inválido para este evento`
2. O evento está cancelado: `Evento cancelado`
3. O ingresso não está confirmado: `Ingresso não confirmado`
4. O ingresso já passou pelo check-in: `Ingresso já utilizado`
5. Nenhuma das anteriores: `Entrada liberada`

### R11

O organizador pode cancelar um evento publicado, e o cancelamento é irreversível: o evento sai da vitrine e da API, não vende mais e não pode ser editado nem republicado. Em até 10 segundos, os ingressos confirmados passam a estornados e os pendentes a cancelados. Resposta do gateway que chegue depois não muda o status de nenhum deles.

### R12

A página de gestão mostra o painel do evento, contando as vendas da vitrine e da API com as definições abaixo.
* Confirmados: ingressos confirmados, inclusive os que já passaram pelo check-in
* Pendentes: ingressos pendentes
* Check-ins: ingressos confirmados que já passaram pelo check-in
* Vagas disponíveis: conforme R05
* Receita: soma do valor pago pelos ingressos confirmados, com o preço vigente no momento de cada compra
* Estornados: ingressos estornados

### R13

Na área de organizador, cada organizador só vê e opera os próprios eventos, inclusive quando acessa diretamente o endereço da página de gestão de um evento de outro organizador. Participante e visitante não acessam a área de organizador.

---

## 9. Requisitos funcionais

Os requisitos abaixo foram **derivados** dos comportamentos citados no [P01]. A coluna *Origem* aponta para a etapa do [P01]; a regra R-xx correspondente é PENDENTE. Organização por área funcional, sem definir a divisão em features.

### 9.1 Identidade

| ID | Nome | Descrição | Ator | Origem | Pré-condições | Resultado esperado | Classificação |
|---|---|---|---|---|---|---|---|
| RF-001 | Identificar usuários | O sistema distingue Visitante, Participante e Organizador. | Todos | [P01] 6.2 | — | Cada requisição é associada a um ator ou ao Visitante | Derivada (atores listados) |
| RF-002 | Autenticar parceiro por chave | Requisições à API de parceiros exigem chave válida. | Parceiro | [P01] 6.10/6.12 | — | Chave ausente/inválida é rejeitada (código PENDENTE) | Indicada [P01] |

### 9.2 Eventos

| ID | Nome | Descrição | Ator | Origem | Pré-condições | Resultado esperado | Classificação |
|---|---|---|---|---|---|---|---|
| RF-003 | Criar evento em Rascunho | Organizador cria evento com dados válidos. | Organizador | [P01] 6.9/6.12 | Autenticado | Evento em Rascunho pertencente ao criador | Derivada |
| RF-004 | Validar dados do evento | Dados inválidos e data de início no passado são rejeitados. | Organizador | [P01] 6.12 | — | Nada é criado/alterado | Indicada [P01] (campos e mensagens PENDENTE) |
| RF-005 | Editar evento | Organizador edita seus eventos não cancelados. | Organizador | [P01] 6.8/6.11 | Dono; não cancelado | Alterações persistidas | Indicada [P01] |
| RF-006 | Alterar lotação | Organizador altera a lotação, rejeitando reduções inválidas. | Organizador | [P01] 6.11/6.12 | Dono; não cancelado | Lotação nova ≥ vagas ocupadas (Derivada de INV-001) | Indicada [P01] |
| RF-007 | Alterar preço | Organizador altera o preço sem afetar compras anteriores. | Organizador | [P01] 6.8/6.11 | Dono; não cancelado | Compras antigas mantêm o preço histórico | Indicada [P01] |
| RF-008 | Publicar evento | Organizador publica evento em Rascunho. | Organizador | [P01] 6.9 | Dono; Rascunho | Evento visível na vitrine e na API | Derivada |
| RF-009 | Isolar eventos por organizador | Operações sobre eventos de outro organizador são negadas. | Organizador | [P01] 6.2/6.8 | — | Acesso negado, sem efeito | Indicada [P01] |

### 9.3 Vitrine

| ID | Nome | Descrição | Ator | Origem | Pré-condições | Resultado esperado | Classificação |
|---|---|---|---|---|---|---|---|
| RF-010 | Listar eventos na vitrine | Exibe eventos publicados com vagas disponíveis. | Visitante, Participante | [P01] 6.4/6.12 | — | Apenas eventos publicados; cancelados mostram 0 vagas ou não aparecem (OPEN-006) | Derivada |
| RF-011 | Consultar evento | Exibe detalhes de um evento. | Visitante, Participante | [P01] 6.12 | — | Inexistente / não publicado → erro (código PENDENTE) | Indicada [P01] |

### 9.4 Compras e ingressos

| ID | Nome | Descrição | Ator | Origem | Pré-condições | Resultado esperado | Classificação |
|---|---|---|---|---|---|---|---|
| RF-012 | Comprar pela vitrine | Participante compra ingresso de evento publicado com vaga. | Participante | [P01] 6.4/6.11 | Evento publicado, não cancelado, com vaga | Ingresso `pending` ocupando vaga; pagamento enviado ao gateway | Indicada [P01] |
| RF-013 | Registrar preço histórico | A compra grava o preço vigente no momento. | Sistema | [P01] 6.8 | — | Preço imutável após a compra | Indicada [P01] |
| RF-014 | Rejeitar compra sem vaga | Compra em evento esgotado é recusada. | Participante, Parceiro | [P01] 6.12 | — | Nenhum ingresso criado | Indicada [P01] |
| RF-015 | Rejeitar compra em evento cancelado/não publicado/inexistente | — | Participante, Parceiro | [P01] 6.8/6.12 | — | Nenhum ingresso criado | Indicada [P01] |
| RF-016 | Listar ingressos do participante | Participante vê apenas os próprios ingressos. | Participante | [P01] 6.2 | Autenticado | Lista restrita ao dono | Derivada |

### 9.5 Pagamentos

| ID | Nome | Descrição | Ator | Origem | Pré-condições | Resultado esperado | Classificação |
|---|---|---|---|---|---|---|---|
| RF-017 | Validar número do cartão | Cartão inválido é rejeitado. | Sistema / Gateway | [P01] 6.10/6.12 | — | Regra de validação PENDENTE | Indicada [P01] |
| RF-018 | Processar pagamento assíncrono | O resultado do gateway chega depois da compra. | Gateway | [P01] 6.10 | Ingresso `pending` | `pending` → `confirmed` ou `declined` | Indicada [P01] |
| RF-019 | Ignorar resposta tardia | Resposta que chega para ingresso `cancelled`/`refunded` não o reativa. | Sistema | [P01] 6.8 | — | Status inalterado | Indicada [P01] |

### 9.6 API de parceiros

| ID | Nome | Descrição | Ator | Origem | Pré-condições | Resultado esperado | Classificação |
|---|---|---|---|---|---|---|---|
| RF-020 | Expor contrato fixo da API | Implementar exatamente o contrato do brief. | Parceiro | [P01] 6.10 | — | **PENDENTE** (rotas, campos, status, erros) | Indicada [P01] |
| RF-021 | Aplicar mesmas regras da vitrine | Compras pela API seguem as mesmas regras. | Parceiro | [P01] 6.8 | — | Mesmos resultados que RF-012..RF-019 | Indicada [P01] |
| RF-022 | Validar na ordem de precedência | Validações seguem a ordem definida no brief. | Sistema | [P01] 6.10 | — | **PENDENTE** | Indicada [P01] |

### 9.7 Check-in

| ID | Nome | Descrição | Ator | Origem | Pré-condições | Resultado esperado | Classificação |
|---|---|---|---|---|---|---|---|
| RF-023 | Realizar check-in | Libera entrada para ingresso `confirmed` do evento, não cancelado, ainda não utilizado. | Organizador (OPEN-003) | [P01] 6.8 | — | Ingresso marcado como utilizado; status inalterado | Indicada [P01] |
| RF-024 | Rejeitar check-in inválido | Recusa ingresso inexistente, de outro evento, não confirmado, já utilizado ou de evento cancelado. | Organizador | [P01] 6.8/6.12 | — | Nada muda (mensagens PENDENTE) | Indicada [P01] |

### 9.8 Cancelamento

| ID | Nome | Descrição | Ator | Origem | Pré-condições | Resultado esperado | Classificação |
|---|---|---|---|---|---|---|---|
| RF-025 | Cancelar evento | Organizador cancela evento próprio. | Organizador | [P01] 6.9 | Dono; não cancelado | Evento Cancelado (terminal), vagas = 0 | Indicada [P01] |
| RF-026 | Transicionar ingressos após cancelamento | Ingressos do evento passam a `cancelled` ou `refunded` em até 10 s. | Sistema | [P01] 6.8 | Evento cancelado | Nenhum ingresso `pending`/`confirmed` após 10 s | Indicada [P01] (regra de destino: OPEN-008) |

### 9.9 Painel

| ID | Nome | Descrição | Ator | Origem | Pré-condições | Resultado esperado | Classificação |
|---|---|---|---|---|---|---|---|
| RF-027 | Exibir receita | Receita = soma dos preços históricos dos ingressos `confirmed`. | Organizador | [P01] 6.8 | Dono | Estornados/cancelados/recusados/pendentes excluídos | Indicada [P01] |
| RF-028 | Exibir check-ins | O painel reflete os check-ins realizados. | Organizador | [P01] 6.11 | Dono | Métricas exatas PENDENTE | Indicada [P01] |

---

## 10. Requisitos não funcionais

Nenhuma meta de disponibilidade, latência, escala, cobertura ou volume foi definida (o [P01] proíbe inventá-las).

| ID | Categoria | Requisito | Verificação | Classificação |
|---|---|---|---|---|
| RNF-001 | Segurança/Autorização | Toda operação sobre evento verifica a posse pelo organizador. | Teste com dois organizadores | Indicada [P01] |
| RNF-002 | Autorização | Ingressos visíveis/usáveis apenas pelo dono (e organizador do evento). | Teste com dois participantes | Indicada [P01] |
| RNF-003 | Segurança | API de parceiros só aceita chave válida. | Requisições sem chave / com chave inválida | Indicada [P01] |
| RNF-004 | Integridade | Preço histórico imutável. | Alterar preço após compra e conferir | Indicada [P01] |
| RNF-005 | Consistência | Vitrine, API, check-in e painel refletem o mesmo estado de ingressos e vagas. | Cenários cross-canal (seção 16) | Derivada (F1–F3) |
| RNF-006 | Concorrência | Compras simultâneas nunca excedem a lotação. | Teste com N compras concorrentes > vagas | Indicada [P01] |
| RNF-007 | Concorrência | Alteração de lotação concorrente com compras não viola INV-001. | Teste concorrente | Indicada [P01] |
| RNF-008 | Concorrência | Check-ins simultâneos do mesmo ingresso liberam no máximo uma entrada. | Teste concorrente | Derivada (INV-010) |
| RNF-009 | Assíncrono | Resultado do gateway é processado de forma assíncrona e idempotente frente a respostas tardias. | Cenário de resposta tardia | Indicada [P01] |
| RNF-010 | Temporal | Após cancelamento do evento, todos os ingressos atingem estado final em ≤ 10 s. | Medir após cancelar | Indicada [P01] |
| RNF-011 | Testabilidade | Comportamento do gateway é determinístico pelo final do cartão. | Cartões de teste | Indicada [P01] (finais PENDENTE) |
| RNF-012 | Reprodutibilidade | Ambiente sobe com Docker e seed idempotente. | Subir duas vezes e comparar | Indicada [P01] |
| RNF-013 | Rastreabilidade | Requisitos, specs e avaliações referenciam IDs (R, RF, INV, CA). | Inspeção dos artefatos | Derivada (SDD [P01]) |
| RNF-014 | Portabilidade | Ambiente executável por qualquer avaliador via Docker e comandos documentados. | Execução em máquina limpa | Derivada (RE-009/RE-010) |

---

## 11. Requisitos de engenharia e entrega

Todos listados no [P01] Etapa 6.6. Detalhes literais (nomes de arquivos, comandos, formato) são **PENDENTES**.

| ID | Requisito | Origem | Evidência necessária |
|---|---|---|---|
| RE-001 | Repositório público no GitHub | [P01] 6.6 | URL pública acessível sem login |
| RE-002 | PRD com pelo menos cinco features | [P01] 6.6 | Arquivo de PRD com ≥ 5 features |
| RE-003 | Provides e Consumes por feature | [P01] 6.6 | Seção Provides/Consumes em cada feature |
| RE-004 | Grafo de dependências entre features | [P01] 6.6 | Diagrama no PRD |
| RE-005 | Waves de implementação | [P01] 6.6 | Waves declaradas e coerentes com o grafo |
| RE-006 | Critérios de aceite cross-feature | [P01] 6.6 | Critérios no PRD ligando ≥ 2 features |
| RE-007 | Spec, plano e contrato por feature | [P01] 6.6 | Três artefatos por feature |
| RE-008 | Harness mínimo | [P01] 6.6 | Conteúdo mínimo **PENDENTE** |
| RE-009 | Docker | [P01] 6.6 | Sistema sobe via Docker |
| RE-010 | Comandos de subida, encerramento e gates | [P01] 6.6 | Comandos documentados e funcionando (nomes PENDENTE) |
| RE-011 | Seed idempotente | [P01] 6.6 | Rodar o seed 2× sem duplicar dados |
| RE-012 | AGENTS.md | [P01] 6.6 | Arquivo na raiz (conteúdo exigido PENDENTE) |
| RE-013 | Desenvolvimento paralelo | [P01] 6.6 | Features da mesma wave desenvolvidas simultaneamente |
| RE-014 | Branches independentes | [P01] 6.6 | Uma branch por feature |
| RE-015 | Integração por Pull Requests | [P01] 6.6 | PRs mergeados na `main` |
| RE-016 | Paralelismo comprovado no histórico | [P01] 6.6 | Commits intercalados no tempo entre branches |
| RE-017 | Avaliação independente | [P01] 6.6 | Relatório de avaliador distinto do implementador |
| RE-018 | Relatórios de avaliação imutáveis | [P01] 6.6 | Relatórios nunca reescritos (novas versões em novos arquivos; critério PENDENTE) |
| RE-019 | Arquivo de estado do projeto | [P01] 6.6 | Arquivo de estado atualizado (nome/formato PENDENTE) |
| RE-020 | README | [P01] 6.6 | README com instruções (conteúdo exigido PENDENTE) |
| RE-021 | Homologação final | [P01] 6.6 | Registro de homologação |
| RE-022 | Entrega integral na branch `main` | [P01] 6.6 | Tudo presente na `main` |

---

## 12. Modelo conceitual do domínio

Modelo **conceitual**; atributos são os sustentados pelo [P01]. Sem tabelas, classes ou esquemas.

```mermaid
erDiagram
    USUARIO ||--o{ EVENTO : "organiza"
    USUARIO ||--o{ COMPRA : "realiza (Participante)"
    PARCEIRO ||--o{ COMPRA : "realiza via API"
    EVENTO ||--o{ INGRESSO : "possui"
    COMPRA ||--|{ INGRESSO : "gera"
    COMPRA ||--o| PAGAMENTO : "é paga por"
```

| Tipo | Nome | Responsabilidade | Identidade | Atributos relevantes | Restrições | Classificação |
|---|---|---|---|---|---|---|
| Entidade | Usuário | Representa Participante ou Organizador | Identificador único | papel | Isolamento entre usuários | Derivada |
| Entidade | Evento | Ofertar vagas | Identificador único | organizador, data de início, lotação, preço, estado | Data não no passado; lotação ≥ ocupadas; cancelado é imutável | Indicada [P01] |
| Entidade | Ingresso | Direito de entrada | Identificador único (formato PENDENTE) | evento, status, check-in realizado, preço histórico (ou via Compra, OPEN-007) | Status do conjunto fixo | Indicada [P01] |
| Entidade | Compra | Registrar aquisição | Identificador único | canal (vitrine/API), preço histórico, comprador | Preço imutável; quantidade por compra PENDENTE (OPEN-007) | Indicada [P01] |
| Entidade | Pagamento | Resultado do gateway | Referência ao gateway | cartão (validação), resultado | Pode chegar atrasado | Indicada [P01] |
| Entidade/Ator | Parceiro | Canal externo de compra | Chave | chave | Chave válida obrigatória | Indicada [P01] |
| Conceito derivado | Vagas ocupadas | — | — | contagem de `pending` + `confirmed` | ≤ lotação | Indicada [P01] |
| Conceito derivado | Vagas disponíveis | — | — | lotação − ocupadas; 0 se cancelado | ≥ 0 | Indicada [P01] |
| Conceito derivado | Receita | — | — | Σ preço histórico dos `confirmed` | — | Indicada [P01] |
| Sistema externo | Gateway simulado | Decidir pagamentos | — | — | Assíncrono | Indicada [P01] |

---

## 13. Invariantes de negócio

Todos os invariantes abaixo foram **indicados no [P01]** (Etapa 6.8). As regras de origem (R-xx) são **PENDENTES**.

### 13.1 Invariantes permanentes

| ID | Descrição | Entidades | Operações que ameaçam | Consequência da violação | Cenário de validação |
|---|---|---|---|---|---|
| INV-001 | Vagas ocupadas ≤ lotação, sempre. | Evento, Ingresso | Compras simultâneas, redução de lotação, compras vitrine + API | Overbooking (F1) | N+k compras concorrentes com N vagas → exatamente N ocupadas |
| INV-002 | Ingressos `pending` e `confirmed` ocupam vaga. | Ingresso | Criação de compra, confirmação | Overbooking enquanto o pagamento está pendente | Compra pendente reduz vagas disponíveis |
| INV-003 | Ingressos `declined`, `cancelled` e `refunded` não ocupam vaga. | Ingresso | Recusa, cancelamento, estorno | Vagas presas indevidamente | Recusa libera a vaga |
| INV-004 | Evento cancelado tem 0 vagas disponíveis. | Evento | Cancelamento, leitura da vitrine/API | Venda em evento cancelado | Consultar vagas após cancelar → 0 |
| INV-005 | Evento cancelado não aceita novas compras. | Evento, Compra | Compra concorrente ao cancelamento | Ingresso válido de evento cancelado | Compra após cancelar → rejeitada nos dois canais |
| INV-006 | Evento cancelado não pode ser editado nem republicado. | Evento | Edição, publicação | Reabertura de evento cancelado | Editar/publicar após cancelar → rejeitado |
| INV-007 | Resposta tardia do gateway não reativa ingresso `cancelled`/`refunded`. | Ingresso, Pagamento | Aprovação que chega depois do cancelamento | Ingresso válido em evento cancelado; receita errada | Cancelar com pagamento em andamento; aprovação posterior não altera status |
| INV-008 | Preço histórico da compra não muda com alterações do evento. | Compra, Evento | Edição de preço | Receita incorreta | Alterar preço; receita e compra antigas inalteradas |
| INV-009 | Só libera entrada ingresso `confirmed`, do evento informado, de evento não cancelado e ainda não utilizado. | Ingresso, Evento | Check-in | Entrada indevida (F2) | Um caso negativo para cada condição |
| INV-010 | Um ingresso libera a entrada no máximo uma vez. | Ingresso | Check-ins repetidos/concorrentes | Entrada dupla | Dois check-ins simultâneos → 1 sucesso |
| INV-011 | Organizador não acessa eventos de outro organizador. | Usuário, Evento | Qualquer operação de evento, painel, check-in | Vazamento/alteração indevida | Organizador B opera evento de A → negado |
| INV-012 | Receita considera exclusivamente ingressos `confirmed`. | Ingresso, Compra | Estorno, cancelamento, recusa | Receita inflada (F3) | Estornar e conferir receita |
| INV-013 | Ingressos de canais diferentes seguem as mesmas regras. | Compra, Ingresso | Compra via API | Regra válida só em um canal | Repetir cenários de INV-001..INV-010 via API |
| INV-014 | Participante não acessa ingressos de outro participante. | Usuário, Ingresso | Consulta de ingressos | Vazamento | Participante B consulta ingresso de A → negado (Derivada de [P01] 6.2) |
| INV-015 | Check-in não altera o status do ingresso. | Ingresso | Check-in | Ingresso utilizado sai de `confirmed` e quebra receita/vagas | Após check-in, status continua `confirmed` (Indicada [P01] 6.9) |

### 13.2 Pós-condições com janela temporal

| ID | Descrição | Janela | Observação |
|---|---|---|---|
| INV-T01 | Após o cancelamento do evento, todos os ingressos `pending`/`confirmed` transitam para `cancelled`/`refunded`. | ≤ 10 s | **Não** é invariante permanente: durante a janela ainda podem existir ingressos não transicionados. INV-004, INV-005 e INV-009 valem **imediatamente**, mesmo dentro da janela (Derivada; confirmar no brief, OPEN-009). |

---

## 14. Estados e transições

### 14.1 Evento

```mermaid
stateDiagram-v2
    [*] --> Rascunho: criar
    Rascunho --> Publicado: publicar
    Rascunho --> Cancelado: cancelar (OPEN-011)
    Publicado --> Cancelado: cancelar
    Cancelado --> [*]
    note right of Cancelado: Terminal. Sem edição, sem republicação, vagas = 0
```

| De | Para | Disparo | Pré-condição | Efeito colateral | Classificação |
|---|---|---|---|---|---|
| — | Rascunho | Criar | Organizador; dados válidos | — | Derivada |
| Rascunho | Publicado | Publicar | Dono | Visível na vitrine/API | Indicada [P01] |
| Publicado | Cancelado | Cancelar | Dono | Vagas = 0; ingressos → `cancelled`/`refunded` em ≤ 10 s | Indicada [P01] |
| Rascunho | Cancelado | Cancelar | Dono | — | **Em aberto** (OPEN-011) |
| Publicado | Rascunho | Despublicar | — | — | **Não previsto**; proibido até o brief dizer o contrário |
| Cancelado | qualquer | Editar/Publicar | — | — | **Proibido** (INV-006) |

### 14.2 Ingresso (valores literais da API)

```mermaid
stateDiagram-v2
    [*] --> pending: compra aceita
    pending --> confirmed: gateway aprova
    pending --> declined: gateway recusa
    pending --> cancelled: evento cancelado
    confirmed --> refunded: evento cancelado (estorno)
    confirmed --> cancelled: evento cancelado (OPEN-008)
    declined --> [*]
    cancelled --> [*]
    refunded --> [*]
```

| De | Para | Disparo | Pré-condição | Efeito | Classificação |
|---|---|---|---|---|---|
| — | `pending` | Compra | Evento publicado, não cancelado, com vaga; cartão válido | Ocupa vaga | Indicada [P01] |
| `pending` | `confirmed` | Aprovação do gateway | Ingresso ainda `pending` | Entra na receita | Indicada [P01] |
| `pending` | `declined` | Recusa do gateway | Ingresso ainda `pending` | Libera vaga | Indicada [P01] |
| `pending` | `cancelled` | Cancelamento do evento | — | Libera vaga; aprovação tardia ignorada | Derivada (INV-007) |
| `confirmed` | `refunded` | Cancelamento do evento | — | Sai da receita | Derivada (INV-012) |
| `confirmed` | `cancelled` | Cancelamento do evento | — | — | **Em aberto** (OPEN-008) |
| `cancelled`/`refunded` | `confirmed` | Resposta tardia | — | — | **Proibido** (INV-007) |
| `declined` | qualquer | — | — | — | **Proibido** (Derivada: terminal) |

**Estados terminais:** `declined`, `cancelled`, `refunded` (Derivada; se `confirmed` sem cancelamento é final do ponto de vista do ciclo, depende do brief).

**Check-in** é um atributo booleano/temporal **independente** do status [P01]: pode passar de "não utilizado" para "utilizado" uma única vez, apenas com status `confirmed` (INV-009, INV-010, INV-015). Se o evento é cancelado depois do check-in, o ingresso transita normalmente (OPEN-012).

**Respostas tardias:** qualquer resposta do gateway para ingresso que não esteja `pending` é descartada sem alterar status, vagas ou receita (Derivada de INV-007).

**Restrição temporal:** INV-T01 (≤ 10 s).

---

## 15. Contratos externos

### 15.1 API de parceiros — contrato fixo

> [!CAUTION]
> **PENDENTE (brief indisponível).** O [P01] afirma que o contrato é **fixo** e não pode ser alterado. Nenhum detalhe pode ser escrito sem o texto original.

| Elemento | Conteúdo |
|---|---|
| Métodos HTTP e rotas | PENDENTE |
| Cabeçalhos | PENDENTE (sabe-se apenas que há uma chave de parceiro [P01]) |
| Autenticação | Chave de parceiro; nome do cabeçalho e formato PENDENTE |
| Campos de requisição e tipos | PENDENTE |
| Campos de resposta e tipos | PENDENTE (status do ingresso usa `pending`, `confirmed`, `declined`, `cancelled`, `refunded` [P01]) |
| Status HTTP | PENDENTE |
| Códigos de erro | PENDENTE |
| Ordem de precedência das validações | PENDENTE (existe, [P01] 6.10) |
| Exemplos de payload | PENDENTE |
| Restrições de acesso | PENDENTE |

### 15.2 Gateway de pagamento simulado — contrato comportamental

| Aspecto | Conteúdo |
|---|---|
| Validação do número do cartão | Existe [P01]; regra PENDENTE |
| Resultados | Aprovação e recusa [P01] |
| Finais de cartão reconhecidos | PENDENTE |
| Intervalos de resposta | PENDENTE |
| Processamento assíncrono | Sim [P01] |
| Comportamento após cancelamento do evento | Existe definição no brief [P01]; texto PENDENTE. Restrição mínima conhecida: não reativar ingressos (INV-007) |

---

## 16. Interações entre funcionalidades

Todas indicadas no [P01] Etapa 6.11. Regras R-xx associadas PENDENTES.

| ID | Áreas | Informação compartilhada | Comportamento esperado | Risco de integração | Cenário verificável |
|---|---|---|---|---|---|
| INT-01 | Eventos × Autorização | Dono do evento | Toda operação checa posse | Endpoint esquecido sem checagem | Org B tenta cada operação em evento de A |
| INT-02 | Eventos × Compras | Estado, lotação, preço | Só compra em publicado/não cancelado | Compra em rascunho/cancelado | Comprar em cada estado |
| INT-03 | Vitrine × API | Vagas, regras | Mesmas regras e mesma contagem | Validações duplicadas divergentes | Esgotar via API e tentar na vitrine |
| INT-04 | Lotação × Compras simultâneas | Vagas ocupadas | Redução não pode ficar abaixo das ocupadas, mesmo em corrida | Corrida entre redução e compra | Reduzir lotação durante rajada de compras |
| INT-05 | Pagamento × Vagas | Status do ingresso | `pending` ocupa; `declined` libera | Vaga presa ou liberada cedo | Recusa libera vaga para nova compra |
| INT-06 | Pagamento × Cancelamento | Status do ingresso | Aprovação tardia não reativa | Gateway sobrescreve `cancelled` | Cancelar com pagamento pendente |
| INT-07 | Compra API × Check-in | Ingresso | Ingresso da API pode fazer check-in nas mesmas condições | Check-in não reconhece ingresso da API | Comprar via API e fazer check-in |
| INT-08 | Check-in × Cancelamento | Estado do evento | Check-in negado em cancelado, inclusive dentro da janela de 10 s | Check-in aceito antes da transição (F2) | Cancelar e fazer check-in imediatamente |
| INT-09 | Check-in × Painel | Atributo de check-in | Painel reflete check-ins | Contagem divergente | Fazer check-in e conferir painel |
| INT-10 | Preço × Receita | Preço histórico | Receita usa preço da compra | Receita recalculada com preço novo | Alterar preço e conferir receita |
| INT-11 | Cancelamento × Receita | Status `refunded` | Estornados saem da receita | F3 | Cancelar e conferir receita = 0 de confirmados |
| INT-12 | Cancelamento × API de parceiros | Estado do evento, status | API reflete cancelamento e rejeita compras | API com cache/estado desatualizado | Consultar/comprar via API após cancelar |

---

## 17. Cenários de exceção

Mensagens e códigos literais: **PENDENTES** em todos os casos (o [P01] proíbe inventá-los).

| ID | Cenário | Condição | Comportamento esperado | Mensagem/código | Estado após |
|---|---|---|---|---|---|
| EXC-01 | Dados de evento inválidos | Campos inválidos | Rejeitar | PENDENTE | Nada criado/alterado |
| EXC-02 | Data de início no passado | Data < agora | Rejeitar | PENDENTE | Nada criado/alterado |
| EXC-03 | Evento inexistente | ID desconhecido | Rejeitar | PENDENTE | — |
| EXC-04 | Evento não publicado | Rascunho | Rejeitar compra/consulta pública | PENDENTE | — |
| EXC-05 | Evento cancelado | Cancelado | Rejeitar compra, edição, publicação e check-in | PENDENTE | Inalterado |
| EXC-06 | Lotação esgotada | Vagas = 0 | Rejeitar compra | PENDENTE | Nenhum ingresso criado |
| EXC-07 | Redução inválida de lotação | Nova lotação < ocupadas (Derivada) | Rejeitar | PENDENTE | Lotação inalterada |
| EXC-08 | Cartão inválido | Número inválido | Rejeitar | PENDENTE | Se ingresso é criado antes da validação: OPEN-013 |
| EXC-09 | Pagamento recusado | Gateway recusa | `pending` → `declined` | PENDENTE | Vaga liberada |
| EXC-10 | Resposta tardia | Resposta para ingresso não `pending` | Ignorar | — | Inalterado |
| EXC-11 | Ingresso inexistente | Check-in com ID desconhecido | Negar entrada | PENDENTE | — |
| EXC-12 | Ingresso de outro evento | Evento ≠ informado | Negar entrada | PENDENTE | — |
| EXC-13 | Ingresso não confirmado | Status ≠ `confirmed` | Negar entrada | PENDENTE | — |
| EXC-14 | Ingresso já utilizado | Check-in já feito | Negar entrada | PENDENTE | — |
| EXC-15 | Chave de parceiro ausente/inválida | Sem chave ou chave errada | Rejeitar | PENDENTE | — |
| EXC-16 | Acesso não autorizado | Recurso de outro usuário | Negar | PENDENTE (OPEN-010) | — |
| EXC-17 | Compras simultâneas | Mais pedidos que vagas | Aceitar só até a lotação | PENDENTE para os rejeitados | Ocupadas = lotação |
| EXC-18 | Cancelamento durante pagamento | Ingresso `pending` quando o evento é cancelado | Ingresso → `cancelled`; resposta posterior ignorada | — | `cancelled` |

---

## 18. Critérios de aceite

> [!CAUTION]
> **Critérios oficiais do brief: PENDENTES.** Abaixo estão apenas critérios **propostos**, derivados do [P01], para não perder rastreabilidade. Eles **não substituem** os critérios oficiais e devem ser reconciliados com o brief.

| ID | Categoria | Descrição (Given/When/Then) | Relacionados | Verificação | Passo do avaliador | Classificação |
|---|---|---|---|---|---|---|
| CA-001 | Concorrência | Dado evento com N vagas, quando N+k compras concorrentes chegam (vitrine + API), então exatamente N ingressos ocupam vaga | INV-001, RNF-006, RF-012, RF-021 | Teste automatizado | PENDENTE | Proposta |
| CA-002 | Produto | Dado evento cancelado, quando check-in é tentado, então é negado | INV-009, RF-024 | Teste | PENDENTE | Proposta |
| CA-003 | Produto | Dado ingresso confirmado, quando o evento é cancelado, então em ≤ 10 s ele não conta na receita | INV-012, INV-T01, RF-026, RF-027 | Teste com espera | PENDENTE | Proposta |
| CA-004 | Produto | Dado pagamento pendente, quando o evento é cancelado e o gateway aprova depois, então o ingresso fica `cancelled` | INV-007, RF-019 | Teste | PENDENTE | Proposta |
| CA-005 | Produto | Dada compra a preço P, quando o preço muda para P', então a receita usa P | INV-008, RF-013 | Teste | PENDENTE | Proposta |
| CA-006 | Segurança | Dados organizadores A e B, quando B opera evento de A, então é negado | INV-011, RF-009 | Teste | PENDENTE | Proposta |
| CA-007 | Segurança | Dados participantes A e B, quando B consulta ingresso de A, então é negado | INV-014, RNF-002 | Teste | PENDENTE | Proposta |
| CA-008 | API de parceiros | Dada requisição sem chave/com chave inválida, então é rejeitada conforme o contrato | RF-002, RNF-003 | Teste | PENDENTE | Proposta |
| CA-009 | Produto | Dado ingresso já utilizado, quando novo check-in, então é negado; com dois check-ins simultâneos só um passa | INV-010, RNF-008 | Teste | PENDENTE | Proposta |
| CA-010 | Produto | Dado evento cancelado, quando edição/publicação é tentada, então é rejeitada | INV-006 | Teste | PENDENTE | Proposta |
| CA-011 | Ambiente e harness | Ambiente sobe via Docker e seed roda 2× sem duplicar | RE-009..RE-011 | Execução | PENDENTE | Proposta |
| CA-012 | Especificação | PRD com ≥ 5 features, Provides/Consumes, grafo, waves e critérios cross-feature; spec/plano/contrato por feature | RE-002..RE-007 | Inspeção | PENDENTE | Proposta |
| CA-013 | Avaliação e estado | Cada feature tem relatório de avaliação independente imutável; arquivo de estado atualizado | RE-017..RE-019 | Inspeção + histórico git | PENDENTE | Proposta |
| CA-014 | Paralelismo | Histórico mostra branches independentes com commits intercalados, integradas por PR | RE-013..RE-016 | `git log` | PENDENTE | Proposta |
| CA-015 | Entrega | Repositório público com tudo na `main`, README, AGENTS.md e homologação final | RE-001, RE-012, RE-020..RE-022 | Inspeção | PENDENTE | Proposta |

---

## 19. Mapeamento do fluxo oficial do avaliador

> [!CAUTION]
> **PENDENTE (brief indisponível).** O [P01] informa que o fluxo oficial tem **18 passos**, mas não traz o conteúdo de nenhum deles.

| Passo | Descrição | CA | Requisitos | Cobertura |
|---|---|---|---|---|
| 1 | PENDENTE | — | — | ❌ |
| 2 | PENDENTE | — | — | ❌ |
| 3 | PENDENTE | — | — | ❌ |
| 4 | PENDENTE | — | — | ❌ |
| 5 | PENDENTE | — | — | ❌ |
| 6 | PENDENTE | — | — | ❌ |
| 7 | PENDENTE | — | — | ❌ |
| 8 | PENDENTE | — | — | ❌ |
| 9 | PENDENTE | — | — | ❌ |
| 10 | PENDENTE | — | — | ❌ |
| 11 | PENDENTE | — | — | ❌ |
| 12 | PENDENTE | — | — | ❌ |
| 13 | PENDENTE | — | — | ❌ |
| 14 | PENDENTE | — | — | ❌ |
| 15 | PENDENTE | — | — | ❌ |
| 16 | PENDENTE | — | — | ❌ |
| 17 | PENDENTE | — | — | ❌ |
| 18 | PENDENTE | — | — | ❌ |

---

## 20. Riscos

Probabilidade e impacto são **estimativas do agente**, não informações do brief.

| ID | Descrição | Prob. | Impacto | Afeta | Cenário | Mitigação possível | Etapa responsável |
|---|---|---|---|---|---|---|---|
| RISK-001 | Requisitos desta versão divergirem do brief real | Alta | Alto | Todo o documento | Brief traz regra não indicada no [P01] | Revisão v1.0 com o brief antes do Passo 02 | Passo 01 (revisão) |
| RISK-002 | Overbooking sob concorrência | Média | Alto | INV-001, RNF-006 | Compras simultâneas vitrine + API | Teste concorrente obrigatório | Passo 02 / specs |
| RISK-003 | Corrida entre cancelamento e resposta do gateway | Alta | Alto | INV-007, INV-012 | Aprovação chega após cancelamento | Cenário explícito no harness | Passo 02 / specs |
| RISK-004 | Regras duplicadas divergindo entre vitrine e API | Média | Alto | INV-013 | Feature de API implementada em paralelo | Critério cross-feature | PRD |
| RISK-005 | Check-in aceito dentro da janela de 10 s | Média | Alto | INV-009 | Check-in antes da transição dos ingressos | Checar estado do evento no check-in | Specs |
| RISK-006 | Falha de autorização em alguma rota | Média | Alto | INV-011, INV-014 | Rota nova sem checagem | Teste com dois usuários por rota | Specs / avaliação |
| RISK-007 | Contrato da API alterado inadvertidamente | Média | Alto | RF-020 | Nomes de campos "melhorados" | Testes de contrato literais | Specs / avaliação |
| RISK-008 | Paralelismo não comprovável no histórico | Média | Alto | RE-013..RE-016 | Commits sequenciais ou squash | Política de branches/PRs no AGENTS.md | Processo |
| RISK-009 | Relatórios de avaliação reescritos | Baixa | Médio | RE-018 | Avaliador sobrescreve relatório | Regra de imutabilidade no AGENTS.md | Processo |
| RISK-010 | Seed não idempotente | Média | Médio | RE-011 | Duplicação ao subir 2× | Gate específico | Harness |

---

## 21. Ambiguidades e decisões em aberto

| ID | Questão | Interpretações | Impacto | Tipo |
|---|---|---|---|---|
| OPEN-000 | **Brief ausente.** Todo o documento depende dele. | — | Bloqueia a v1.0 | Impedimento |
| OPEN-001 | Visitante pode comprar sem conta? | (a) não; (b) sim, com identificação mínima | Identidade, RF-012 | Ambiguidade (depende do brief) |
| OPEN-002 | Mecanismo de autenticação de usuários | — | Identidade | Provavelmente delegada ao desenvolvedor |
| OPEN-003 | Quem executa o check-in | (a) Organizador; (b) operador; (c) parceiro | Permissões, RF-023 | Ambiguidade |
| OPEN-004 | Gateway simulado é implementado pelo time ou fornecido? | — | Escopo, harness | Ambiguidade |
| OPEN-005 | Parceiro compra em nome de quem e pode listar eventos? | — | API, permissões | Definido no contrato (PENDENTE) |
| OPEN-006 | Evento cancelado aparece na vitrine com 0 vagas ou some? | — | Vitrine | Ambiguidade |
| OPEN-007 | Uma compra gera um ou vários ingressos? Onde fica o preço histórico? | — | Modelo, contrato | Depende do brief |
| OPEN-008 | No cancelamento, `confirmed` → `refunded` e `pending` → `cancelled`? Ou outra regra? | — | Estados, receita | Depende do brief |
| OPEN-009 | Durante a janela de 10 s, quais regras valem imediatamente? | (a) todas as de evento; (b) só após transição | Check-in, receita | Ambiguidade |
| OPEN-010 | Acesso a recurso alheio retorna "não encontrado" ou "proibido"? | — | Segurança, contrato | Depende do brief |
| OPEN-011 | Rascunho pode ser cancelado (ou excluído)? | — | Estados | Ambiguidade |
| OPEN-012 | Ingresso com check-in realizado é estornado no cancelamento? | — | Receita | Ambiguidade |
| OPEN-013 | Cartão inválido gera ingresso `declined` ou nenhum ingresso? | — | Vagas, contrato | Depende do brief |
| OPEN-014 | Quais são os "gates" exigidos e o conteúdo mínimo do harness? | — | RE-008, RE-010 | Depende do brief |
| OPEN-015 | Tecnologias e restrições impostas | — | Passo 02 | Depende do brief |

---

## 22. Matrizes de rastreabilidade

### 22.1 Regras de negócio

| Regra | RF | RNF | INV | CA | Fluxo do avaliador |
|---|---|---|---|---|---|
| R01 – R13 | PENDENTE | PENDENTE | PENDENTE | PENDENTE | PENDENTE |

Enquanto o brief não chega, a rastreabilidade provisória é **Falha anterior → INV → RF → CA**:

| Origem [P01] | INV | RF | RNF | CA |
|---|---|---|---|---|
| F1 Overbooking | INV-001..003, INV-013 | RF-006, RF-012, RF-014, RF-021 | RNF-006, RNF-007 | CA-001 |
| F2 Check-in em cancelado | INV-004..006, INV-009 | RF-023..RF-025 | RNF-010 | CA-002, CA-010 |
| F3 Estorno como receita | INV-007, INV-008, INV-012 | RF-013, RF-019, RF-026, RF-027 | RNF-004, RNF-009 | CA-003..CA-005 |
| F4 Sem validação independente | — | — | RNF-013 | CA-013 |
| Isolamento | INV-011, INV-014 | RF-009, RF-016 | RNF-001, RNF-002 | CA-006, CA-007 |
| API de parceiros | INV-013 | RF-002, RF-020..RF-022 | RNF-003 | CA-008 |
| Check-in único | INV-010, INV-015 | RF-023 | RNF-008 | CA-009 |

### 22.2 Requisitos de engenharia

| RE | Origem | CA | Evidência |
|---|---|---|---|
| RE-001 | [P01] 6.6 | CA-015 | URL pública |
| RE-002..RE-007 | [P01] 6.6 | CA-012 | PRD, specs, planos, contratos |
| RE-008 | [P01] 6.6 | — | **Lacuna:** conteúdo do harness PENDENTE |
| RE-009..RE-011 | [P01] 6.6 | CA-011 | Docker, comandos, seed |
| RE-012 | [P01] 6.6 | CA-015 | AGENTS.md |
| RE-013..RE-016 | [P01] 6.6 | CA-014 | Histórico git, PRs |
| RE-017..RE-019 | [P01] 6.6 | CA-013 | Relatórios, arquivo de estado |
| RE-020..RE-022 | [P01] 6.6 | CA-015 | README, homologação, `main` |

### 22.3 Lacunas identificadas

| Verificação | Resultado |
|---|---|
| Regras sem requisitos associados | **R01–R13 (todas)** — texto indisponível |
| Requisitos sem origem no brief | **Todos** os RF/RNF/RE têm origem apenas no [P01] |
| Requisitos sem critério de aceite | RF-001, RF-003, RF-008, RF-010, RF-011, RF-017, RF-018, RF-022, RF-028; RE-008 |
| Critérios sem requisitos | Nenhum (todos os CA propostos apontam para INV/RF/RE) |
| Invariantes sem cenário de validação | Nenhum (INV-T01 tem cenário via CA-003) |
| Passos do avaliador sem cobertura | **Passos 1 a 18 (todos)** |
| Requisitos de entrega sem evidência definida | RE-008 (harness), RE-010 (nomes dos comandos), RE-019 (formato do estado), RE-021 (forma da homologação) |

---

## 23. Validação de completude

| Critério de aceite da tarefa | Resultado | Motivo |
|---|---|---|
| Brief original analisado integralmente | ❌ PENDENTE | Brief indisponível |
| 13 regras documentadas | ❌ PENDENTE | IDs preservados; conteúdo ausente |
| Todos os atores identificados | ⚠️ Parcial | 4 atores + 1 sistema externo do [P01]; o brief pode trazer outros |
| Permissões e restrições mapeadas | ⚠️ Parcial | Matriz feita; vários itens em aberto |
| RF identificados | ⚠️ Parcial | 28 RF derivados do [P01] |
| RNF identificados | ⚠️ Parcial | 14 RNF |
| RE documentados | ✅ (lista) / ⚠️ (detalhes) | 22 RE; evidências detalhadas dependem do brief |
| Invariantes identificados | ⚠️ Parcial | 15 + 1 temporal; sem regra de origem |
| Estados e transições | ⚠️ Parcial | Diagramas feitos; pontos em aberto |
| Contrato fixo da API preservado | ❌ PENDENTE | Contrato ausente |
| Comportamento do gateway documentado | ❌ PENDENTE | Finais, intervalos e validação ausentes |
| Interações identificadas | ✅ | 12 interações do [P01] |
| Cenários de exceção catalogados | ⚠️ Parcial | 18 cenários; mensagens/códigos PENDENTE |
| Critérios de aceite obrigatórios mapeados | ❌ PENDENTE | Só critérios propostos |
| 18 passos do avaliador cobertos | ❌ PENDENTE | 0/18 |
| Riscos e ambiguidades registrados | ✅ | 10 riscos, 16 questões em aberto |
| Matrizes de rastreabilidade completas | ⚠️ Parcial | Lacunas registradas em 22.3 |
| Decisões não explícitas classificadas | ✅ | Todas marcadas como Indicada/Derivada/Proposta/Em aberto |
| Nenhuma funcionalidade implementada | ✅ | Nenhum código criado |
| Nenhuma decisão arquitetural definitiva | ✅ | Nenhuma tecnologia escolhida |
| `requirements.md` criado | ✅ | Este arquivo |

**Revisão de consistência:** terminologia de status preservada literalmente (`pending`, `confirmed`, `declined`, `cancelled`, `refunded`); nenhum contrato foi alterado (nenhum foi escrito); nenhuma meta numérica inventada além da janela de 10 s citada no [P01].

---

## 24. Handoff para a próxima etapa

> [!WARNING]
> **O Passo 02 não deve começar com esta versão.** Primeiro, o brief deve ser adicionado ao repositório (sugestão: `docs/brief.md`) e este documento deve ser revisado para a v1.0.

### 24.1 Resumo do domínio
Venda de ingressos para pequenos eventos, com dois canais de compra (vitrine e API de parceiros), pagamento assíncrono via gateway simulado, check-in único, cancelamento de evento com transição dos ingressos em até 10 s e painel de receita baseado apenas em ingressos `confirmed`.

### 24.2 Requisitos de maior impacto arquitetural
RF-012, RF-018, RF-019, RF-020, RF-021, RF-023, RF-026, RF-027; RNF-006 a RNF-010; RE-009 a RE-011.

### 24.3 Invariantes críticos
INV-001, INV-007, INV-009, INV-010, INV-011, INV-012, INV-013 e INV-T01.

### 24.4 Principais riscos técnicos
RISK-002, RISK-003, RISK-004, RISK-005, RISK-007.

### 24.5 Restrições obrigatórias conhecidas
Contrato fixo da API de parceiros (PENDENTE); valores literais de status; Docker; seed idempotente; comandos de subida/encerramento/gates; repositório público com entrega na `main`. *Tecnologias e restrições do brief: PENDENTE.*

### 24.6 Pontos que exigem pesquisa técnica
Controle de concorrência para lotação e check-in; processamento assíncrono idempotente de respostas do gateway; garantia da janela de 10 s; testes de contrato literais; harness capaz de reproduzir corridas.

### 24.7 Ambiguidades relevantes
OPEN-000 (bloqueante), OPEN-004, OPEN-007, OPEN-008, OPEN-009, OPEN-010, OPEN-013.

### 24.8 Decisões para o Passo 02
Linguagem/framework, persistência, estratégia de concorrência, mecanismo assíncrono, estrutura do harness e dos gates — todas condicionadas às restrições do brief (OPEN-015).

### 24.9 O que falta para concluir o Passo 01
1. Adicionar o brief original ao repositório.
2. Preencher R01–R13 (seção 8) e associar INV/RF/EXC às regras.
3. Transcrever o contrato da API (15.1) e do gateway (15.2) literalmente.
4. Substituir os CA propostos pelos critérios oficiais e mapear os 18 passos do avaliador (seções 18 e 19).
5. Preencher mensagens/códigos de erro (seção 17), escopo/fora de escopo (seção 4) e tecnologias/restrições.
6. Resolver ou confirmar OPEN-001..OPEN-015 contra o brief e promover itens *Indicada [P01]* a *Explícita*.
7. Refazer a validação de completude (seção 23) e publicar a v1.0.
