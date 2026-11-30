package br.com.catraca.dashboard.web;

import java.util.Optional;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import br.com.catraca.dashboard.api.DashboardQuery;
import br.com.catraca.dashboard.api.EventMetrics;
import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.CurrentActor;
import br.com.catraca.identity.api.Role;
import br.com.catraca.shared.error.ApiError;

/**
 * Painel do evento (F07 spec §20). O papel ORGANIZER já é exigido pelo prefixo
 * {@code /api/organizer/**} da {@code SecurityConfiguration} (401 sem sessão, 403 participante; a
 * chave de parceiro não autentica a rota); o ator vem sempre da sessão e a posse está no
 * {@code WHERE} da consulta. Evento alheio, inexistente ou id malformado: 404 {@code not_found},
 * sem nenhum número. A resposta só tem os seis agregados (nenhum dado de comprador) e não pode
 * ser guardada em cache ({@code no-store}): recarregar a página sempre lê o estado atual.
 */
@RestController
class DashboardController {

    private final DashboardQuery dashboard;
    private final CurrentActor currentActor;

    DashboardController(DashboardQuery dashboard, CurrentActor currentActor) {
        this.dashboard = dashboard;
        this.currentActor = currentActor;
    }

    /** Corpo da resposta (F07 spec §20). */
    record DashboardResponse(int confirmed, int pending, int checkIns, int availableSeats, long revenueCents,
            int refunded) {

        static DashboardResponse of(EventMetrics m) {
            return new DashboardResponse(m.confirmed(), m.pending(), m.checkIns(), m.availableSeats(),
                    m.revenueCents(), m.refunded());
        }
    }

    @GetMapping("/api/organizer/events/{eventId}/dashboard")
    ResponseEntity<?> dashboard(@PathVariable String eventId) {
        Actor actor = currentActor.require(Role.ORGANIZER);
        Optional<EventMetrics> metrics = parse(eventId).flatMap(id -> dashboard.metrics(id, actor.id()));
        if (metrics.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).cacheControl(CacheControl.noStore())
                    .body(new ApiError("not_found", "Evento não encontrado."));
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(DashboardResponse.of(metrics.get()));
    }

    /** Id malformado é tratado como evento inexistente (404), nunca como 400/500. */
    private static Optional<UUID> parse(String raw) {
        try {
            UUID id = UUID.fromString(raw);
            return id.toString().equalsIgnoreCase(raw) ? Optional.of(id) : Optional.empty();
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
