package com.Sobra.Aplicativo.service;

import com.Sobra.Aplicativo.comum.ErroApi;
import com.Sobra.Aplicativo.comum.Validacao;
import com.Sobra.Aplicativo.config.Relogio;
import com.Sobra.Aplicativo.dominio.RegrasParcelas;
import com.Sobra.Aplicativo.dto.DespesaDtos.CompraParceladaRequest;
import com.Sobra.Aplicativo.dto.DespesaDtos.CompraParceladaResposta;
import com.Sobra.Aplicativo.model.Categoria;
import com.Sobra.Aplicativo.model.CompraParcelada;
import com.Sobra.Aplicativo.model.Despesa;
import com.Sobra.Aplicativo.repository.CategoriaRepository;
import com.Sobra.Aplicativo.repository.CompraParceladaRepository;
import com.Sobra.Aplicativo.repository.DespesaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Compra parcelada: cria uma despesa por mês a partir do mês da compra e apaga a compra inteira
 * ou só de uma parcela em diante. Tudo filtrado pelo usuário da sessão.
 */
@Service
public class CompraParceladaService {

    private final CompraParceladaRepository compras;
    private final DespesaRepository despesas;
    private final CategoriaRepository categorias;
    private final DespesaService despesaService;
    private final Relogio relogio;

    public CompraParceladaService(CompraParceladaRepository compras, DespesaRepository despesas,
                                  CategoriaRepository categorias, DespesaService despesaService, Relogio relogio) {
        this.compras = compras;
        this.despesas = despesas;
        this.categorias = categorias;
        this.despesaService = despesaService;
        this.relogio = relogio;
    }

    @Transactional
    public CompraParceladaResposta criar(Long usuarioId, CompraParceladaRequest req) {
        CompraParceladaRequest r = req == null ? new CompraParceladaRequest(null, null, null, null, null) : req;
        Validacao v = new Validacao();
        // 110 e não 120: sobra espaço para o sufixo " (24/24)" na descrição de cada parcela.
        String descricao = v.texto("descricao", r.descricao(), 1, 110);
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
        LocalDate data = v.data("data", r.data(), relogio.hoje());
        BigDecimal total = v.valorPositivo("valor_total", r.valorTotal());
        Integer n = v.inteiro("parcelas", r.parcelas(), RegrasParcelas.MIN_PARCELAS, RegrasParcelas.MAX_PARCELAS);
        if (total != null && n != null && total.compareTo(new BigDecimal("0.01").multiply(BigDecimal.valueOf(n))) < 0) {
            v.erro("valor_total", "FORA_DO_LIMITE", "O valor é pequeno demais para tantas parcelas.");
        }
        v.lancarSeHouver();

        CompraParcelada compra = new CompraParcelada();
        compra.setUsuarioId(usuarioId);
        compra.setCategoriaId(categoria.getId());
        compra.setDescricao(descricao);
        compra.setValorTotal(total);
        compra.setParcelas(n.shortValue());
        compra.setDataPrimeira(data);
        compra.setCriadoEm(relogio.agora());
        compras.saveAndFlush(compra);

        List<BigDecimal> valores = RegrasParcelas.dividir(total, n);
        List<Despesa> criadas = new ArrayList<>();
        for (int k = 1; k <= n; k++) {
            Despesa d = new Despesa();
            d.setUsuarioId(usuarioId);
            d.setCategoria(categoria);
            d.setDescricao(RegrasParcelas.descricao(descricao, k, n));
            d.setValor(valores.get(k - 1));
            d.setData(RegrasParcelas.dataDaParcela(data, k));
            d.setCompraId(compra.getId());
            d.setParcelaNumero((short) k);
            d.setCriadoEm(relogio.agora());
            criadas.add(despesas.save(d));
        }
        despesas.flush();
        return new CompraParceladaResposta(compra.getId(), despesaService.respostas(criadas));
    }

    /**
     * Apaga a compra inteira (aPartirDaParcela nulo ou 1) ou só da parcela N em diante ("esta e as próximas").
     * Compra inexistente ou de outro usuário: 404.
     */
    @Transactional
    public void apagar(Long usuarioId, long compraId, Object aPartirDaParcela) {
        CompraParcelada compra = compras.findByIdAndUsuarioId(compraId, usuarioId).orElseThrow(ErroApi::naoEncontrado);
        int n = 1;
        if (aPartirDaParcela != null) {
            Validacao v = new Validacao();
            Integer lido = v.inteiro("a_partir_da_parcela", aPartirDaParcela, 1, compra.getParcelas());
            v.lancarSeHouver();
            n = lido;
        }
        despesas.apagarAPartirDaParcela(compra.getId(), (short) n);   // divisões vão junto (CASCADE)
        if (despesas.countByCompraId(compra.getId()) == 0) {
            compras.delete(compra);
            compras.flush();
        }
    }
}
