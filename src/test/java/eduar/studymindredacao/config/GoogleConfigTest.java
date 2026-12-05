package eduar.studymindredacao.config;

import eduar.studymindredacao.adapter.out.security.GoogleIdTokenVerifierAdapter;
import eduar.studymindredacao.adapter.out.security.LoginGoogleDesligadoAdapter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GoogleConfigTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void semClientIdOLoginComGoogleFicaDesligado(String clientId) {
        assertThat(GoogleConfig.criar(clientId)).isInstanceOf(LoginGoogleDesligadoAdapter.class);
    }

    @Test
    void comClientIdUsaOVerificadorDoGoogle() {
        assertThat(GoogleConfig.criar(" 123-abc.apps.googleusercontent.com "))
                .isInstanceOf(GoogleIdTokenVerifierAdapter.class);
    }

    @Test
    void clientSecretNoLugarDoClientIdNaoSobe() {
        assertThatThrownBy(() -> GoogleConfig.criar("GOCSPX-segredo"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("GOOGLE_CLIENT_ID")
                .hasMessageNotContaining("GOCSPX-segredo");
    }
}
