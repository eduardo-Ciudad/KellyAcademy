package eduar.studymindredacao.adapter.in.web;

import eduar.studymindredacao.adapter.in.web.security.TentativasExcedidasException;
import eduar.studymindredacao.domain.exception.AssinaturaExistenteException;
import eduar.studymindredacao.domain.exception.SemClientePagamentoException;
import eduar.studymindredacao.domain.exception.AvaliacaoIAException;
import eduar.studymindredacao.domain.exception.CadastroFechadoException;
import eduar.studymindredacao.domain.exception.CredenciaisInvalidasException;
import eduar.studymindredacao.domain.exception.EmailJaCadastradoException;
import eduar.studymindredacao.domain.exception.EmailNaoVerificadoException;
import eduar.studymindredacao.domain.exception.ImagemInvalidaException;
import eduar.studymindredacao.domain.exception.ImagemNaoReconhecidaException;
import eduar.studymindredacao.domain.exception.AcaoAdminConflitoException;
import eduar.studymindredacao.domain.exception.AcessoAdminNegadoException;
import eduar.studymindredacao.domain.exception.ConcessaoProConflitoException;
import eduar.studymindredacao.domain.exception.LimiteAtingidoException;
import eduar.studymindredacao.domain.exception.LimiteTemasPersonalizadosException;
import eduar.studymindredacao.domain.exception.ReenvioMuitoRecenteException;
import eduar.studymindredacao.domain.exception.UsuarioNaoEncontradoException;
import eduar.studymindredacao.domain.exception.LimiteGlobalAtingidoException;
import eduar.studymindredacao.domain.exception.LoginGoogleIndisponivelException;
import eduar.studymindredacao.domain.exception.PagamentoIndisponivelException;
import eduar.studymindredacao.domain.exception.RecursoExclusivoProException;
import eduar.studymindredacao.domain.exception.RedacaoNaoEncontradaException;
import eduar.studymindredacao.domain.exception.RepertorioNaoEncontradoException;
import eduar.studymindredacao.domain.exception.SenhaAtualIncorretaException;
import eduar.studymindredacao.domain.exception.TemaNaoAdicionavelException;
import eduar.studymindredacao.domain.exception.TemaNaoEncontradoException;
import eduar.studymindredacao.domain.exception.TokenInvalidoException;
import eduar.studymindredacao.domain.exception.TranscricaoIAException;
import eduar.studymindredacao.domain.exception.WebhookInvalidoException;
import eduar.studymindredacao.domain.julia.JuliaIndisponivelException;
import eduar.studymindredacao.domain.julia.LimiteJuliaExcedidoException;
import eduar.studymindredacao.domain.julia.PerguntaInvalidaException;
import eduar.studymindredacao.domain.julia.RedacaoSemCorrecaoException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    static final String CODIGO_EMAIL_NAO_VERIFICADO = "EMAIL_NAO_VERIFICADO";
    static final String CODIGO_TOKEN_INVALIDO = "TOKEN_INVALIDO";
    static final String CODIGO_SENHA_ATUAL_INCORRETA = "SENHA_ATUAL_INCORRETA";
    static final String CODIGO_ASSINATURA_EXISTENTE = "ASSINATURA_EXISTENTE";
    static final String CODIGO_PAGAMENTO_INDISPONIVEL = "PAGAMENTO_INDISPONIVEL";
    static final String CODIGO_LOGIN_GOOGLE_INDISPONIVEL = "LOGIN_GOOGLE_INDISPONIVEL";
    static final String CODIGO_SEM_CLIENTE_PAGAMENTO = "SEM_CLIENTE_PAGAMENTO";
    static final String CODIGO_PLANO_PRO = "PLANO_PRO_NECESSARIO";
    static final String CODIGO_JULIA_SEM_CORRECAO = "JULIA_SEM_CORRECAO";
    static final String CODIGO_JULIA_LIMITE_CONVERSA = "JULIA_LIMITE_CONVERSA";
    static final String CODIGO_JULIA_LIMITE_DIARIO = "JULIA_LIMITE_DIARIO";
    static final String CODIGO_JULIA_LIMITE_GLOBAL = "JULIA_LIMITE_GLOBAL";
    static final String CODIGO_JULIA_INDISPONIVEL = "JULIA_INDISPONIVEL";
    static final String CODIGO_LIMITE_TEMAS_PERSONALIZADOS = "LIMITE_TEMAS_PERSONALIZADOS";
    static final String MENSAGEM_JULIA_INDISPONIVEL =
            "A Júlia não conseguiu responder agora. Sua pergunta não foi descontada. Tente novamente em instantes.";

    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validacao(MethodArgumentNotValidException ex) {
        Map<String, String> erros = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(erro -> erros.putIfAbsent(erro.getField(), erro.getDefaultMessage()));

        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Dados inválidos");
        problema.setProperty("erros", erros);
        return problema;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail corpoInvalido(HttpMessageNotReadableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail argumentoInvalido(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(TemaNaoAdicionavelException.class)
    public ProblemDetail temaNaoAdicionavel(TemaNaoAdicionavelException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ProblemDetail credenciaisInvalidas(CredenciaisInvalidasException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(EmailJaCadastradoException.class)
    public ProblemDetail emailJaCadastrado(EmailJaCadastradoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    // Cobre corrida entre dois cadastros simultâneos com o mesmo e-mail (UNIQUE no banco)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail conflitoDeDados(DataIntegrityViolationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Os dados conflitam com um registro existente");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail parametroInvalido(MethodArgumentTypeMismatchException ex) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Parâmetro '" + ex.getName() + "' com formato inválido"
        );
    }

    @ExceptionHandler({
            TemaNaoEncontradoException.class,
            RedacaoNaoEncontradaException.class,
            RepertorioNaoEncontradoException.class,
            UsuarioNaoEncontradoException.class
    })
    public ProblemDetail naoEncontrado(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // ---------- painel admin ----------

    // Role do JWT dizia ADMIN, mas no banco a conta não é mais admin
    @ExceptionHandler(AcessoAdminNegadoException.class)
    public ProblemDetail acessoAdminNegado(AcessoAdminNegadoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler({ConcessaoProConflitoException.class, AcaoAdminConflitoException.class})
    public ProblemDetail conflitoAdmin(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(ReenvioMuitoRecenteException.class)
    public ResponseEntity<ProblemDetail> reenvioMuitoRecente(ReenvioMuitoRecenteException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getSegundosParaTentar()))
                .body(problema);
    }

    // 429 + Retry-After com os segundos até o limite zerar (meia-noite ou dia 1º, no fuso da aplicação)
    @ExceptionHandler(LimiteAtingidoException.class)
    public ResponseEntity<ProblemDetail> limiteAtingido(LimiteAtingidoException ex) {
        OffsetDateTime agora = OffsetDateTime.now(clock);
        OffsetDateTime renovaEm = ex.getPeriodo().renovaEm(agora, clock.getZone());
        long segundos = Math.max(1, Duration.between(agora, renovaEm).toSeconds());

        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        problema.setProperty("limite", ex.getLimite());
        problema.setProperty("recurso", ex.getRecurso().name());
        problema.setProperty("periodo", ex.getPeriodo().name());
        problema.setProperty("renovaEm", renovaEm.toString());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(segundos))
                .body(problema);
    }

    // Tema digitado: 429 + Retry-After até a meia-noite; o código separa este 429 do limite de correções
    @ExceptionHandler(LimiteTemasPersonalizadosException.class)
    public ResponseEntity<ProblemDetail> limiteTemasPersonalizados(LimiteTemasPersonalizadosException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        problema.setProperty("codigo", CODIGO_LIMITE_TEMAS_PERSONALIZADOS);
        problema.setProperty("limite", ex.getLimite());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(segundosAteAmanha()))
                .body(problema);
    }

    // Teto do sistema: 503 (indisponível hoje para todos), não 429, que o front trata como limite do aluno
    @ExceptionHandler(LimiteGlobalAtingidoException.class)
    public ResponseEntity<ProblemDetail> limiteGlobal(LimiteGlobalAtingidoException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        problema.setProperty("recurso", ex.getRecurso().name());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(segundosAteAmanha()))
                .body(problema);
    }

    @ExceptionHandler(TentativasExcedidasException.class)
    public ResponseEntity<ProblemDetail> tentativasExcedidas(TentativasExcedidasException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getSegundosParaTentarDeNovo()))
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage()));
    }

    // Senha certa, e-mail ainda não confirmado: o código separa este 403 do cadastro fechado e o front oferece reenviar
    @ExceptionHandler(EmailNaoVerificadoException.class)
    public ProblemDetail emailNaoVerificado(EmailNaoVerificadoException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        problema.setProperty("codigo", CODIGO_EMAIL_NAO_VERIFICADO);
        return problema;
    }

    // Inexistente, expirado ou já usado: mesma resposta, para não ajudar quem testa tokens
    @ExceptionHandler(TokenInvalidoException.class)
    public ProblemDetail tokenInvalido(TokenInvalidoException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problema.setProperty("codigo", CODIGO_TOKEN_INVALIDO);
        return problema;
    }

    // 400 e não 401: o aluno continua logado, o front só mostra o erro no campo da senha atual
    @ExceptionHandler(SenhaAtualIncorretaException.class)
    public ProblemDetail senhaAtualIncorreta(SenhaAtualIncorretaException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problema.setProperty("codigo", CODIGO_SENHA_ATUAL_INCORRETA);
        return problema;
    }

    @ExceptionHandler(CadastroFechadoException.class)
    public ProblemDetail cadastroFechado(CadastroFechadoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    // A causa real vai para o log (adapter/caso de uso); o aluno recebe uma mensagem neutra
    @ExceptionHandler(AvaliacaoIAException.class)
    public ProblemDetail falhaNaCorrecao(AvaliacaoIAException ex) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Não foi possível corrigir a redação agora. Tente novamente em alguns minutos; esta tentativa não foi descontada do seu limite."
        );
    }

    // Foto vazia, grande demais, formato não suportado ou quantidade errada: o "motivo" orienta a mensagem do front
    @ExceptionHandler(ImagemInvalidaException.class)
    public ProblemDetail imagemInvalida(ImagemInvalidaException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problema.setProperty("motivo", ex.getMotivo().name());
        return problema;
    }

    // Passou de spring.servlet.multipart.*: mesmo motivo do arquivo grande demais validado no domínio
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail uploadGrandeDemais(MaxUploadSizeExceededException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(413), "Cada foto deve ter no máximo 5 MB.");
        problema.setProperty("motivo", ImagemInvalidaException.Motivo.GRANDE_DEMAIS.name());
        return problema;
    }

    // A IA leu a foto e não achou redação: o aluno precisa tirar outra (a vaga do dia já foi devolvida)
    @ExceptionHandler(ImagemNaoReconhecidaException.class)
    public ProblemDetail imagemNaoReconhecida(ImagemNaoReconhecidaException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(422), ex.getMessage());
    }

    // Mesma regra da correção: causa real no log, mensagem neutra para o aluno
    @ExceptionHandler(TranscricaoIAException.class)
    public ProblemDetail falhaNaTranscricao(TranscricaoIAException ex) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "Não foi possível ler a foto agora. Tente novamente em alguns minutos; esta tentativa não foi descontada do seu limite."
        );
    }

    // 409 com código: o front mostra "gerenciar assinatura" em vez do botão de assinar
    @ExceptionHandler(AssinaturaExistenteException.class)
    public ProblemDetail assinaturaExistente(AssinaturaExistenteException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problema.setProperty("codigo", CODIGO_ASSINATURA_EXISTENTE);
        return problema;
    }

    // 409 com código: o front esconde "Gerenciar assinatura" e mostra o botão de assinar
    @ExceptionHandler(SemClientePagamentoException.class)
    public ProblemDetail semClientePagamento(SemClientePagamentoException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problema.setProperty("codigo", CODIGO_SEM_CLIENTE_PAGAMENTO);
        return problema;
    }

    // Mensagem fixa: a exceção carrega o motivo técnico do Stripe, que vai só para o log do adapter
    @ExceptionHandler(PagamentoIndisponivelException.class)
    public ProblemDetail pagamentoIndisponivel(PagamentoIndisponivelException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Pagamento indisponível no momento. Tente novamente em alguns minutos.");
        problema.setProperty("codigo", CODIGO_PAGAMENTO_INDISPONIVEL);
        return problema;
    }

    // Mensagem fixa: o motivo técnico (desligado ou Google fora do ar) fica só no log do adapter
    @ExceptionHandler(LoginGoogleIndisponivelException.class)
    public ProblemDetail loginGoogleIndisponivel(LoginGoogleIndisponivelException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Login com Google indisponível no momento. Entre com e-mail e senha ou tente novamente em alguns minutos.");
        problema.setProperty("codigo", CODIGO_LOGIN_GOOGLE_INDISPONIVEL);
        return problema;
    }

    // Sem detalhe: quem tenta forjar o webhook não aprende nada com a resposta (e o Stripe não repete um 400)
    @ExceptionHandler(WebhookInvalidoException.class)
    public ProblemDetail webhookInvalido(WebhookInvalidoException ex) {
        return ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
    }

    // ---------- Planos ----------

    // 403 com o recurso barrado: o front mostra o convite para o Pro certo (Júlia, temas possíveis, repertório)
    @ExceptionHandler(RecursoExclusivoProException.class)
    public ProblemDetail recursoExclusivoPro(RecursoExclusivoProException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        problema.setProperty("codigo", CODIGO_PLANO_PRO);
        problema.setProperty("recurso", ex.getRecurso().name());
        return problema;
    }

    // ---------- Júlia ----------

    @ExceptionHandler(PerguntaInvalidaException.class)
    public ProblemDetail perguntaInvalida(PerguntaInvalidaException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(RedacaoSemCorrecaoException.class)
    public ProblemDetail redacaoSemCorrecao(RedacaoSemCorrecaoException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problema.setProperty("codigo", CODIGO_JULIA_SEM_CORRECAO);
        return problema;
    }

    // Conversa: 429 sem Retry-After (o limite volta ao abrir outra conversa, não com o tempo).
    // Dia do aluno: 429 + Retry-After até a meia-noite. Teto do sistema: 503, como na correção e na transcrição.
    @ExceptionHandler(LimiteJuliaExcedidoException.class)
    public ResponseEntity<ProblemDetail> limiteJulia(LimiteJuliaExcedidoException ex) {
        return switch (ex.getTipo()) {
            case CONVERSA -> ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(problemaJulia(HttpStatus.TOO_MANY_REQUESTS, ex, CODIGO_JULIA_LIMITE_CONVERSA));
            case DIARIO_USUARIO -> ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header(HttpHeaders.RETRY_AFTER, String.valueOf(segundosAteAmanha()))
                    .body(problemaJulia(HttpStatus.TOO_MANY_REQUESTS, ex, CODIGO_JULIA_LIMITE_DIARIO));
            case GLOBAL -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .header(HttpHeaders.RETRY_AFTER, String.valueOf(segundosAteAmanha()))
                    .body(problemaJulia(HttpStatus.SERVICE_UNAVAILABLE, ex, CODIGO_JULIA_LIMITE_GLOBAL));
        };
    }

    // Mensagem fixa: a exceção pode carregar detalhe do Gemini que não deve chegar ao aluno
    @ExceptionHandler(JuliaIndisponivelException.class)
    public ProblemDetail juliaIndisponivel(JuliaIndisponivelException ex) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, MENSAGEM_JULIA_INDISPONIVEL);
        problema.setProperty("codigo", CODIGO_JULIA_INDISPONIVEL);
        return problema;
    }

    private static ProblemDetail problemaJulia(HttpStatus status, RuntimeException ex, String codigo) {
        var problema = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        problema.setProperty("codigo", codigo);
        return problema;
    }

    long segundosAteAmanha() {
        ZonedDateTime agora = ZonedDateTime.now(clock);
        ZonedDateTime meiaNoite = LocalDate.now(clock).plusDays(1).atStartOfDay(clock.getZone());
        return Math.max(1, Duration.between(agora, meiaNoite).toSeconds());
    }
}
