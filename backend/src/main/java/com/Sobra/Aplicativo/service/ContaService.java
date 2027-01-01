package com.Sobra.Aplicativo.service;

import com.Sobra.Aplicativo.comum.ErroApi;
import com.Sobra.Aplicativo.comum.Parametros;
import com.Sobra.Aplicativo.comum.Validacao;
import com.Sobra.Aplicativo.config.Relogio;
import com.Sobra.Aplicativo.dominio.Dinheiro;
import com.Sobra.Aplicativo.dominio.RegrasContas;
import com.Sobra.Aplicativo.dto.ConfiguracaoDtos.CategoriaRef;
import com.Sobra.Aplicativo.dto.ContaDtos.ContaRequest;
import com.Sobra.Aplicativo.dto.ContaDtos.ContaResposta;
import com.Sobra.Aplicativo.dto.ContaDtos.ContasMesResposta;
import com.Sobra.Aplicativo.dto.ContaDtos.PagamentoRequest;
import com.Sobra.Aplicativo.model.Categoria;
import com.Sobra.Aplicativo.model.ContaFixa;
import com.Sobra.Aplicativo.model.ContaPagamento;
import com.Sobra.Aplicativo.model.Despesa;
import com.Sobra.Aplicativo.repository.CategoriaRepository;
import com.Sobra.Aplicativo.repository.ContaFixaRepository;
import com.Sobra.Aplicativo.repository.ContaPagamentoRepository;
import com.Sobra.Aplicativo.repository.DespesaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Contas do mês. Pagar cria uma despesa normal (entra nos gastos e na sobra do mês);
 * desfazer apaga essa despesa. Tudo filtra pelo usuário da sessão.
 */
@Service
public class ContaService {

    private final ContaFixaRepository contas;
    private final ContaPagamentoRepository pagamentos;
    private final DespesaRepository despesas;
    private final CategoriaRepository categorias;
    private final Relogio relogio;

    public ContaService(ContaFixaRepository contas, ContaPagamentoRepository pagamentos,
                        DespesaRepository despesas, CategoriaRepository categorias, Relogio relogio) {
        this.contas = contas;
        this.pagamentos = pagamentos;
        this.despesas = despesas;
        this.categorias = categorias;
        this.relogio = relogio;
    }

    /** Mês sem contas: 200 com lista vazia e totais 0.00. Ordenado pelo vencimento real. */
    @Transactional(readOnly = true)
    public ContasMesResposta doMes(Long usuarioId, YearMonth mes) {
        Map<Long, ContaPagamento> pagos = pagamentos.doMes(usuarioId, mes.atDay(1)).stream()
                .collect(Collectors.toMap(ContaPagamento::getContaId, Function.identity()));
        // Valor das contas pagas = valor da despesa gerada (editar a conta depois não muda o que foi pago).
        // Uma consulta só para o mês inteiro (sem N+1).
        Map<Long, BigDecimal> valorPago = despesas.findByUsuarioIdAndIdIn(usuarioId,
                        pagos.values().stream().map(ContaPagamento::getDespesaId).toList()).stream()
                .collect(Collectors.toMap(Despesa::getId, Despesa::getValor));
        LocalDate hoje = relogio.hoje();
        List<ContaResposta> lista = contas.ativasNoMes(usuarioId, mes.atDay(1)).stream()
                .map(c -> {
                    ContaPagamento pg = pags(pagos, c);
                    BigDecimal valor = pg == null ? c.getValor() : valorPago.getOrDefault(pg.getDespesaId(), c.getValor());
                    return resposta(c, mes, pg, hoje, valor);
                })
                .sorted(Comparator.comparing(ContaResposta::vencimento).thenComparing(ContaResposta::id))
                .toList();
        BigDecimal pago = BigDecimal.ZERO;
        BigDecimal aPagar = BigDecimal.ZERO;
        for (ContaResposta c : lista) {
            BigDecimal v = new BigDecimal(c.valor());
            if (RegrasContas.PAGA.equals(c.status())) {
                pago = pago.add(v);
            } else {
                aPagar = aPagar.add(v);
            }
        }
        return new ContasMesResposta(Parametros.texto(mes), Dinheiro.texto(aPagar), Dinheiro.texto(pago), lista);
    }

    private static ContaPagamento pags(Map<Long, ContaPagamento> pagos, ContaFixa c) {
        return pagos.get(c.getId());
    }

    @Transactional
    public ContaResposta criar(Long usuarioId, ContaRequest req) {
        Campos c = validar(req);
        ContaFixa conta = new ContaFixa();
        conta.setUsuarioId(usuarioId);                         // sempre o dono da sessão
        conta.setMesInicio(relogio.mesCorrente().atDay(1));
        conta.setCriadoEm(relogio.agora());
        c.aplicarEm(conta);
        contas.saveAndFlush(conta);
        return resposta(conta, relogio.mesCorrente(), null, relogio.hoje(), conta.getValor());
    }

    /** PUT substitui os 4 campos. Confere o dono antes de validar (404 nunca revela o id alheio). */
    @Transactional
    public ContaResposta editar(Long usuarioId, long contaId, ContaRequest req) {
        ContaFixa conta = achar(usuarioId, contaId);
        Campos c = validar(req);
        c.aplicarEm(conta);
        contas.saveAndFlush(conta);
        YearMonth mes = relogio.mesCorrente();
        ContaPagamento pg = pagamentos.findByContaIdAndMesReferencia(contaId, mes.atDay(1)).orElse(null);
        BigDecimal valor = pg == null ? conta.getValor()
                : despesas.findByIdAndUsuarioId(pg.getDespesaId(), usuarioId).map(Despesa::getValor).orElse(conta.getValor());
        return resposta(conta, mes, pg, relogio.hoje(), valor);
    }

