package br.com.catraca.events.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Ponto único de serialização por evento (C-04; concurrency.md P1–P9; FND spec §19).
 *
 * <p>Todo método <strong>exige uma transação ativa do chamador</strong> (senão
 * {@link IllegalStateException}), aplica {@code lock_timeout} de 5 s e mantém o lock até o
 * commit ou rollback. Evento ausente (ou de outro organizador, nas variantes "owned") devolve
 * {@link Optional#empty()}. Nenhum outro módulo emite {@code FOR UPDATE}/{@code FOR SHARE} sobre
 * {@code events}.
 */
public interface EventLocks {

    /** Lock exclusivo (P2): compra, lotação, preço, edição, publicação e cancelamento. */
    Optional<EventSnapshot> lockForUpdate(UUID eventId);

    /** Lock compartilhado (P3): resultado de pagamento e check-in. */
    Optional<EventSnapshot> lockForShare(UUID eventId);

    Optional<EventSnapshot> lockOwnedForUpdate(UUID eventId, UUID organizerId);

    Optional<EventSnapshot> lockOwnedForShare(UUID eventId, UUID organizerId);
}
