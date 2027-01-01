package com.Sobra.Aplicativo.service;

import com.Sobra.Aplicativo.comum.ErroApi;
import com.Sobra.Aplicativo.comum.Parametros;
import com.Sobra.Aplicativo.comum.Validacao;
import com.Sobra.Aplicativo.config.Relogio;
import com.Sobra.Aplicativo.dominio.Dinheiro;
import com.Sobra.Aplicativo.dto.ConfiguracaoDtos.CategoriaRef;
import com.Sobra.Aplicativo.dto.DespesaDtos.AReceberItem;
import com.Sobra.Aplicativo.dto.DespesaDtos.AReceberResposta;
import com.Sobra.Aplicativo.dto.DespesaDtos.DespesaRequest;
import com.Sobra.Aplicativo.dto.DespesaDtos.DivisaoInfo;
import com.Sobra.Aplicativo.dto.DespesaDtos.DivisaoRequest;
import com.Sobra.Aplicativo.dto.DespesaDtos.ParcelaInfo;
import com.Sobra.Aplicativo.dto.DespesaDtos.DespesaResposta;
import com.Sobra.Aplicativo.dto.DespesaDtos.DespesasMesResposta;
import com.Sobra.Aplicativo.model.Categoria;
import com.Sobra.Aplicativo.model.CompraParcelada;
import com.Sobra.Aplicativo.model.Despesa;
import com.Sobra.Aplicativo.model.Divisao;
import com.Sobra.Aplicativo.repository.CategoriaRepository;
import com.Sobra.Aplicativo.repository.CompraParceladaRepository;
import com.Sobra.Aplicativo.repository.DespesaRepository;
import com.Sobra.Aplicativo.repository.DivisaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * OP-11 e OP-12 · RF-11 e RF-12, mais editar e apagar despesa (D-11 revisada).
 * Toda leitura e escrita filtra pelo usuário da sessão (regra 2 da seção 5.12).
 */
@Service
public class DespesaService {

    private final DespesaRepository despesas;
    private final CategoriaRepository categorias;
    private final DivisaoRepository divisoes;
    private final CompraParceladaRepository compras;
    private final Relogio relogio;

    public DespesaService(DespesaRepository despesas, CategoriaRepository categorias, DivisaoRepository divisoes,
                          CompraParceladaRepository compras, Relogio relogio) {
        this.despesas = despesas;
        this.categorias = categorias;
        this.divisoes = divisoes;
        this.compras = compras;
        this.relogio = relogio;
    }

    /** Mês sem despesas: 200 com lista vazia e total "0.00" (nunca 404). */
    @Transactional(readOnly = true)
    public DespesasMesResposta doMes(Long usuarioId, YearMonth mes) {
        LocalDate inicio = mes.atDay(1);
        LocalDate fim = mes.plusMonths(1).atDay(1);
        List<DespesaResposta> lista = respostas(despesas.doMes(usuarioId, inicio, fim));  // Q2a
        BigDecimal total = despesas.totalDoMes(usuarioId, inicio, fim);                   // Q2b
        BigDecimal recebido = Dinheiro.de(divisoes.recebidoDoMes(usuarioId, inicio, fim));
        return new DespesasMesResposta(Parametros.texto(mes), Dinheiro.texto(total), lista, Dinheiro.texto(recebido));
    }

    /** Uma despesa do usuário (o app usa na edição para ler divisão e parcela). Alheia ou inexistente: 404. */
    @Transactional(readOnly = true)
    public DespesaResposta buscar(Long usuarioId, long despesaId) {
        Despesa d = despesas.findByIdAndUsuarioId(despesaId, usuarioId).orElseThrow(ErroApi::naoEncontrado);
        return respostas(List.of(d)).get(0);
    }

    /** Quem ainda deve quanto (todas as despesas com divisão não recebida, de qualquer mês). */
    @Transactional(readOnly = true)
    public AReceberResposta aReceber(Long usuarioId) {
        BigDecimal total = Dinheiro.ZERO;
        List<AReceberItem> itens = new java.util.ArrayList<>();
        for (Object[] l : divisoes.pendentes(usuarioId)) {
            BigDecimal valor = Dinheiro.de(l[4]);
            total = total.add(valor);
            // consulta nativa: a data volta como java.sql.Date; toString dá "AAAA-MM-DD"
            itens.add(new AReceberItem(((Number) l[0]).longValue(), (String) l[1], l[2].toString(),
                    (String) l[3], Dinheiro.texto(valor)));
        }
        return new AReceberResposta(Dinheiro.texto(total), itens);
    }

