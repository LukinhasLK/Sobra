package com.Sobra.Aplicativo.controller;

import com.Sobra.Aplicativo.comum.Parametros;
import com.Sobra.Aplicativo.config.Relogio;
import com.Sobra.Aplicativo.dto.ContaDtos.ContaRequest;
import com.Sobra.Aplicativo.dto.ContaDtos.ContaResposta;
import com.Sobra.Aplicativo.dto.ContaDtos.ContasMesResposta;
import com.Sobra.Aplicativo.dto.ContaDtos.PagamentoRequest;
import com.Sobra.Aplicativo.seguranca.UsuarioLogado;
import com.Sobra.Aplicativo.service.ContaService;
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

/** Contas do mês: listar, criar, editar, desativar, marcar como paga e desfazer o pagamento. */
@RestController
@RequestMapping("/api/v1/contas")
public class ContaController {

    private final ContaService contas;
    private final Relogio relogio;

    public ContaController(ContaService contas, Relogio relogio) {
        this.contas = contas;
        this.relogio = relogio;
    }

    @GetMapping
    public ContasMesResposta doMes(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                   @RequestParam(name = "mes", required = false) String mes) {
        return contas.doMes(usuarioId, Parametros.mes(mes, relogio.mesCorrente()));
    }

    @PostMapping
    public ResponseEntity<ContaResposta> criar(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                               @RequestBody(required = false) ContaRequest corpo) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contas.criar(usuarioId, corpo));
    }

    /** O id chega como String para "abc" dar 404 e não 400 (igual às despesas). */
    @PutMapping("/{id}")
    public ContaResposta editar(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                @PathVariable("id") String id,
                                @RequestBody(required = false) ContaRequest corpo) {
        return contas.editar(usuarioId, Parametros.id(id), corpo);
    }

    /** Desativa a conta (não aparece mais); as despesas já geradas continuam. 204 sem corpo. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desativar(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                          @PathVariable("id") String id) {
        contas.desativar(usuarioId, Parametros.id(id));
        return ResponseEntity.noContent().build();
    }

    /** Marca como paga no mês (?mes=AAAA-MM, padrão o corrente) e cria a despesa. Corpo opcional: {"data"}. */
    @PostMapping("/{id}/pagamento")
    public ContaResposta pagar(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                               @PathVariable("id") String id,
                               @RequestParam(name = "mes", required = false) String mes,
                               @RequestBody(required = false) PagamentoRequest corpo) {
        return contas.pagar(usuarioId, Parametros.id(id), Parametros.mes(mes, relogio.mesCorrente()), corpo);
    }

    /** Desfaz o pagamento do mês e apaga a despesa gerada. 204 sem corpo (igual a apagar despesa). */
    @DeleteMapping("/{id}/pagamento")
    public ResponseEntity<Void> desfazer(@RequestAttribute(UsuarioLogado.ATRIBUTO) Long usuarioId,
                                         @PathVariable("id") String id,
                                         @RequestParam(name = "mes", required = false) String mes) {
        contas.desfazerPagamento(usuarioId, Parametros.id(id), Parametros.mes(mes, relogio.mesCorrente()));
        return ResponseEntity.noContent().build();
    }
}
