package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.exception.RecursoExclusivoProException;
import eduar.studymindredacao.domain.model.Assinatura;
import eduar.studymindredacao.domain.model.ConcessaoPro;
import eduar.studymindredacao.domain.model.LimiteDeUso;
import eduar.studymindredacao.domain.model.enums.CicloAssinatura;
import eduar.studymindredacao.domain.model.enums.OrigemPlano;
import eduar.studymindredacao.domain.model.enums.Plano;
import eduar.studymindredacao.domain.model.enums.RecursoIA;
import eduar.studymindredacao.domain.model.enums.RecursoPro;
import eduar.studymindredacao.domain.model.enums.StatusAssinatura;
import eduar.studymindredacao.domain.port.AssinaturaRepositoryPort;
import eduar.studymindredacao.domain.port.ConcessaoProRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultarPlanoServiceTest {
    private static final OffsetDateTime AGORA = OffsetDateTime.of(2026, 10, 26, 15, 0, 0, 0, ZoneOffset.UTC);
    private static final UUID ALUNO = UUID.randomUUID();
    /** Corte depois de AGORA: tudo que existe nos testes é "anterior ao corte". */
    private static final OffsetDateTime CORTE_FUTURO = AGORA.plusDays(30);
    /** Corte antes de tudo: nada é anterior ao corte. */
    private static final OffsetDateTime CORTE_PASSADO = AGORA.minusYears(5);

    @Mock
    private AssinaturaRepositoryPort assinaturas;
    @Mock
    private ConcessaoProRepositoryPort concessoes;

    private ConsultarPlanoService service;

    @BeforeEach
    void criar() {
        Clock clock = Clock.fixed(AGORA.toInstant(), ZoneId.of("America/Sao_Paulo"));
        service = new ConsultarPlanoService(assinaturas, concessoes, clock, CORTE_FUTURO.toString());
    }

    private static Assinatura assinatura(String subId, StatusAssinatura status, OffsetDateTime fim,
                                         boolean cancelarNoFim) {
        return Assinatura.nova(ALUNO, subId, CicloAssinatura.MENSAL, status, fim, cancelarNoFim,
                AGORA.minusMonths(1));
    }

    private static Assinatura vigente(StatusAssinatura status) {
        return assinatura("sub_1", status, AGORA.plusDays(10), false);
    }

    @Test
    void semAssinaturaEGratis() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());

        assertThat(service.doUsuario(ALUNO)).isEqualTo(Plano.GRATIS);
    }

    @ParameterizedTest
    @EnumSource(value = StatusAssinatura.class, names = {"ACTIVE", "TRIALING"})
    void assinaturaQueConcedeAcessoDentroDoPeriodoEPro(StatusAssinatura status) {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(vigente(status)));

        assertThat(service.doUsuario(ALUNO)).isEqualTo(Plano.PRO);
    }

    @ParameterizedTest
    @EnumSource(value = StatusAssinatura.class, names = {"ACTIVE", "TRIALING"}, mode = EnumSource.Mode.EXCLUDE)
    void statusQueNaoConcedeAcessoEGratisMesmoDentroDoPeriodo(StatusAssinatura status) {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(vigente(status)));

        assertThat(service.doUsuario(ALUNO)).isEqualTo(Plano.GRATIS);
    }

    @Test
    void assinaturaAtivaComPeriodoVencidoEGratis() {
        when(assinaturas.listarPorUsuario(ALUNO))
                .thenReturn(List.of(assinatura("sub_1", StatusAssinatura.ACTIVE, AGORA.minusSeconds(1), false)));

        assertThat(service.doUsuario(ALUNO)).isEqualTo(Plano.GRATIS);
    }

    @Test
    void periodoTerminandoExatamenteAgoraJaEGratis() {
        when(assinaturas.listarPorUsuario(ALUNO))
                .thenReturn(List.of(assinatura("sub_1", StatusAssinatura.ACTIVE, AGORA, false)));

        assertThat(service.doUsuario(ALUNO)).isEqualTo(Plano.GRATIS);
    }

    @Test
    void canceladaNoFimDoPeriodoContinuaProAteOPeriodoAcabar() {
        when(assinaturas.listarPorUsuario(ALUNO))
                .thenReturn(List.of(assinatura("sub_1", StatusAssinatura.ACTIVE, AGORA.plusDays(3), true)));

        assertThat(service.doUsuario(ALUNO)).isEqualTo(Plano.PRO);
    }

    @Test
    void bastaUmaAssinaturaValidaEntreVariasParaSerPro() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(
                assinatura("sub_antiga", StatusAssinatura.CANCELED, AGORA.minusMonths(2), false),
                assinatura("sub_nova", StatusAssinatura.ACTIVE, AGORA.plusDays(20), false)
        ));

        assertThat(service.doUsuario(ALUNO)).isEqualTo(Plano.PRO);
    }

    @Test
    void doUsuarioExigeId() {
        assertThatThrownBy(() -> service.doUsuario(null)).isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @EnumSource(RecursoPro.class)
    void exigirNoGratisLancaComORecursoPedido(RecursoPro recurso) {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());

        assertThatThrownBy(() -> service.exigir(ALUNO, recurso))
                .isInstanceOf(RecursoExclusivoProException.class)
                .satisfies(e -> assertThat(((RecursoExclusivoProException) e).getRecurso()).isEqualTo(recurso));
    }

    @ParameterizedTest
    @EnumSource(RecursoPro.class)
    void exigirNoProPassa(RecursoPro recurso) {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(vigente(StatusAssinatura.ACTIVE)));

        assertThatCode(() -> service.exigir(ALUNO, recurso)).doesNotThrowAnyException();
    }

    @Test
    void exigirSemRecursoLancaAntesDeConsultarAssinaturas() {
        assertThatThrownBy(() -> service.exigir(ALUNO, null)).isInstanceOf(NullPointerException.class);
    }

    // ---------- detalhar ----------

    @Test
    void detalharSemAssinaturaEGratisSemAssinaturaVigente() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());

        var detalhe = service.detalhar(ALUNO);

        assertThat(detalhe.plano()).isEqualTo(Plano.GRATIS);
        assertThat(detalhe.assinaturaVigente()).isNull();
    }

    @Test
    void detalharComAssinaturaVigenteDevolveProComEla() {
        var vigente = vigente(StatusAssinatura.ACTIVE);
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(vigente));

        var detalhe = service.detalhar(ALUNO);

        assertThat(detalhe.plano()).isEqualTo(Plano.PRO);
        assertThat(detalhe.assinaturaVigente()).isSameAs(vigente);
    }

    @Test
    void detalharComDuasValidasDevolveADeMaiorPeriodo() {
        var curta = assinatura("sub_curta", StatusAssinatura.ACTIVE, AGORA.plusDays(5), true);
        var longa = assinatura("sub_longa", StatusAssinatura.ACTIVE, AGORA.plusDays(300), false);
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(curta, longa));

        assertThat(service.detalhar(ALUNO).assinaturaVigente()).isSameAs(longa);
    }

    @Test
    void detalharIgnoraAssinaturaQueNaoDaAcessoMesmoComPeriodoMaior() {
        var atrasada = assinatura("sub_atrasada", StatusAssinatura.PAST_DUE, AGORA.plusDays(300), false);
        var ativa = assinatura("sub_ativa", StatusAssinatura.ACTIVE, AGORA.plusDays(5), false);
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(atrasada, ativa));

        assertThat(service.detalhar(ALUNO).assinaturaVigente()).isSameAs(ativa);
    }

    @Test
    void detalharComPagamentoAtrasadoEGratisSemAssinatura() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(vigente(StatusAssinatura.PAST_DUE)));

        var detalhe = service.detalhar(ALUNO);

        assertThat(detalhe.plano()).isEqualTo(Plano.GRATIS);
        assertThat(detalhe.assinaturaVigente()).isNull();
    }

    @Test
    void detalharComAssinaturaVencidaEGratisSemAssinatura() {
        when(assinaturas.listarPorUsuario(ALUNO))
                .thenReturn(List.of(assinatura("sub_1", StatusAssinatura.ACTIVE, AGORA.minusDays(1), false)));

        assertThat(service.detalhar(ALUNO)).isEqualTo(PlanoDoUsuario.gratis());
    }

    @Test
    void detalharExigeId() {
        assertThatThrownBy(() -> service.detalhar(null)).isInstanceOf(NullPointerException.class);
    }

    // ---------- concessão manual ----------

    private static final UUID ADMIN = UUID.randomUUID();
    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    private static ConcessaoPro concessao(OffsetDateTime concedidaEm, int dias) {
        return ConcessaoPro.conceder(ALUNO, ADMIN, "Testador do piloto", dias, concedidaEm, SAO_PAULO);
    }

    @Test
    void semAssinaturaComConcessaoVigenteEProPorConcessao() {
        var vigente = concessao(AGORA.minusDays(1), 30);
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());
        when(concessoes.buscarAberta(ALUNO)).thenReturn(Optional.of(vigente));

        var detalhe = service.detalhar(ALUNO);

        assertThat(detalhe.plano()).isEqualTo(Plano.PRO);
        assertThat(detalhe.origem()).isEqualTo(OrigemPlano.CONCESSAO);
        assertThat(detalhe.concessaoVigente()).isSameAs(vigente);
        assertThat(detalhe.assinaturaVigente()).isNull();
    }

    @Test
    void concessaoVencidaENaoRevogadaEGratis() {
        var vencida = concessao(AGORA.minusDays(40), 30);
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());
        when(concessoes.buscarAberta(ALUNO)).thenReturn(Optional.of(vencida));

        assertThat(service.detalhar(ALUNO)).isEqualTo(PlanoDoUsuario.gratis());
    }

    @Test
    void concessaoQueAindaNaoComecouEGratis() {
        var futura = concessao(AGORA.plusHours(1), 30);
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());
        when(concessoes.buscarAberta(ALUNO)).thenReturn(Optional.of(futura));

        assertThat(service.doUsuario(ALUNO)).isEqualTo(Plano.GRATIS);
    }

    @Test
    void semAssinaturaESemConcessaoEGratis() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());
        when(concessoes.buscarAberta(ALUNO)).thenReturn(Optional.empty());

        assertThat(service.detalhar(ALUNO)).isEqualTo(PlanoDoUsuario.gratis());
    }

    @Test
    void assinaturaVigenteTemPrioridadeENemConsultaConcessoes() {
        var ativa = vigente(StatusAssinatura.ACTIVE);
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(ativa));

        var detalhe = service.detalhar(ALUNO);

        assertThat(detalhe.origem()).isEqualTo(OrigemPlano.ASSINATURA);
        assertThat(detalhe.assinaturaVigente()).isSameAs(ativa);
        verifyNoInteractions(concessoes);
    }

    @Test
    void assinaturaAtrasadaComConcessaoVigenteEProPelaConcessao() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(vigente(StatusAssinatura.PAST_DUE)));
        when(concessoes.buscarAberta(ALUNO)).thenReturn(Optional.of(concessao(AGORA.minusDays(1), 30)));

        assertThat(service.detalhar(ALUNO).origem()).isEqualTo(OrigemPlano.CONCESSAO);
    }

    @ParameterizedTest
    @EnumSource(RecursoPro.class)
    void exigirComConcessaoVigentePassa(RecursoPro recurso) {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());
        when(concessoes.buscarAberta(ALUNO)).thenReturn(Optional.of(concessao(AGORA.minusDays(1), 30)));

        assertThatCode(() -> service.exigir(ALUNO, recurso)).doesNotThrowAnyException();
    }

    // ---------- limite com período e Pro anterior ao corte ----------

    private ConsultarPlanoService comCorte(OffsetDateTime corte) {
        Clock clock = Clock.fixed(AGORA.toInstant(), ZoneId.of("America/Sao_Paulo"));
        return new ConsultarPlanoService(assinaturas, concessoes, clock, corte.toString());
    }

    @Test
    void gratisTemQuatroCorrecoesEDuasTranscricoesPorMes() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());
        when(concessoes.buscarAberta(ALUNO)).thenReturn(Optional.empty());

        assertThat(service.limite(ALUNO, RecursoIA.CORRECAO)).isEqualTo(LimiteDeUso.porMes(4));
        assertThat(service.limite(ALUNO, RecursoIA.TRANSCRICAO)).isEqualTo(LimiteDeUso.porMes(2));
    }

    @Test
    void proComAssinaturaDepoisDoCorteTemTresPorDia() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(vigente(StatusAssinatura.ACTIVE)));

        var novo = comCorte(CORTE_PASSADO);

        assertThat(novo.limite(ALUNO, RecursoIA.CORRECAO)).isEqualTo(LimiteDeUso.porDia(3));
        assertThat(novo.limite(ALUNO, RecursoIA.TRANSCRICAO)).isEqualTo(LimiteDeUso.porDia(3));
    }

    @Test
    void proComAssinaturaAnteriorAoCorteMantemDezPorDia() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(vigente(StatusAssinatura.ACTIVE)));

        assertThat(service.limite(ALUNO, RecursoIA.CORRECAO)).isEqualTo(Plano.LIMITE_PRO_ANTERIOR);
        assertThat(service.limite(ALUNO, RecursoIA.TRANSCRICAO)).isEqualTo(Plano.LIMITE_PRO_ANTERIOR);
    }

    @Test
    void proPorConcessaoAnteriorAoCorteMantemDezPorDia() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());
        when(concessoes.buscarAberta(ALUNO)).thenReturn(Optional.of(concessao(AGORA.minusDays(1), 30)));

        assertThat(service.limite(ALUNO, RecursoIA.CORRECAO)).isEqualTo(Plano.LIMITE_PRO_ANTERIOR);
    }

    @Test
    void proPorConcessaoDepoisDoCorteTemTresPorDia() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());
        when(concessoes.buscarAberta(ALUNO)).thenReturn(Optional.of(concessao(AGORA.minusDays(1), 30)));

        assertThat(comCorte(AGORA.minusDays(2)).limite(ALUNO, RecursoIA.CORRECAO)).isEqualTo(LimiteDeUso.porDia(3));
    }

    @Test
    void quemAssinouDeNovoDepoisDoCorteEntraNoLimiteNovo() {
        var antiga = Assinatura.nova(ALUNO, "sub_antiga", CicloAssinatura.MENSAL, StatusAssinatura.CANCELED,
                AGORA.minusDays(20), false, AGORA.minusMonths(3));
        var nova = Assinatura.nova(ALUNO, "sub_nova", CicloAssinatura.MENSAL, StatusAssinatura.ACTIVE,
                AGORA.plusDays(25), false, AGORA.minusDays(5));
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of(antiga, nova));

        assertThat(comCorte(AGORA.minusDays(10)).limite(ALUNO, RecursoIA.CORRECAO)).isEqualTo(LimiteDeUso.porDia(3));
    }

    @Test
    void limiteDaJuliaNaoVemDoPlano() {
        when(assinaturas.listarPorUsuario(ALUNO)).thenReturn(List.of());
        when(concessoes.buscarAberta(ALUNO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.limite(ALUNO, RecursoIA.JULIA)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void limiteComOPlanoEmMaosNaoConsultaOBanco() {
        assertThat(service.limite(PlanoDoUsuario.gratis(), RecursoIA.CORRECAO)).isEqualTo(LimiteDeUso.porMes(4));

        verifyNoInteractions(assinaturas, concessoes);
    }

    @Test
    void corteInvalidoFalhaNaCriacao() {
        Clock clock = Clock.fixed(AGORA.toInstant(), ZoneId.of("America/Sao_Paulo"));

        assertThatThrownBy(() -> new ConsultarPlanoService(assinaturas, concessoes, clock, "1º de dezembro"))
                .isInstanceOf(java.time.format.DateTimeParseException.class);
    }
}