    /** Desativa (não apaga): o histórico de pagamentos e as despesas geradas ficam. */
    @Transactional
    public void desativar(Long usuarioId, long contaId) {
        ContaFixa conta = achar(usuarioId, contaId);
        conta.setAtiva(false);
        contas.saveAndFlush(conta);
    }

    /** Cria a despesa com a data do pagamento (padrão hoje) e registra o pagamento do mês. */
    @Transactional
    public ContaResposta pagar(Long usuarioId, long contaId, YearMonth mes, PagamentoRequest req) {
        ContaFixa conta = achar(usuarioId, contaId);
        conferirMes(conta, mes);
        LocalDate hoje = relogio.hoje();
        Validacao v = new Validacao();
        Object dataBruta = req == null ? null : req.data();
        LocalDate dataPagamento = dataBruta == null ? hoje : v.data("data", dataBruta, hoje);
        v.lancarSeHouver();
        if (pagamentos.findByContaIdAndMesReferencia(contaId, mes.atDay(1)).isPresent()) {
            throw ErroApi.contaJaPaga();
        }

        Despesa d = new Despesa();
        d.setUsuarioId(usuarioId);
        d.setCategoria(conta.getCategoria());
        d.setDescricao(conta.getDescricao());
        d.setValor(conta.getValor());
        d.setData(dataPagamento);
        d.setCriadoEm(relogio.agora());
        despesas.saveAndFlush(d);

        ContaPagamento p = new ContaPagamento();
        p.setContaId(contaId);
        p.setMesReferencia(mes.atDay(1));
        p.setPagoEm(dataPagamento);
        p.setDespesaId(d.getId());
        p.setCriadoEm(relogio.agora());
        pagamentos.saveAndFlush(p);
        return resposta(conta, mes, p, hoje, d.getValor());
    }

    /** Apaga o pagamento e a despesa gerada. Não estava paga: 409. */
    @Transactional
    public void desfazerPagamento(Long usuarioId, long contaId, YearMonth mes) {
        conferirMes(achar(usuarioId, contaId), mes);   // achar: conta do usuário (senão 404)
        ContaPagamento p = pagamentos.findByContaIdAndMesReferencia(contaId, mes.atDay(1))
                .orElseThrow(ErroApi::contaNaoPaga);
        pagamentos.delete(p);
        pagamentos.flush();
        // A despesa é do mesmo usuário; o filtro garante que nunca se apague a de outro.
        despesas.findByIdAndUsuarioId(p.getDespesaId(), usuarioId).ifPresent(despesas::delete);
        despesas.flush();
    }

    /** Mês permitido: do mês de cadastro da conta até o mês seguinte ao corrente (adiantar uma conta). */
    private void conferirMes(ContaFixa conta, YearMonth mes) {
        if (mes.isBefore(YearMonth.from(conta.getMesInicio()))) {
            throw ErroApi.validacao("mes", "MES_FORA_DO_PERIODO",
                    "Esta conta só existe a partir de " + Parametros.texto(YearMonth.from(conta.getMesInicio())) + ".");
        }
        if (mes.isAfter(relogio.mesCorrente().plusMonths(1))) {
            throw ErroApi.validacao("mes", "MES_FORA_DO_PERIODO",
                    "Só é possível pagar até o mês seguinte ao atual.");
        }
    }

    private ContaFixa achar(Long usuarioId, long contaId) {
        return contas.findByIdAndUsuarioIdAndAtivaTrue(contaId, usuarioId).orElseThrow(ErroApi::naoEncontrado);
    }

    private Campos validar(ContaRequest req) {
        ContaRequest r = req == null ? new ContaRequest(null, null, null, null) : req;
        Validacao v = new Validacao();
        String descricao = v.texto("descricao", r.descricao(), 1, 120);
        BigDecimal valor = v.valorPositivo("valor", r.valor());
        Categoria categoria = null;
        if (r.categoriaCodigo() == null) {
            v.erro("categoria_codigo", "OBRIGATORIO", "Escolha uma categoria.");
        } else {
            categoria = r.categoriaCodigo() instanceof String codigo
                    ? categorias.findByCodigo(codigo.trim()).orElse(null) : null;
            if (categoria == null) {
                v.erro("categoria_codigo", "CATEGORIA_DESCONHECIDA", "Categoria desconhecida.");
            }
        }
        Integer dia = v.inteiro("dia_vencimento", r.diaVencimento(), 1, 31);
        v.lancarSeHouver();
        return new Campos(descricao, valor, categoria, dia);
    }

    private record Campos(String descricao, BigDecimal valor, Categoria categoria, int dia) {
        void aplicarEm(ContaFixa c) {
            c.setDescricao(descricao);
            c.setValor(valor);
            c.setCategoria(categoria);
            c.setDiaVencimento(dia);
        }
    }

    private static ContaResposta resposta(ContaFixa c, YearMonth mes, ContaPagamento pagamento, LocalDate hoje,
                                         BigDecimal valor) {
        LocalDate vencimento = RegrasContas.vencimento(mes, c.getDiaVencimento());
        Categoria cat = c.getCategoria();
        return new ContaResposta(c.getId(), c.getDescricao(), Dinheiro.texto(valor),
                new CategoriaRef(cat.getCodigo(), cat.getNome()), c.getDiaVencimento(),
                Parametros.dia(vencimento), RegrasContas.status(pagamento != null, vencimento, hoje),
                pagamento == null ? null : Parametros.dia(pagamento.getPagoEm()),
                pagamento == null ? null : pagamento.getDespesaId());
    }
}
