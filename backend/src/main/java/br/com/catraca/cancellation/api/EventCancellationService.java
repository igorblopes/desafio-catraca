package br.com.catraca.cancellation.api;

import java.util.Optional;
import java.util.UUID;

import br.com.catraca.identity.api.Actor;

/**
 * Cancelamento irreversível de evento publicado (CAP-F06-001; R11; F06 spec §12, §19).
 *
 * <p>Abre a própria transação (T-11): lock exclusivo do evento com o dono no {@code WHERE},
 * {@code published -> cancelled} e, no mesmo commit, {@code pending -> cancelled} e
 * {@code confirmed -> refunded}. O evento é considerado cancelado no commit; o resultado só é
 * devolvido depois dele.
 */
public interface EventCancellationService {

    /**
     * @param eventId evento a cancelar
     * @param actor organizador da sessão (nunca do corpo da requisição)
     * @return vazio se o evento não existe ou é de outro organizador (404); caso contrário,
     *         {@link CancellationResult.Cancelled} ou {@link CancellationResult.NotCancellable}
     * @throws org.springframework.security.access.AccessDeniedException se o ator não é organizador
     */
    Optional<CancellationResult> cancel(UUID eventId, Actor actor);
}
