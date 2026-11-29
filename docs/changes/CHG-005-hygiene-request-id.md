# CHG-005 — GATE-14: ids de requisição não contam como número de cartão

| Campo | Valor |
|---|---|
| Data (UTC) / autor (papel) | 2026-11-29 · agente implementador da F03, a conferir pelo mantenedor no PR |
| Motivação | Na execução `20261129t195330z-b23269` (máquina do mantenedor, árvore limpa, `feature/F03-purchases`), todos os gates passaram exceto o GATE-14 com 1 achado de "sequência de 16 dígitos". Os logs dos serviços e dos testes trazem em quase toda linha o `requestId` da FND: 32 hexadecimais aleatórios (`$request_id` do Nginx ou gerado pelo `RequestIdFilter`). Cada id tem ~0,15% de chance de conter exatamente 16 dígitos seguidos (simulação com 2 milhões de ids); com as centenas de requisições que a F03 acrescentou (compras, concorrência, E2E e ASYNC-07), a chance de pelo menos um falso positivo por execução passou a ser alta. Nenhum código da F03 loga número de cartão: só `card_last4`, ids, canal, preço e atraso |
| Artefatos afetados | `scripts/gates.sh` (bloco do GATE-14); `docs/development/quality-gates.md` (linha do GATE-14) |
| Mudança | Antes da busca, tokens de **exatamente 32 hexadecimais minúsculos** delimitados por caracteres não hexadecimais viram `<request-id>`. A busca de 16 dígitos, a exclusão já existente de linhas com hash de 64 hexadecimais e a verificação de senhas continuam iguais. O registro do achado passa a dizer arquivo, linha e só os 4 últimos dígitos, para diagnóstico sem expor o número |
| Compatibilidade | Mais restrito em diagnóstico e igual em cobertura: um número de cartão em qualquer forma usual (cercado por espaço, aspas, `=`, `:`, vírgula) continua reprovando. Só deixaria de ser detectado um cartão colado a outros 16 caracteres hexadecimais formando um token de 32, o que não é uma forma real de registro |
| Verificação | Autoteste manual do trecho: id com 16 dígitos internos não reprova; `cardNumber=4000000000000001` e um cartão ao lado de um id reprovam (ambos aparecem mascarados). Logs da execução `20261129t193706z-96d6ae`: 0 achados. ShellCheck 0.11.0 sem avisos |
| Critérios reduzidos | nenhum |
| Aprovação necessária | mantenedor (revisão do PR da F03) |
