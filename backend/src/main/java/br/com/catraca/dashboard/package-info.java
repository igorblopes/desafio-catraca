/**
 * Módulo {@code dashboard}: indicadores do painel (somente leitura)
 *
 * <p>Feature dona: F07. Pode depender de: events, identity, shared.
 *
 * <p>Única exceção de leitura de tabelas alheias ({@code events} e {@code tickets}),
 * integration-contracts.md §1 e ADR-010: o módulo não tem tabela própria e nunca escreve.
 * Detalhes: docs/architecture.md §10 e §18, docs/development/conventions.md §5.
 */
package br.com.catraca.dashboard;
