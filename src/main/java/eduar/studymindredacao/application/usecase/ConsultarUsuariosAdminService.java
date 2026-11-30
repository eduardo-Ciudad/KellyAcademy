package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.exception.UsuarioNaoEncontradoException;
import eduar.studymindredacao.domain.model.Assinatura;
import eduar.studymindredacao.domain.model.ConcessaoPro;
import eduar.studymindredacao.domain.model.Pagina;
import eduar.studymindredacao.domain.model.admin.FiltroUsuariosAdmin;
import eduar.studymindredacao.domain.model.admin.UsuarioDetalheAdmin;
import eduar.studymindredacao.domain.model.admin.UsuarioDetalheAdmin.CompetenciaMaisFraca;
import eduar.studymindredacao.domain.model.admin.UsuarioDetalheAdmin.UsoHoje;
import eduar.studymindredacao.domain.model.admin.UsuarioResumoAdmin;
import eduar.studymindredacao.domain.model.LimiteDeUso;
import eduar.studymindredacao.domain.model.enums.Periodo;
import eduar.studymindredacao.domain.model.enums.RecursoIA;
import eduar.studymindredacao.domain.model.enums.StatusAssinatura;
import eduar.studymindredacao.domain.port.AssinaturaRepositoryPort;
import eduar.studymindredacao.domain.port.ConcessaoProRepositoryPort;
import eduar.studymindredacao.domain.port.PainelAdminQueryPort;
import eduar.studymindredacao.domain.port.UsoIAMensalRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Lista e detalhe de alunos no painel admin. Só leitura: as ações ficam em outro caso de uso. */
@Service
public class ConsultarUsuariosAdminService {
    static final int ULTIMAS_REDACOES = 20;

    private final PainelAdminQueryPort painel;
    private final UsoIAMensalRepositoryPort usoMensal;
    private final AssinaturaRepositoryPort assinaturas;
    private final ConcessaoProRepositoryPort concessoes;
    private final ConsultarPlanoService consultarPlano;
    private final PoliticaJulia politicaJulia;
    private final Clock clock;
    private final Set<StatusAssinatura> statusComAcesso;

    public ConsultarUsuariosAdminService(
            PainelAdminQueryPort painel,
            UsoIAMensalRepositoryPort usoMensal,
            AssinaturaRepositoryPort assinaturas,
            ConcessaoProRepositoryPort concessoes,
            ConsultarPlanoService consultarPlano,
            PoliticaJulia politicaJulia,
            Clock clock
    ) {
        this.painel = painel;
        this.usoMensal = usoMensal;
        this.assinaturas = assinaturas;
        this.concessoes = concessoes;
        this.consultarPlano = consultarPlano;
        this.politicaJulia = politicaJulia;
        this.clock = clock;
        this.statusComAcesso = Arrays.stream(StatusAssinatura.values())
                .filter(StatusAssinatura::concedeAcesso)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(StatusAssinatura.class)));
    }

    @Transactional(readOnly = true)
    public Pagina<UsuarioResumoAdmin> listar(FiltroUsuariosAdmin filtro) {
        Objects.requireNonNull(filtro, "filtro é obrigatório");
        return painel.listarUsuarios(filtro, OffsetDateTime.now(clock), statusComAcesso);
    }

    /** @throws UsuarioNaoEncontradoException id que não existe (vira 404) */
    @Transactional(readOnly = true)
    public UsuarioDetalheAdmin detalhar(UUID usuarioId) {
        Objects.requireNonNull(usuarioId, "usuarioId é obrigatório");
        OffsetDateTime agora = OffsetDateTime.now(clock);
        LocalDate hoje = agora.atZoneSameInstant(clock.getZone()).toLocalDate();

        UsuarioResumoAdmin usuario = painel.buscarResumo(usuarioId, agora, statusComAcesso)
                .orElseThrow(UsuarioNaoEncontradoException::new);

        // O limite vem da mesma regra que barra o aluno de verdade (não do SQL do resumo)
        PlanoDoUsuario plano = consultarPlano.detalhar(usuarioId);
        List<ConcessaoPro> historico = concessoes.listarPorUsuario(usuarioId);

        return new UsuarioDetalheAdmin(
                usuario,
                painel.melhorNota(usuarioId).orElse(null),
                competenciaMaisFraca(painel.mediasPorCompetenciaDoUsuario(usuarioId)),
                assinaturaMaisRecente(assinaturas.listarPorUsuario(usuarioId)),
                assinaturas.buscarStripeCustomerId(usuarioId).orElse(null),
                historico.stream().filter(c -> !c.revogada()).findFirst().orElse(null),
                historico,
                usoHoje(usuarioId, painel.usoDoUsuarioNoDia(usuarioId, hoje), YearMonth.from(hoje), plano),
                painel.atividadeJulia(usuarioId),
                painel.ultimasRedacoes(usuarioId, ULTIMAS_REDACOES)
        );
    }

    /** Menor média; empate fica com a competência de menor número. Sem nenhuma média, null. */
    static CompetenciaMaisFraca competenciaMaisFraca(Map<Integer, Double> medias) {
        return medias.entrySet().stream()
                .filter(e -> e.getValue() != null)
                .min(Comparator.<Map.Entry<Integer, Double>>comparingDouble(Map.Entry::getValue)
                        .thenComparing(Map.Entry::getKey))
                .map(e -> new CompetenciaMaisFraca(e.getKey(), e.getValue()))
                .orElse(null);
    }

    /** Pelo maior criadoEm (o port já devolve nessa ordem, mas a regra não depende disso). */
    private static Assinatura assinaturaMaisRecente(List<Assinatura> lista) {
        return lista.stream().max(Comparator.comparing(Assinatura::criadoEm)).orElse(null);
    }

    /**
     * Os 3 recursos sempre. Correção e transcrição com o limite do plano e o uso do período dele (mês no Grátis,
     * dia no Pro); a Júlia com o limite diário da política.
     */
    private List<UsoHoje> usoHoje(UUID usuarioId, Map<RecursoIA, Integer> usadosNoDia, YearMonth mes,
                                  PlanoDoUsuario plano) {
        return Arrays.stream(RecursoIA.values())
                .map(recurso -> {
                    if (recurso == RecursoIA.JULIA) {
                        return new UsoHoje(recurso, usadosNoDia.getOrDefault(recurso, 0),
                                politicaJulia.limiteDiario(), Periodo.DIA);
                    }
                    LimiteDeUso limite = consultarPlano.limite(plano, recurso);
                    int usados = limite.periodo() == Periodo.MES
                            ? usadosNoMes(usuarioId, recurso, mes)
                            : usadosNoDia.getOrDefault(recurso, 0);
                    return new UsoHoje(recurso, usados, limite.quantidade(), limite.periodo());
                })
                .toList();
    }

    private int usadosNoMes(UUID usuarioId, RecursoIA recurso, YearMonth mes) {
        return recurso == RecursoIA.CORRECAO
                ? usoMensal.contarCorrecoes(usuarioId, mes)
                : usoMensal.contarTranscricoes(usuarioId, mes);
    }
}
