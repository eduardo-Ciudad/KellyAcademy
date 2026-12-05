package eduar.studymindredacao.domain.port;

import eduar.studymindredacao.domain.model.IdentidadeGoogle;

public interface GoogleTokenVerifierPort {
    /**
     * Confere assinatura, emissor, audiência (o Client ID da Kelly Academy) e validade do ID token.
     *
     * @throws eduar.studymindredacao.domain.exception.CredenciaisInvalidasException token inválido, vencido ou de outro app
     * @throws eduar.studymindredacao.domain.exception.LoginGoogleIndisponivelException login com Google desligado ou Google fora do ar
     */
    IdentidadeGoogle verificar(String idToken);
}
