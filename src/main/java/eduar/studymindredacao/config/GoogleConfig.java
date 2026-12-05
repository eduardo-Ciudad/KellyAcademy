package eduar.studymindredacao.config;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import eduar.studymindredacao.adapter.out.security.GoogleIdTokenVerifierAdapter;
import eduar.studymindredacao.adapter.out.security.LoginGoogleDesligadoAdapter;
import eduar.studymindredacao.domain.port.GoogleTokenVerifierPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class GoogleConfig {
    static final String SUFIXO_CLIENT_ID = ".apps.googleusercontent.com";

    @Bean
    GoogleTokenVerifierPort googleTokenVerifierPort(@Value("${google.client-id:}") String clientId) {
        return criar(clientId);
    }

    static GoogleTokenVerifierPort criar(String clientId) {
        String id = clientId == null ? "" : clientId.strip();
        if (id.isEmpty()) {
            return new LoginGoogleDesligadoAdapter();
        }
        // Pega o erro comum de colar o client secret (GOCSPX-...) ou outro valor no lugar do Client ID
        if (!id.endsWith(SUFIXO_CLIENT_ID)) {
            throw new IllegalStateException(
                    "Configuração inválida, a API não vai subir. Corrija no .env:\n- GOOGLE_CLIENT_ID deve terminar em "
                            + SUFIXO_CLIENT_ID + " (é o Client ID, não o client secret)"
            );
        }
        var verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(List.of(id))
                .build();
        return new GoogleIdTokenVerifierAdapter(verifier);
    }
}
