# <FXX> — <Nome da feature> · Contrato de avaliação

| Campo | Valor |
|---|---|
| Feature / Wave | <FXX> / <Wn> |
| Versão do contrato | 0.1.0 |
| PRD / Spec | PRD §<n>, §25.<x>, §26.<y> / [spec.md](spec.md) |

Seções obrigatórias:

1. Identificação da feature
2. Objetivo da avaliação
3. Versão do contrato
4. Referências ao PRD
5. Referências à spec
6. Escopo da avaliação (o que entra e o que fica para outros contratos)
7. Pré-requisitos (dependências integradas, commit, branch)
8. Ambiente necessário (PROC-ENV; comandos [PLANEJADO])
9. Configurações (variáveis, perfil padrão × `test`)
10. Dados de teste (seed e dados criados pelo avaliador)
11. Procedimentos de preparação
12. Itens verificáveis (formato abaixo)
13. Evidências obrigatórias
14. Mapeamento dos critérios individuais (Critério | Regra | Item | Evidência | Momento)
15. Mapeamento dos critérios cross-feature
16. Estratégia de avaliação independente
17. Regras de veredito ([README §4](../features/README.md#4-regras-comuns-de-avaliação) e específicas)
18. Tratamento de impedimentos
19. Critérios de aprovação
20. Modelo de relatório ([evaluation-report-template.md](evaluation-report-template.md))
21. Procedimentos de reavaliação

## Formato de item

#### CT-<F>-NNN — <Nome>

| Campo | Conteúdo |
|---|---|
| Tipo | funcional · integração · segurança · concorrência · assíncrono · documental |
| Obrigatoriedade | Obrigatório · Comp |
| Critérios | AC-, XAC-, AC-ENG- |
| Regras | RXX |
| Dependências | CAP-, features |
| Pré-condições | estado inicial |
| Dados | valores |
| Procedimento | passos numerados e objetivos |
| Resultado esperado | comportamento observável |
| Reprovação | o que caracteriza FAIL |
| Evidências | arquivos e saídas |
| Momento | feature (Wn) · IC-W4 · W5 · W6 · HML |
| Limpeza | |
| Veredito | _reservado ao avaliador_ |
