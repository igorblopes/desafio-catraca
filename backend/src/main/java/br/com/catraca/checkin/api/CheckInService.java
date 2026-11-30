package br.com.catraca.checkin.api;

import java.util.Optional;
import java.util.UUID;

import br.com.catraca.identity.api.Actor;

/**
 * Check-in de participantes (CAP-F05-001; C-12; F05 spec §19).
 *
 * <p>Abre a própria transação (T-10): lock compartilhado do evento com o dono no {@code WHERE},
 * precedência R10 sobre os dados lidos sob esse lock e {@code TicketLifecycle.markCheckedIn}
 * condicional. Não pode ser chamado dentro de outra transação: o resultado
 * {@link CheckInOutcome#ENTRY_ALLOWED} só é devolvido depois do commit.
 */
public interface CheckInService {

    /**
     * @param eventId evento da página de gestão
     * @param code código informado (normalizado aqui: espaços nas pontas removidos e maiúsculas)
     * @param actor ator da sessão; precisa ser organizador
     * @return vazio quando o evento não existe ou não é do ator (404, antes da precedência);
     *     senão a saída da R10
     * @throws IllegalArgumentException se {@code code} estiver vazio ou tiver mais de 32 caracteres
     * @throws org.springframework.security.access.AccessDeniedException se o ator não for organizador
     */
    Optional<CheckInResult> checkIn(UUID eventId, String code, Actor actor);
}
