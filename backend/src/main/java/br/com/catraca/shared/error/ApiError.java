package br.com.catraca.shared.error;

/**
 * Corpo de erro das rotas internas: {@code {"error": "<codigo>", "message": "<texto>"}}. A API de
 * parceiros tem formato próprio e fixo ({@code {"error": "<codigo>"}}).
 *
 * @param error código estável do erro
 * @param message texto para a interface, sem detalhe interno
 */
public record ApiError(String error, String message) {
}
