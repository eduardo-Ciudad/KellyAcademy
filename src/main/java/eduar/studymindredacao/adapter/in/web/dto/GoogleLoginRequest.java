package eduar.studymindredacao.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** credential = ID token (JWT) entregue pelo botão do Google. Um ID token real tem por volta de 1 a 2 KB. */
public record GoogleLoginRequest(@NotBlank @Size(max = 4096) String credential) {
    @Override
    public String toString() {
        return "GoogleLoginRequest[credential=***]";
    }
}
