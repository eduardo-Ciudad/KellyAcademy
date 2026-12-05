package eduar.studymindredacao.adapter.out.security;

import eduar.studymindredacao.domain.exception.LoginGoogleIndisponivelException;
import eduar.studymindredacao.domain.model.IdentidadeGoogle;
import eduar.studymindredacao.domain.port.GoogleTokenVerifierPort;

/** Usado quando GOOGLE_CLIENT_ID está vazio: a API sobe, mas o login com Google responde 503. */
public class LoginGoogleDesligadoAdapter implements GoogleTokenVerifierPort {
    @Override
    public IdentidadeGoogle verificar(String idToken) {
        throw new LoginGoogleIndisponivelException("Login com Google desligado: GOOGLE_CLIENT_ID não configurado");
    }
}