    /**
     * "Recebi": marca a divisão como recebida. Só a partir daqui o valor abate dos gastos do mês (Home e previsão):
     * enquanto a pessoa não pagou, o dinheiro ainda não voltou, então o gasto fica inteiro. Repetir é inofensivo.
     */
    @Transactional
    public DespesaResposta receber(Long usuarioId, long despesaId) {
        Despesa d = despesas.findByIdAndUsuarioId(despesaId, usuarioId).orElseThrow(ErroApi::naoEncontrado);
        Divisao v = divisoes.findByDespesaId(d.getId()).orElseThrow(ErroApi::naoEncontrado);
        if (!v.isRecebido()) {
            v.setRecebido(true);
            v.setRecebidoEm(relogio.hoje());
            divisoes.saveAndFlush(v);
        }
        return respostas(List.of(d)).get(0);
    }

    /** OP-12: cria a despesa sempre no nome do dono da sessão. */
    @Transactional
    public DespesaResposta criar(Long usuarioId, DespesaRequest req) {
        Campos c = validar(req);

        Despesa d = new Despesa();
        d.setUsuarioId(usuarioId);          // sempre o dono da sessão
        c.aplicarEm(d);
        d.setCriadoEm(relogio.agora());
        despesas.saveAndFlush(d);
        sincronizarDivisao(d, c.divisao());
        return respostas(List.of(d)).get(0);
    }

    /**
     * Edição: o corpo é o MESMO do POST e passa pelas MESMAS validações (um PUT substitui os 4 campos;
     * não é edição parcial).
     *
     * A ordem importa: primeiro confere o dono, depois valida. Assim, a despesa de outro usuário
     * responde 404 mesmo com corpo inválido, e o 422 nunca revela que aquele id existe.
     */
    @Transactional
    public DespesaResposta editar(Long usuarioId, long despesaId, DespesaRequest req) {
        // findByIdAndUsuarioId já filtra pelo dono: inexistente e "de outro usuário" caem no mesmo 404.
        Despesa d = despesas.findByIdAndUsuarioId(despesaId, usuarioId).orElseThrow(ErroApi::naoEncontrado);
        Campos c = validar(req);

        // A entidade "d" está gerenciada pelo JPA dentro desta transação: basta alterar os campos
        // que o Hibernate gera o UPDATE sozinho (dirty checking). O saveAndFlush só antecipa esse
        // UPDATE para agora, como no criar, para um erro do banco estourar aqui e não depois da resposta.
        // usuario_id e criado_em não mudam: o dono é sempre o mesmo e criado_em é "updatable = false".
        c.aplicarEm(d);
        despesas.saveAndFlush(d);
        sincronizarDivisao(d, c.divisao());
        return respostas(List.of(d)).get(0);
    }

    /**
     * Cria, atualiza ou remove a divisão para bater com o pedido (o PUT substitui tudo).
     * Se já existia, mantém o estado "recebido" (editar o nome não desfaz o recebimento).
     */
    private void sincronizarDivisao(Despesa d, DivisaoCampos nova) {
        Divisao atual = divisoes.findByDespesaId(d.getId()).orElse(null);
        if (nova == null) {
            if (atual != null) {
                divisoes.delete(atual);
                divisoes.flush();
            }
            return;
        }
        Divisao v = atual != null ? atual : new Divisao();
        v.setDespesaId(d.getId());
        v.setPessoa(nova.pessoa());
        v.setValor(nova.valor());
        divisoes.saveAndFlush(v);
    }

