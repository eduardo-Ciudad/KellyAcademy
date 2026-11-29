package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.model.Macroeixo;
import eduar.studymindredacao.domain.model.ProblemaSocial;
import eduar.studymindredacao.domain.port.MacroeixoRepositoryPort;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fake da taxonomia: macroeixos ordenados por ordem; problemas na ordem em que foram salvos.
 * Os vínculos tema → problemas entram por vincularTema, na ordem de importância.
 */
class MacroeixoRepositoryEmMemoria implements MacroeixoRepositoryPort {
    private final List<Macroeixo> macroeixos = new ArrayList<>();
    private final List<ProblemaSocial> problemas = new ArrayList<>();
    private final Map<UUID, List<String>> problemasPorTema = new HashMap<>();

    Macroeixo salvar(Macroeixo macroeixo) {
        macroeixos.add(macroeixo);
        return macroeixo;
    }

    ProblemaSocial salvar(ProblemaSocial problema) {
        problemas.add(problema);
        return problema;
    }

    @Override
    public List<Macroeixo> listarPorOrdem() {
        return macroeixos.stream().sorted(Comparator.comparingInt(Macroeixo::ordem)).toList();
    }

    void vincularTema(UUID temaId, String... slugsDosProblemas) {
        problemasPorTema.put(temaId, List.of(slugsDosProblemas));
    }

    @Override
    public List<ProblemaSocial> listarProblemas() {
        return List.copyOf(problemas);
    }

    @Override
    public List<ProblemaSocial> listarProblemasDoTema(UUID temaId) {
        return problemasPorTema.getOrDefault(temaId, List.of()).stream()
                .flatMap(slug -> problemas.stream().filter(p -> p.slug().equals(slug)).findFirst().stream())
                .toList();
    }
}
