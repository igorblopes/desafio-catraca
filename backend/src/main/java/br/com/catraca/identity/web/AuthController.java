package br.com.catraca.identity.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.CurrentActor;
import br.com.catraca.identity.api.Role;
import br.com.catraca.identity.application.AccountService;
import br.com.catraca.identity.application.AccountView;
import br.com.catraca.identity.application.SessionPrincipal;
import br.com.catraca.shared.error.ApiError;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Rotas internas de identidade (spec §20, CAP-F01-004). A {@link SecurityConfiguration} da FND já
 * exige sessão em {@code /me} e {@code /logout} e CSRF em todo POST; aqui ficam a abertura e o
 * fechamento da sessão.
 */
@RestController
@RequestMapping("/api/auth")
class AuthController {

    /** Nome do cookie de sessão do Tomcat (padrão do servlet container). */
    static final String SESSION_COOKIE = "JSESSIONID";

    private final AccountService accounts;
    private final CurrentActor currentActor;
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    AuthController(AccountService accounts, CurrentActor currentActor) {
        this.accounts = accounts;
        this.currentActor = currentActor;
    }

    /** B-F01-01: cria participante (papel fixo) e já abre a sessão. Campos extras são ignorados. */
    @PostMapping("/register")
    ResponseEntity<AccountView> register(@RequestBody RegisterRequest body, HttpServletRequest request,
                                         HttpServletResponse response) {
        AccountView created = accounts.registerParticipant(body.name(), body.email(), body.password());
        openSession(new SessionPrincipal(created.id(), Role.PARTICIPANT), request, response);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /** B-F01-02: confere as credenciais e abre uma sessão nova (ID trocado). */
    @PostMapping("/login")
    AccountView login(@RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        SessionPrincipal principal = accounts.authenticate(body.email(), body.password());
        openSession(principal, request, response);
        return accounts.find(principal.id()).orElseThrow();
    }

    /** B-F01-03: invalida a sessão no servidor e apaga o cookie. O cookie antigo deixa de valer. */
    @PostMapping("/logout")
    ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        closeSession(request, response);
        return ResponseEntity.noContent().build();
    }

    /** B-F01-04: devolve o ator da sessão; parâmetros e cabeçalhos da requisição são ignorados. */
    @GetMapping("/me")
    ResponseEntity<?> me(HttpServletRequest request, HttpServletResponse response) {
        return currentActor.current()
                .map(Actor::id)
                .flatMap(accounts::find)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> {
                    // Sessão de uma conta que não existe mais: encerra e responde como sem sessão.
                    closeSession(request, response);
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(new ApiError("unauthenticated", "Autenticação necessária."));
                });
    }

    /**
     * Proteção contra fixação de sessão: qualquer sessão anterior é descartada e uma nova é criada
     * só com o id e o papel lidos do banco.
     */
    private void openSession(SessionPrincipal principal, HttpServletRequest request, HttpServletResponse response) {
        HttpSession previous = request.getSession(false);
        if (previous != null) {
            previous.invalidate();
        }
        request.getSession(true);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + principal.role().name()))));
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
    }

    private static void closeSession(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        Cookie expired = new Cookie(SESSION_COOKIE, "");
        expired.setPath(request.getContextPath().isEmpty() ? "/" : request.getContextPath());
        expired.setHttpOnly(true);
        expired.setMaxAge(0);
        expired.setAttribute("SameSite", "Lax");
        response.addCookie(expired);
    }

    record RegisterRequest(String name, String email, String password) {

        @Override
        public String toString() {
            return "RegisterRequest[<omitido>]";
        }
    }

    record LoginRequest(String email, String password) {

        @Override
        public String toString() {
            return "LoginRequest[<omitido>]";
        }
    }
}
