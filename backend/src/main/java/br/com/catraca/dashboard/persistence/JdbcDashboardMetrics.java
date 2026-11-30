package br.com.catraca.dashboard.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import br.com.catraca.dashboard.api.EventMetrics;
import br.com.catraca.events.api.EventStatus;

/**
 * A consulta do painel (ADR-010; F07 spec §4, B-F07-01): <strong>uma única instrução</strong>
 * sobre {@code events} e {@code tickets}, com a posse no {@code WHERE}. Uma instrução vê um único
 * snapshot do PostgreSQL (mesmo em {@code READ COMMITTED}), então os seis números são sempre
 * coerentes entre si: nunca mistura o antes e o depois de uma compra, confirmação, check-in ou
 * cancelamento que comite durante a leitura. Não há lock: a leitura não bloqueia compra,
 * pagamento nem check-in, e não é bloqueada por eles.
 *
 * <p>{@code LEFT JOIN} + {@code GROUP BY e.id}: um evento sem ingressos devolve zeros (não
 * "nenhuma linha"), e cada ingresso entra uma única vez (o join é 1:N pela chave do evento).
 * Os dois canais (vitrine e API) estão na mesma tabela, sem filtro por {@code channel}.
 *
 * <p>Vagas: mesma regra R05 de {@code EventRules.availableSeats} (vitrine e API): cancelado = 0,
 * senão {@code max(0, lotação − ocupadas)}, com ocupadas = {@code pending} + {@code confirmed}
 * (a mesma contagem de {@code TicketOccupancyQuery}). Como a INV-001 garante ocupação ≤ lotação,
 * o limite inferior nunca atua; {@code occupied} e {@code capacity} voltam junto para que o
 * serviço registre a inconsistência se ela um dia aparecer, em vez de escondê-la.
 */
@Component
public class JdbcDashboardMetrics {

    /** Resultado da instrução: os indicadores e os números brutos da regra de vagas. */
    public record Row(EventMetrics metrics, int capacity, int occupied, EventStatus eventStatus) {
    }

    private final JdbcClient jdbc;

    JdbcDashboardMetrics(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Row> find(UUID eventId, UUID organizerId) {
        return jdbc.sql("""
                        select e.status as event_status,
                               e.capacity,
                               count(t.id) filter (where t.status = 'confirmed')                      as confirmed,
                               count(t.id) filter (where t.status = 'pending')                        as pending,
                               count(t.id) filter (where t.status = 'confirmed' and t.checked_in)     as check_ins,
                               count(t.id) filter (where t.status in ('pending', 'confirmed'))        as occupied,
                               case when e.status = :cancelled then 0
                                    else greatest(e.capacity - count(t.id) filter (where t.status in ('pending', 'confirmed')), 0)
                               end                                                                    as available,
                               coalesce(sum(t.price_cents) filter (where t.status = 'confirmed'), 0)  as revenue_cents,
                               count(t.id) filter (where t.status = 'refunded')                       as refunded
                          from events e
                          left join tickets t on t.event_id = e.id
                         where e.id = :eventId and e.organizer_id = :organizerId
                         group by e.id, e.status, e.capacity""")
                .param("cancelled", EventStatus.CANCELLED.value())
                .param("eventId", eventId)
                .param("organizerId", organizerId)
                .query(JdbcDashboardMetrics::map)
                .optional();
    }

    private static Row map(ResultSet rs, int rowNum) throws SQLException {
        EventMetrics metrics = new EventMetrics(
                Math.toIntExact(rs.getLong("confirmed")),
                Math.toIntExact(rs.getLong("pending")),
                Math.toIntExact(rs.getLong("check_ins")),
                Math.toIntExact(rs.getLong("available")),
                rs.getLong("revenue_cents"),
                Math.toIntExact(rs.getLong("refunded")));
        return new Row(metrics, rs.getInt("capacity"), Math.toIntExact(rs.getLong("occupied")),
                EventStatus.fromValue(rs.getString("event_status")));
    }
}
