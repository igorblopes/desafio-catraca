package br.com.catraca.identity.api;

import java.util.UUID;

/** Pessoa autenticada. Sempre vem da sessão, nunca do corpo da requisição (C-01). */
public record Actor(UUID id, Role role) {
}
