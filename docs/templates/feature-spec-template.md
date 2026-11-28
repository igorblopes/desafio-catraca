# <FXX> — <Nome da feature> · Spec

> Resumo de 2 a 4 linhas: o que a feature entrega, para quem e qual garantia central mantém.

| Campo | Valor |
|---|---|
| Feature / Wave | <FXX> / <Wn> |
| Versão / Status | 0.1.0 / Rascunho |
| Fontes | PRD §<n>; ADRs <...>; integration-contracts C-<..> |
| Plano / Contrato | [plan.md](plan.md) / [contract.md](contract.md) |

Seções obrigatórias (omitir só com a justificativa "Não aplicável: <motivo>"):

1. Identificação da feature
2. Objetivo
3. Contexto de negócio
4. Escopo
5. Fora de escopo
6. Atores
7. Requisitos associados (RF, RNF, RE)
8. Regras de negócio (RXX; texto PENDENTE quando o brief não foi lido)
9. Invariantes (INV)
10. Referências arquiteturais (ADR com status, C-xx, T-xx, P1..P9)
11. Dependências (DEP, VAL)
12. Provides — ficha por capacidade: ID, responsabilidade, provedor, consumidores, interface, entrada, saída, pré-condições, pós-condições, erros, invariantes, transação, aceite
13. Consumes — capacidade, provedor, finalidade, interface, comportamento esperado, indisponibilidade, restrições, XAC
14. Comportamentos esperados — por comportamento: objetivo, ator, pré-condições, entrada, validações, sequência, resultado, pós-condições, estados modificados, erros, invariantes, requisitos, critérios
15. Fluxos principais (sequenceDiagram quando a interação entre componentes importa)
16. Fluxos alternativos
17. Cenários de exceção
18. Modelo de dados relevante — consulta, cria, modifica, proibido modificar, fonte de verdade, escrita, migrations, integridade
19. Interfaces de integração
20. Contratos HTTP
21. Fronteiras transacionais
22. Controle de concorrência
23. Segurança — atores, autenticação, autorização, posse, validação, acessos indevidos, dados sensíveis, logging
24. Observabilidade
25. Estratégia de testes — cenários TS-<F>-NNN: objetivo, requisito, critério, pré-condições, dados, ação, esperado, tipo, dependências
26. Critérios de aceite individuais (IDs do PRD, sem reescrever)
27. Critérios cross-feature (responsável, momento)
28. Restrições de implementação
29. Riscos e decisões em aberto
30. Entregáveis esperados
