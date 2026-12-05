package eduar.studymindredacao.domain.model;

import java.util.Locale;

public record IdentidadeGoogle(String sub, String email, boolean emailVerificado, String nome) {
    static final int TAMANHO_MAXIMO_SUB = 255;
    static final int TAMANHO_MAXIMO_EMAIL = 150;
    static final int TAMANHO_MAXIMO_NOME = 150;

    public IdentidadeGoogle {
        Validacoes.validarTextoObrigatorio(sub, "sub", TAMANHO_MAXIMO_SUB);
        Validacoes.validarTextoObrigatorio(email, "email", TAMANHO_MAXIMO_EMAIL);
        email = email.trim().toLowerCase(Locale.ROOT);
        nome = nome == null || nome.isBlank() ? null : nome.trim();
    }

    /** Nome da conta nova: o do Google ou, sem ele, a parte antes do @. Cortado no limite da tabela. */
    public String nomeParaConta() {
        String base = nome != null ? nome : email.substring(0, email.indexOf('@') > 0 ? email.indexOf('@') : email.length());
        return base.length() > TAMANHO_MAXIMO_NOME ? base.substring(0, TAMANHO_MAXIMO_NOME).trim() : base;
    }

    @Override
    public String toString() {
        return "IdentidadeGoogle[sub=***, email=" + email + ", emailVerificado=" + emailVerificado + "]";
    }
}
