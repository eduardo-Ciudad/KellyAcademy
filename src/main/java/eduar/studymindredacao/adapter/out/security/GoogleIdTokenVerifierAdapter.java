package eduar.studymindredacao.adapter.out.security;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import eduar.studymindredacao.domain.exception.CredenciaisInvalidasException;
import eduar.studymindredacao.domain.exception.LoginGoogleIndisponivelException;
import eduar.studymindredacao.domain.model.IdentidadeGoogle;
import eduar.studymindredacao.domain.port.GoogleTokenVerifierPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Valida o ID token com a biblioteca oficial do Google: assinatura (chaves públicas do Google, baixadas e
 * guardadas em cache pela própria biblioteca), emissor, audiência (o nosso Client ID) e validade.
 * O token nunca vai para o log.
 */
public class GoogleIdTokenVerifierAdapter implements GoogleTokenVerifierPort {
    private static final Logger log = LoggerFactory.getLogger(GoogleIdTokenVerifierAdapter.class);

    private final GoogleIdTokenVerifier verifier;

    public GoogleIdTokenVerifierAdapter(GoogleIdTokenVerifier verifier) {
        this.verifier = verifier;
    }

    @Override
    public IdentidadeGoogle verificar(String idToken) {
        GoogleIdToken token = validar(idToken);
        if (token == null) {
            throw new CredenciaisInvalidasException();
        }
        GoogleIdToken.Payload payload = token.getPayload();
        try {
            return new IdentidadeGoogle(
                    payload.getSubject(),
                    payload.getEmail(),
                    Boolean.TRUE.equals(payload.getEmailVerified()),
                    payload.get("name") instanceof String nome ? nome : null
            );
        } catch (IllegalArgumentException e) {
            // Token válido mas sem sub ou e-mail (ex.: escopo sem e-mail): não dá para identificar o aluno
            throw new CredenciaisInvalidasException();
        }
    }

    private GoogleIdToken validar(String idToken) {
        try {
            return verifier.verify(idToken);
        } catch (IllegalArgumentException e) {
            // Texto que nem é um JWT
            return null;
        } catch (IOException e) {
            log.warn("Login com Google: falha ao buscar as chaves públicas do Google ({})", e.getClass().getSimpleName());
            throw new LoginGoogleIndisponivelException("Não foi possível validar o login com Google agora", e);
        } catch (GeneralSecurityException e) {
            return null;
        }
    }
}
