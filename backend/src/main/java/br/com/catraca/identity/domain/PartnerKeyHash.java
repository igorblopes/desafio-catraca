package br.com.catraca.identity.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Hash da chave de parceiro gravado em {@code partner_credentials.key_hash}: SHA-256 em
 * hexadecimal minúsculo (64 caracteres). A chave é um segredo aleatório de alta entropia, não uma
 * senha escolhida por pessoa, por isso um hash rápido é adequado (security.md §3).
 */
public final class PartnerKeyHash {

    private PartnerKeyHash() {
    }

    public static String of(String rawKey) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawKey.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível na JVM", e);
        }
    }
}
