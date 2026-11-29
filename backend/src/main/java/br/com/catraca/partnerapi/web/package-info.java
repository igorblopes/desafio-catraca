/**
 * Adaptador HTTP do contrato fixo {@code /api/partner/*} (F04): controller, DTOs próprios e o
 * único {@code PartnerErrorMapper}. Sem persistência, sem transação e sem acesso a
 * {@code payments} (ADR-009; AC-F04-016).
 */
package br.com.catraca.partnerapi.web;
