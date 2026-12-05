package eduar.studymindredacao.adapter.out.security;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.json.webtoken.JsonWebSignature;
import eduar.studymindredacao.domain.exception.CredenciaisInvalidasException;
import eduar.studymindredacao.domain.exception.LoginGoogleIndisponivelException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.security.GeneralSecurityException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A biblioteca do Google fica mockada: aqui só se testa a tradução do resultado dela para o domínio. */
class GoogleIdTokenVerifierAdapterTest {
    private static final String TOKEN = "id-token";

    private GoogleIdTokenVerifier verifier;
    private GoogleIdTokenVerifierAdapter adapter;

    @BeforeEach
    void setUp() {
        verifier = mock(GoogleIdTokenVerifier.class);
        adapter = new GoogleIdTokenVerifierAdapter(verifier);
    }

    private static GoogleIdToken tokenCom(GoogleIdToken.Payload payload) {
        return new GoogleIdToken(new JsonWebSignature.Header(), payload, new byte[0], new byte[0]);
    }

    private static GoogleIdToken.Payload payloadCompleto() {
        var payload = new GoogleIdToken.Payload()
                .setSubject("1098765")
                .setEmail("Aluno@Gmail.com")
                .setEmailVerified(true);
        payload.set("name", "Ana Souza");
        return payload;
    }

    @Test
    void tokenValidoViraIdentidade() throws Exception {
        when(verifier.verify(TOKEN)).thenReturn(tokenCom(payloadCompleto()));

        var identidade = adapter.verificar(TOKEN);

        assertThat(identidade.sub()).isEqualTo("1098765");
        assertThat(identidade.email()).isEqualTo("aluno@gmail.com");
        assertThat(identidade.emailVerificado()).isTrue();
        assertThat(identidade.nome()).isEqualTo("Ana Souza");
    }

    @Test
    void emailVerifiedAusenteContaComoNaoVerificado() throws Exception {
        when(verifier.verify(TOKEN)).thenReturn(tokenCom(payloadCompleto().setEmailVerified(null)));

        assertThat(adapter.verificar(TOKEN).emailVerificado()).isFalse();
    }

    @Test
    void semNomeFicaNulo() throws Exception {
        var payload = payloadCompleto();
        payload.remove("name");
        when(verifier.verify(TOKEN)).thenReturn(tokenCom(payload));

        assertThat(adapter.verificar(TOKEN).nome()).isNull();
    }

    @Test
    void tokenRecusadoPeloGoogleViraCredenciaisInvalidas() throws Exception {
        when(verifier.verify(TOKEN)).thenReturn(null);

        assertThatThrownBy(() -> adapter.verificar(TOKEN)).isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    void textoQueNaoEJwtViraCredenciaisInvalidas() throws Exception {
        when(verifier.verify(TOKEN)).thenThrow(new IllegalArgumentException("formato inválido"));

        assertThatThrownBy(() -> adapter.verificar(TOKEN)).isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    void assinaturaInvalidaViraCredenciaisInvalidas() throws Exception {
        when(verifier.verify(TOKEN)).thenThrow(new GeneralSecurityException("assinatura"));

        assertThatThrownBy(() -> adapter.verificar(TOKEN)).isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    void tokenSemEmailViraCredenciaisInvalidas() throws Exception {
        when(verifier.verify(TOKEN)).thenReturn(tokenCom(payloadCompleto().setEmail(null)));

        assertThatThrownBy(() -> adapter.verificar(TOKEN)).isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    void falhaAoBuscarAsChavesDoGoogleViraIndisponivel() throws Exception {
        when(verifier.verify(TOKEN)).thenThrow(new IOException("sem rede"));

        assertThatThrownBy(() -> adapter.verificar(TOKEN)).isInstanceOf(LoginGoogleIndisponivelException.class);
    }

    @Test
    void adapterDesligadoSempreRespondeIndisponivel() {
        assertThatThrownBy(() -> new LoginGoogleDesligadoAdapter().verificar(TOKEN))
                .isInstanceOf(LoginGoogleIndisponivelException.class);
    }
}
