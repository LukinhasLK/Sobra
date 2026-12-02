package com.Sobra.Aplicativo.controller;

import com.Sobra.Aplicativo.comum.Parametros;
import com.Sobra.Aplicativo.dto.DespesaDtos.CompraParceladaRequest;
import com.Sobra.Aplicativo.dto.DespesaDtos.CompraParceladaResposta;
import com.Sobra.Aplicativo.seguranca.UsuarioLogado;
import com.Sobra.Aplicativo.service.CompraParceladaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Compras parceladas: criar (uma despesa por mês) e apagar inteira ou da parcela N em diante. */
@RestController
@RequestMapping("/api/v1/despesas/parceladas")
public class CompraParceladaController {

    private final CompraParceladaService servico;

    public CompraParceladaController(CompraParceladaService servico) {
        this.servico = servico;
    }

    /** 201 com o id da compra e as parcelas criadas. */
    @PostMapping
    public ResponseEntity<CompraParceladaResposta> criar(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                                         @RequestBody(required = false) CompraParceladaRequest corpo) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servico.criar(usuarioId, corpo));
    }

    /** 204. Sem a_partir_da_parcela apaga a compra toda; com ela, essa parcela e as seguintes. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> apagar(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                       @PathVariable("id") String id,
                                       @RequestParam(name = "a_partir_da_parcela", required = false) String aPartirDa) {
        servico.apagar(usuarioId, Parametros.id(id), aPartirDa);
        return ResponseEntity.noContent().build();
    }
}
