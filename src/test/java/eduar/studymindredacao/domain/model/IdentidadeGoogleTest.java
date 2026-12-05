package eduar.studymindredacao.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IdentidadeGoogleTest {
    private static final String SUB = "109876543210987654321";
    private static final String EMAIL = "aluno@gmail.com";

    @Test
    void guardaOsDadosDoGoogle() {
        var identidade = new IdentidadeGoogle(SUB, EMAIL, true, "Ana Souza");

        assertThat(identidade.sub()).isEqualTo(SUB);
        assertThat(identidade.email()).isEqualTo(EMAIL);
        assertThat(identidade.emailVerificado()).isTrue();
        assertThat(identidade.nome()).isEqualTo("Ana Souza");
    }

    @Test
    void normalizaOEmail() {
        var identidade = new IdentidadeGoogle(SUB, "  Aluno@Gmail.COM ", true, null);

        assertThat(identidade.email()).isEqualTo(EMAIL);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejeitaSubAusente(String sub) {
        assertThatThrownBy(() -> new IdentidadeGoogle(sub, EMAIL, true, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sub");
    }

    @Test
    void rejeitaSubMaiorQueAColuna() {
        assertThatThrownBy(() -> new IdentidadeGoogle("1".repeat(256), EMAIL, true, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sub");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void rejeitaEmailAusente(String email) {
        assertThatThrownBy(() -> new IdentidadeGoogle(SUB, email, true, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("email");
    }

    @Test
    void rejeitaEmailMaiorQueAColuna() {
        String longo = "a".repeat(141) + "@gmail.com";

        assertThatThrownBy(() -> new IdentidadeGoogle(SUB, longo, true, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("email");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void nomeEmBrancoViraNulo(String nome) {
        assertThat(new IdentidadeGoogle(SUB, EMAIL, true, nome).nome()).isNull();
    }

    @Test
    void nomeParaContaUsaONomeDoGoogle() {
        assertThat(new IdentidadeGoogle(SUB, EMAIL, true, "  Ana Souza ").nomeParaConta()).isEqualTo("Ana Souza");
    }

    @Test
    void nomeParaContaSemNomeUsaAParteAntesDoArroba() {
        assertThat(new IdentidadeGoogle(SUB, EMAIL, true, null).nomeParaConta()).isEqualTo("aluno");
    }

    @Test
    void nomeParaContaCortaNoLimiteDaTabela() {
        var identidade = new IdentidadeGoogle(SUB, EMAIL, true, "N".repeat(200));

        assertThat(identidade.nomeParaConta()).hasSize(150);
    }

    @Test
    void toStringNaoExpoeOSub() {
        assertThat(new IdentidadeGoogle(SUB, EMAIL, true, null).toString()).doesNotContain(SUB);
    }
}