    /**
     * Exclusão definitiva (não há "apagada" nem lixeira). Inexistente ou de outro usuário: 404.
     * Por isso apagar duas vezes dá 404 na segunda: o recurso já não existe.
     */
    @Transactional
    public void apagar(Long usuarioId, long despesaId) {
        // Mesmo padrão do editar: buscar já filtrando pelo dono e só então apagar.
        // (Um "deleteById" direto apagaria a despesa de qualquer usuário: nunca use sem o filtro.)
        Despesa d = despesas.findByIdAndUsuarioId(despesaId, usuarioId).orElseThrow(ErroApi::naoEncontrado);
        Long compraId = d.getCompraId();
        despesas.delete(d);                 // a divisão (se houver) vai junto: ON DELETE CASCADE
        despesas.flush();                   // o DELETE vai ao banco agora, dentro da transação
        // Apagou a última parcela ("só esta" em todas): a compra vazia não tem mais razão de existir.
        if (compraId != null && despesas.countByCompraId(compraId) == 0) {
            compras.deleteById(compraId);
        }
    }

    /**
     * Validação compartilhada por POST e PUT: acumula todos os erros e lança um único 422
     * com a lista de campos (formato único de erro da seção 6.2).
     */
    private Campos validar(DespesaRequest req) {
        DespesaRequest r = req == null ? new DespesaRequest(null, null, null, null, null) : req;
        Validacao v = new Validacao();
        String descricao = v.texto("descricao", r.descricao(), 1, 120);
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
        BigDecimal valor = v.valorPositivo("valor", r.valor());
        DivisaoCampos divisao = null;
        DivisaoRequest dr = r.divisao();
        if (dr != null) {
            String pessoa = v.texto("divisao_pessoa", dr.pessoa(), 1, 60);
            BigDecimal deve = v.valorPositivo("divisao_valor", dr.valor());
            if (deve != null && valor != null && deve.compareTo(valor) > 0) {
                v.erro("divisao_valor", "FORA_DO_LIMITE", "A parte da outra pessoa não pode passar do valor do gasto.");
            }
            if (pessoa != null && deve != null) {
                divisao = new DivisaoCampos(pessoa, deve);
            }
        }
        v.lancarSeHouver();
        return new Campos(descricao, categoria, data, valor, divisao);
    }

    private record DivisaoCampos(String pessoa, BigDecimal valor) {
    }

    /** Os campos já validados; aplicarEm copia para a entidade (usado no criar e no editar). */
    private record Campos(String descricao, Categoria categoria, LocalDate data, BigDecimal valor,
                          DivisaoCampos divisao) {
        void aplicarEm(Despesa d) {
            d.setDescricao(descricao);
            d.setCategoria(categoria);
            d.setData(data);
            d.setValor(valor);
        }
    }

    /**
     * Monta as respostas de várias despesas com 2 consultas extras (compras e divisões), sem N+1.
     * Usado também por quem cria parcelas (CompraParceladaService).
     */
    List<DespesaResposta> respostas(List<Despesa> lista) {
        Set<Long> ids = lista.stream().map(Despesa::getId).collect(Collectors.toSet());
        Map<Long, Divisao> divisaoPorDespesa = new HashMap<>();
        if (!ids.isEmpty()) {
            divisoes.findByDespesaIdIn(ids).forEach(v -> divisaoPorDespesa.put(v.getDespesaId(), v));
        }
        Set<Long> compraIds = lista.stream().map(Despesa::getCompraId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, CompraParcelada> compraPorId = new HashMap<>();
        if (!compraIds.isEmpty()) {
            compras.findAllById(compraIds).forEach(c -> compraPorId.put(c.getId(), c));
        }
        return lista.stream().map(d -> {
            Categoria c = d.getCategoria();
            CompraParcelada compra = d.getCompraId() == null ? null : compraPorId.get(d.getCompraId());
            ParcelaInfo parcela = compra == null ? null : new ParcelaInfo(compra.getId(),
                    d.getParcelaNumero(), compra.getParcelas(), Dinheiro.texto(compra.getValorTotal()));
            Divisao v = divisaoPorDespesa.get(d.getId());
            DivisaoInfo divisao = v == null ? null
                    : new DivisaoInfo(v.getPessoa(), Dinheiro.texto(v.getValor()), v.isRecebido());
            return new DespesaResposta(d.getId(), d.getDescricao(), new CategoriaRef(c.getCodigo(), c.getNome()),
                    Parametros.dia(d.getData()), Dinheiro.texto(d.getValor()), parcela, divisao);
        }).toList();
    }
}
