package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.exception.TemaNaoEncontradoException;
import eduar.studymindredacao.domain.model.FiltroRepertoriosDoTema;
import eduar.studymindredacao.domain.model.enums.RecursoPro;
import eduar.studymindredacao.domain.port.MacroeixoRepositoryPort;
import eduar.studymindredacao.domain.port.RepertorioRepositoryPort;
import eduar.studymindredacao.domain.port.TemaRepositoryPort;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ListarRepertoriosDoTemaService {
    private final TemaRepositoryPort temaRepository;
    private final RepertorioRepositoryPort repertorioRepository;
    private final MacroeixoRepositoryPort taxonomiaRepository;
    private final ConsultarPlanoService consultarPlano;

    public ListarRepertoriosDoTemaService(
            TemaRepositoryPort temaRepository,
            RepertorioRepositoryPort repertorioRepository,
            MacroeixoRepositoryPort taxonomiaRepository,
            ConsultarPlanoService consultarPlano
    ) {
        this.temaRepository = temaRepository;
        this.repertorioRepository = repertorioRepository;
        this.taxonomiaRepository = taxonomiaRepository;
        this.consultarPlano = consultarPlano;
    }

    /**
     * Problemas e repertórios ligados ao tema. Vale também para tema inativo (é só material de estudo).
     * Tema inexistente ou personalizado de outro aluno dão o mesmo 404, para não revelar que o tema existe.
     * No Grátis, um repertório por problema, com a listagem marcada como limitada.
     */
    public RepertoriosDoTema listar(UUID usuarioId, FiltroRepertoriosDoTema filtro) {
        var tema = temaRepository.buscarPorId(filtro.temaId())
                .filter(t -> t.visivelPara(usuarioId))
                .orElseThrow(() -> new TemaNaoEncontradoException(filtro.temaId()));

        boolean completo = consultarPlano.doUsuario(usuarioId).libera(RecursoPro.REPERTORIO_COMPLETO);
        var problemas = taxonomiaRepository.listarProblemasDoTema(tema.id());
        var pagina = repertorioRepository.buscarPorTema(filtro, !completo);
        return new RepertoriosDoTema(problemas, new ListagemRepertorios(pagina, !completo));
    }
}
