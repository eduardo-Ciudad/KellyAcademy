package eduar.studymindredacao.domain.exception;

public class LoginGoogleIndisponivelException extends RuntimeException {
    public LoginGoogleIndisponivelException(String mensagem) {
        super(mensagem);
    }

    public LoginGoogleIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
