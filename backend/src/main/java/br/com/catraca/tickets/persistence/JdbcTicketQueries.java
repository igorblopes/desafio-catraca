package br.com.catraca.tickets.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import br.com.catraca.tickets.api.TicketQueries;
import br.com.catraca.tickets.api.TicketView;

@Component
class JdbcTicketQueries implements TicketQueries {

    private static final String SELECT = "select " + TicketRows.COLUMNS + " from tickets";

    private final JdbcClient jdbc;

    JdbcTicketQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<TicketView> findById(UUID ticketId) {
        return jdbc.sql(SELECT + " where id = :id").param("id", ticketId).query(TicketRows::map).optional();
    }

    @Override
    public Optional<TicketView> findByCode(String code) {
        return jdbc.sql(SELECT + " where code = :code").param("code", code).query(TicketRows::map).optional();
    }

    @Override
    public List<TicketView> listByParticipant(UUID participantId) {
        return jdbc.sql(SELECT + " where participant_id = :participantId order by created_at desc, id")
                .param("participantId", participantId)
                .query(TicketRows::map)
                .list();
    }
}
