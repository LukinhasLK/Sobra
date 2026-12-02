package com.Sobra.Aplicativo.controller;

import com.Sobra.Aplicativo.comum.Parametros;
import com.Sobra.Aplicativo.config.Relogio;
import com.Sobra.Aplicativo.dto.DespesaDtos.AReceberResposta;
import com.Sobra.Aplicativo.dto.DespesaDtos.DespesaRequest;
import com.Sobra.Aplicativo.dto.DespesaDtos.DespesaResposta;
import com.Sobra.Aplicativo.dto.DespesaDtos.DespesasMesResposta;
import com.Sobra.Aplicativo.seguranca.UsuarioLogado;
import com.Sobra.Aplicativo.service.DespesaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** OP-11 e OP-12, mais PUT e DELETE em /despesas/{id} (editar e apagar). */
@RestController
@RequestMapping("/api/v1/despesas")
public class DespesaController {

    private final DespesaService despesas;
    private final Relogio relogio;

    public DespesaController(DespesaService despesas, Relogio relogio) {
        this.despesas = despesas;
        this.relogio = relogio;
    }

    @GetMapping
    public DespesasMesResposta doMes(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                     @RequestParam(name = "mes", required = false) String mes) {
        return despesas.doMes(usuarioId, Parametros.mes(mes, relogio.mesCorrente()));
    }

    @PostMapping
    public ResponseEntity<DespesaResposta> criar(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                                 @RequestBody(required = false) DespesaRequest corpo) {
        return ResponseEntity.status(HttpStatus.CREATED).body(despesas.criar(usuarioId, corpo));
    }

    /**
     * Editar despesa: mesmo corpo e mesmas validações do POST; responde 200 com a despesa atualizada.
     *
     * O id chega como String de propósito: Parametros.id converte e, se não for um número positivo,
     * responde 404 NAO_ENCONTRADO (igual a /objetivos/{id}). Se fosse "Long id", o Spring daria 400
     * para "abc" e a API ficaria incoerente.
     */
    @PutMapping("/{id}")
    public DespesaResposta editar(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                  @PathVariable("id") String id,
                                  @RequestBody(required = false) DespesaRequest corpo) {
        return despesas.editar(usuarioId, Parametros.id(id), corpo);
    }

    /** Apagar despesa: 204 sem corpo. A exclusão é definitiva. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> apagar(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                       @PathVariable("id") String id) {
        despesas.apagar(usuarioId, Parametros.id(id));
        return ResponseEntity.noContent().build();   // 204 No Content
    }

    /** Uma despesa pelo id (com parcela e divisão, se houver). */
    @GetMapping("/{id}")
    public DespesaResposta buscar(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                  @PathVariable("id") String id) {
        return despesas.buscar(usuarioId, Parametros.id(id));
    }

    /** Divisões ainda não recebidas: quem deve quanto, de todos os meses. */
    @GetMapping("/a-receber")
    public AReceberResposta aReceber(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId) {
        return despesas.aReceber(usuarioId);
    }

    /** "Recebi": marca a divisão da despesa como recebida (200 com a despesa). Sem divisão: 404. */
    @PostMapping("/{id}/recebido")
    public DespesaResposta receber(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                   @PathVariable("id") String id) {
        return despesas.receber(usuarioId, Parametros.id(id));
    }
}
