package eduar.studymindredacao.adapter.in.web;

import eduar.studymindredacao.adapter.in.web.security.LimitadorDeTentativas;
import eduar.studymindredacao.adapter.in.web.security.SecurityConfig;
import eduar.studymindredacao.application.usecase.ConsultarEvolucaoService;
import eduar.studymindredacao.application.usecase.ConsultarPlanoService;
import eduar.studymindredacao.application.usecase.ConsultarUsoDiarioService;
import eduar.studymindredacao.application.usecase.GerenciarMeusTemasService;
import eduar.studymindredacao.application.usecase.PlanoDoUsuario;
import eduar.studymindredacao.application.usecase.UsoDiario;
import eduar.studymindredacao.application.usecase.ValidarSessaoService;
import eduar.studymindredacao.domain.model.Assinatura;
import eduar.studymindredacao.domain.model.ConcessaoPro;
import eduar.studymindredacao.domain.model.DadosToken;
import eduar.studymindredacao.domain.model.enums.CicloAssinatura;
import eduar.studymindredacao.domain.model.enums.Periodo;
import eduar.studymindredacao.domain.model.enums.RecursoIA;
import eduar.studymindredacao.domain.model.enums.Role;
import eduar.studymindredacao.domain.model.enums.StatusAssinatura;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** GET /usuarios/me/plano com a SecurityConfig real. */
@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, LimitadorDeTentativas.class, UsuarioControllerPlanoTest.Relogio.class})
class UsuarioControllerPlanoTest {

    @TestConfiguration
    static class Relogio {
        @Bean
        Clock clock() {
            return Clock.systemUTC();
        }
    }

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ConsultarPlanoService consultarPlano;
    @MockitoBean
    private ConsultarUsoDiarioService consultarUsoDiario;
    @MockitoBean
    private ConsultarEvolucaoService consultarEvolucao;
    @MockitoBean
    private GerenciarMeusTemasService gerenciarMeusTemas;
    @MockitoBean
    private ValidarSessaoService validarSessao;

    private UUID usuarioId;
    private String jwt;

    @BeforeEach
    void abrirSessao() {
        // Limite pela regra do próprio plano (Grátis por mês, Pro por dia); a regra do corte é testada no serviço
        when(consultarPlano.limite(any(PlanoDoUsuario.class), any(RecursoIA.class))).thenAnswer(chamada ->
                chamada.getArgument(0, PlanoDoUsuario.class).plano().limite(chamada.getArgument(1, RecursoIA.class)));
        usuarioId = UUID.randomUUID();
        jwt = "jwt-" + usuarioId;
        when(validarSessao.validar(jwt))
                .thenReturn(Optional.of(new DadosToken(usuarioId, "ana@exemplo.com", Role.ALUNO, 0)));
    }

    @Test
    void semLoginResponde401SemConsultarOPlano() throws Exception {
        mvc.perform(get("/usuarios/me/plano"))
                .andExpect(status().isUnauthorized());

        verify(consultarPlano, never()).detalhar(any());
    }

    @Test
    void alunoGratisRecebeOPlanoSemAssinatura() throws Exception {
        when(consultarPlano.detalhar(usuarioId)).thenReturn(PlanoDoUsuario.gratis());

        mvc.perform(get("/usuarios/me/plano").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plano").value("GRATIS"))
                .andExpect(jsonPath("$.limites.correcoes.quantidade").value(4))
                .andExpect(jsonPath("$.limites.correcoes.periodo").value("MES"))
                .andExpect(jsonPath("$.limites.transcricoes.quantidade").value(2))
                .andExpect(jsonPath("$.limites.transcricoes.periodo").value("MES"))
                .andExpect(jsonPath("$.recursos").isEmpty())
                .andExpect(jsonPath("$.assinatura").doesNotExist());
    }

    @Test
    void alunoProRecebeRecursosEAssinaturaSemIdDoStripe() throws Exception {
        var agora = OffsetDateTime.of(2026, 10, 26, 15, 0, 0, 0, ZoneOffset.UTC);
        var assinatura = Assinatura.nova(usuarioId, "sub_segredo", CicloAssinatura.MENSAL,
                StatusAssinatura.ACTIVE, agora.plusMonths(1), false, agora);
        when(consultarPlano.detalhar(usuarioId)).thenReturn(PlanoDoUsuario.pro(assinatura));

        mvc.perform(get("/usuarios/me/plano").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plano").value("PRO"))
                .andExpect(jsonPath("$.limites.correcoes.quantidade").value(3))
                .andExpect(jsonPath("$.limites.correcoes.periodo").value("DIA"))
                .andExpect(jsonPath("$.recursos.length()").value(3))
                .andExpect(jsonPath("$.assinatura.ciclo").value("MENSAL"))
                .andExpect(jsonPath("$.assinatura.cancelarNoFimDoPeriodo").value(false))
                .andExpect(content().string(not(containsString("sub_segredo"))));
    }

    @Test
    void alunoProPorConcessaoRecebeOrigemEFimSemMotivoNemQuemConcedeu() throws Exception {
        var agora = OffsetDateTime.of(2026, 10, 27, 17, 0, 0, 0, ZoneOffset.ofHours(-3));
        UUID admin = UUID.randomUUID();
        var concessao = ConcessaoPro.conceder(usuarioId, admin, "Motivo interno do admin", 30, agora,
                ZoneId.of("America/Sao_Paulo"));
        when(consultarPlano.detalhar(usuarioId)).thenReturn(PlanoDoUsuario.proPorConcessao(concessao));

        mvc.perform(get("/usuarios/me/plano").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plano").value("PRO"))
                .andExpect(jsonPath("$.origem").value("CONCESSAO"))
                .andExpect(jsonPath("$.concessao.fim").exists())
                .andExpect(jsonPath("$.assinatura").doesNotExist())
                .andExpect(content().string(not(containsString("Motivo interno do admin"))))
                .andExpect(content().string(not(containsString(admin.toString()))));
    }

    // ---------- saldo do período ----------

    @Test
    void saldoDeCorrecoesDoGratisInformaOPeriodoDoMes() throws Exception {
        var diaPrimeiro = OffsetDateTime.of(2026, 12, 1, 0, 0, 0, 0, ZoneOffset.ofHours(-3));
        when(consultarUsoDiario.consultar(usuarioId)).thenReturn(new UsoDiario(1, 4, 3, diaPrimeiro, Periodo.MES));

        mvc.perform(get("/usuarios/me/correcoes-hoje").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usadas").value(1))
                .andExpect(jsonPath("$.limite").value(4))
                .andExpect(jsonPath("$.restantes").value(3))
                .andExpect(jsonPath("$.periodo").value("MES"))
                .andExpect(jsonPath("$.renovaEm").exists());
    }

    @Test
    void saldoDeTranscricoesDoProInformaOPeriodoDoDia() throws Exception {
        var meiaNoite = OffsetDateTime.of(2026, 12, 1, 0, 0, 0, 0, ZoneOffset.ofHours(-3));
        when(consultarUsoDiario.consultarTranscricoes(usuarioId))
                .thenReturn(new UsoDiario(0, 3, 3, meiaNoite, Periodo.DIA));

        mvc.perform(get("/usuarios/me/transcricoes-hoje").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limite").value(3))
                .andExpect(jsonPath("$.periodo").value("DIA"));
    }
}
