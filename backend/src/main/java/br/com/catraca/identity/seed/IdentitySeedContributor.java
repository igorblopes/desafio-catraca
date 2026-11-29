package br.com.catraca.identity.seed;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import br.com.catraca.identity.api.Role;
import br.com.catraca.identity.domain.EmailAddress;
import br.com.catraca.identity.domain.PartnerKeyHash;
import br.com.catraca.identity.domain.UserAccount;
import br.com.catraca.identity.persistence.JdbcPartnerCredentials;
import br.com.catraca.identity.persistence.JdbcUserAccounts;
import br.com.catraca.shared.seed.SeedContributor;

/**
 * Contas e chave de desenvolvimento (CAP-F01-005; AC-ENG-005, AC-ENG-006): Organizador A,
 * Organizador B, Participante e "Parceiro Demo" (ativo).
 *
 * <p>Idempotência: {@code INSERT ... ON CONFLICT DO NOTHING} pela chave natural (e-mail; nome e
 * hash do parceiro). Uma linha que já existe nunca é alterada nem apagada: o id, o papel, o hash e
 * o estado ativo ficam como estavam, e contas cadastradas pelo uso não são tocadas.
 *
 * <p>Divergência (ex.: {@code CATRACA_SEED_PASSWORD} mudou depois da primeira subida, ou uma conta
 * da seed tem outro papel): a seed <b>não corrige</b> a linha; registra
 * {@code catraca.seed contributor=identity divergence=...} sem segredo nenhum. Para recriar as
 * contas com os valores novos: {@code ./scripts/reset.sh --yes} e {@code ./scripts/up.sh}.
 */
@Component
@Order(100)
class IdentitySeedContributor implements SeedContributor {

    static final String PARTNER_NAME = "Parceiro Demo";

    /** Contas fixas da seed. E-mails documentados no README (seção "Contas de desenvolvimento"). */
    static final List<SeedAccount> ACCOUNTS = List.of(
            new SeedAccount("Organizador A", "organizador.a@catraca.test", Role.ORGANIZER),
            new SeedAccount("Organizador B", "organizador.b@catraca.test", Role.ORGANIZER),
            new SeedAccount("Participante", "participante@catraca.test", Role.PARTICIPANT));

    private static final Logger log = LoggerFactory.getLogger(IdentitySeedContributor.class);

    private final JdbcUserAccounts users;
    private final JdbcPartnerCredentials partners;
    private final PasswordEncoder passwords;
    private final String password;
    private final String partnerKey;

    IdentitySeedContributor(JdbcUserAccounts users, JdbcPartnerCredentials partners, PasswordEncoder passwords,
                            @Value("${catraca.seed.password}") String password,
                            @Value("${catraca.seed.partner-key}") String partnerKey) {
        if (password == null || password.length() < 8) {
            throw new IllegalStateException("CATRACA_SEED_PASSWORD precisa ter ao menos 8 caracteres");
        }
        if (partnerKey == null || partnerKey.length() < 16) {
            throw new IllegalStateException("CATRACA_SEED_PARTNER_KEY precisa ter ao menos 16 caracteres");
        }
        this.users = users;
        this.partners = partners;
        this.passwords = passwords;
        this.password = password;
        this.partnerKey = partnerKey;
    }

    @Override
    public String name() {
        return "identity";
    }

    @Override
    public void seed() {
        int created = 0;
        for (SeedAccount seed : ACCOUNTS) {
            String email = EmailAddress.normalize(seed.email());
            UserAccount candidate = new UserAccount(UUID.randomUUID(), seed.name(), email, passwords.encode(password),
                    seed.role());
            if (users.insertIfAbsent(candidate)) {
                created++;
            } else {
                checkExisting(seed, email);
            }
        }
        String keyHash = PartnerKeyHash.of(partnerKey);
        boolean partnerCreated = partners.insertIfAbsent(UUID.randomUUID(), PARTNER_NAME, keyHash);
        if (!partnerCreated) {
            partners.findByName(PARTNER_NAME).ifPresentOrElse(p -> {
                if (!p.keyHash().equals(keyHash)) {
                    log.warn("catraca.seed contributor=identity divergence=partner_key_changed partner=\"{}\" "
                            + "detail=\"linha mantida; rode reset.sh para aplicar a chave nova\"", PARTNER_NAME);
                } else if (!p.active()) {
                    log.warn("catraca.seed contributor=identity divergence=partner_inactive partner=\"{}\" "
                            + "detail=\"linha mantida inativa\"", PARTNER_NAME);
                }
            }, () -> log.warn("catraca.seed contributor=identity divergence=partner_key_in_use "
                    + "detail=\"a chave já pertence a outro parceiro; nenhuma linha criada\""));
        }
        log.info("catraca.seed contributor=identity users_created={} users_expected={} partner_created={}",
                created, ACCOUNTS.size(), partnerCreated);
    }

    private void checkExisting(SeedAccount seed, String email) {
        users.findByEmail(email).ifPresent(existing -> {
            if (existing.role() != seed.role()) {
                log.warn("catraca.seed contributor=identity divergence=role account=\"{}\" expected={} actual={} "
                        + "detail=\"linha mantida\"", seed.name(), seed.role(), existing.role());
            } else if (!passwords.matches(password, existing.passwordHash())) {
                log.warn("catraca.seed contributor=identity divergence=password_changed account=\"{}\" "
                        + "detail=\"senha anterior mantida; rode reset.sh para aplicar a nova\"", seed.name());
            }
        });
    }

    /** Conta fixa da seed. */
    record SeedAccount(String name, String email, Role role) {
    }
}
