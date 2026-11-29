package eduar.studymindredacao.adapter.in.web;

import eduar.studymindredacao.adapter.in.web.dto.CriarTemaPersonalizadoRequest;
import eduar.studymindredacao.adapter.in.web.dto.RepertoriosDoTemaResponse;
import eduar.studymindredacao.adapter.in.web.dto.TemaPossivelResponse;
import eduar.studymindredacao.adapter.in.web.dto.TemaResponse;
import eduar.studymindredacao.adapter.in.web.security.UsuarioAutenticado;
import eduar.studymindredacao.application.usecase.CriarTemaPersonalizadoService;
import eduar.studymindredacao.application.usecase.ListarRepertoriosDoTemaService;
import eduar.studymindredacao.application.usecase.ListarTemasPossiveisService;
import eduar.studymindredacao.application.usecase.ListarTemasService;
import eduar.studymindredacao.domain.model.FiltroRepertorio;
import eduar.studymindredacao.domain.model.FiltroRepertoriosDoTema;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/temas")
public class TemaController {
    private final ListarTemasService listarTemas;
    private final ListarTemasPossiveisService listarTemasPossiveis;
    private final CriarTemaPersonalizadoService criarTemaPersonalizado;
    private final ListarRepertoriosDoTemaService listarRepertoriosDoTema;

    public TemaController(ListarTemasService listarTemas, ListarTemasPossiveisService listarTemasPossiveis,
                          CriarTemaPersonalizadoService criarTemaPersonalizado,
                          ListarRepertoriosDoTemaService listarRepertoriosDoTema) {
        this.listarTemas = listarTemas;
        this.listarTemasPossiveis = listarTemasPossiveis;
        this.criarTemaPersonalizado = criarTemaPersonalizado;
        this.listarRepertoriosDoTema = listarRepertoriosDoTema;
    }

    /**
     * Os temas personalizados do aluno primeiro (origem = PERSONALIZADO), depois oficiais e autorais,
     * mais os temas possíveis que o aluno adicionou (origem = PREVISAO).
     */
    @GetMapping
    public List<TemaResponse> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return listarTemas.listarDisponiveis(usuario.id()).stream().map(TemaResponse::de).toList();
    }

    /** Os temas possíveis do ENEM, em ordem de ranking, com o material de estudo de cada um. */
    @GetMapping("/possiveis")
    public List<TemaPossivelResponse> possiveis(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return listarTemasPossiveis.listar(usuario.id()).stream().map(TemaPossivelResponse::de).toList();
    }

    /**
     * Tema digitado pelo aluno. 201 quando cria; 200 quando ele já tinha um tema com o mesmo título,
     * que é devolvido no lugar (o front usa o id do corpo nos dois casos).
     */
    @PostMapping("/personalizados")
    public ResponseEntity<TemaResponse> criarPersonalizado(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestBody @Valid CriarTemaPersonalizadoRequest request
    ) {
        var resultado = criarTemaPersonalizado.criar(usuario.id(), request.titulo());
        HttpStatus status = resultado.criado() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(TemaResponse.de(resultado.tema()));
    }

    /**
     * Repertórios sugeridos para o tema, pelos problemas sociais ligados a ele: do problema principal
     * para o último e, dentro de cada um, em ordem alfabética. Tema personalizado volta vazio.
     * Tema inexistente ou de outro aluno dá 404; id malformado ou size fora de 1–50 dá 400.
     * No Grátis vem um repertório por problema, com repertorios.limitadoAoPlano = true.
     */
    @GetMapping("/{id}/repertorios")
    public RepertoriosDoTemaResponse repertorios(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer size
    ) {
        int tamanho = size == null ? FiltroRepertorio.TAMANHO_PADRAO : size;
        var filtro = new FiltroRepertoriosDoTema(id, page, tamanho);
        return RepertoriosDoTemaResponse.de(listarRepertoriosDoTema.listar(usuario.id(), filtro));
    }
}
