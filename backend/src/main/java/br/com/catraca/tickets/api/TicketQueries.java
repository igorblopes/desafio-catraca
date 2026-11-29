package br.com.catraca.tickets.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Leitura de ingressos (C-09). Não filtra por dono: o adaptador HTTP restringe o participante
 * aos próprios ingressos (INV-014).
 */
public interface TicketQueries {

    Optional<TicketView> findById(UUID ticketId);

    Optional<TicketView> findByCode(String code);

    /** Do mais recente para o mais antigo. */
    List<TicketView> listByParticipant(UUID participantId);

    /**
     * Todos os ingressos do evento, de qualquer canal e status, do mais antigo para o mais recente
     * (F03; aditivo). Sem filtro de posse: autorização é do chamador.
     */
    List<TicketView> listByEvent(UUID eventId);
}
