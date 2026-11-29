package br.com.catraca.identity.web;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import br.com.catraca.identity.api.PartnerAuthenticator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Autentica {@code /api/partner/**} pela chave do cabeçalho {@code X-Api-Key}, antes de qualquer
 * outra validação. Não é um bean: é criado pela {@link SecurityConfiguration} para valer só na
 * cadeia de parceiros.
 */
class PartnerKeyFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Api-Key";

    private final PartnerAuthenticator partners;

    PartnerKeyFilter(PartnerAuthenticator partners) {
        this.partners = partners;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String key = request.getHeader(HEADER);
        if (key != null && !key.isBlank()) {
            partners.authenticate(key).ifPresent(partner -> {
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(partner, null,
                        List.of(new SimpleGrantedAuthority("ROLE_PARTNER"))));
                SecurityContextHolder.setContext(context);
            });
        }
        chain.doFilter(request, response);
    }
}
