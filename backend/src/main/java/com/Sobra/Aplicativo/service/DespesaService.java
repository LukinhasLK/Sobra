package com.Sobra.Aplicativo.service;

import com.Sobra.Aplicativo.comum.ErroApi;
import com.Sobra.Aplicativo.comum.Parametros;
import com.Sobra.Aplicativo.comum.Validacao;
import com.Sobra.Aplicativo.config.Relogio;
import com.Sobra.Aplicativo.dominio.Dinheiro;
import com.Sobra.Aplicativo.dto.ConfiguracaoDtos.CategoriaRef;
import com.Sobra.Aplicativo.dto.DespesaDtos.DespesaRequest;
import com.Sobra.Aplicativo.dto.DespesaDtos.DespesaResposta;
import com.Sobra.Aplicativo.dto.DespesaDtos.DespesasMesResposta;
import com.Sobra.Aplicativo.model.Categoria;
import com.Sobra.Aplicativo.model.Despesa;
import com.Sobra.Aplicativo.repository.CategoriaRepository;
import com.Sobra.Aplicativo.repository.DespesaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * OP-11 e OP-12 · RF-11 e RF-12, mais editar e apagar despesa (D-11 revisada).
 * Toda leitura e escrita filtra pelo usuário da sessão (regra 2 da seção 5.12).
 */
@Service
public class DespesaService {

    private final DespesaRepository despesas;
    private final CategoriaRepository categorias;
    private final Relogio relogio;

    public DespesaService(DespesaRepository despesas, CategoriaRepository categorias, Relogio relogio) {
        this.despesas = despesas;
        this.categorias = categorias;
        this.relogio = relogio;
    }

    /** Mês sem despesas: 200 com lista vazia e total "0.00" (nunca 404). */
    @Transactional(readOnly = true)
    public DespesasMesResposta doMes(Long usuarioId, YearMonth mes) {
        LocalDate inicio = mes.atDay(1);
        LocalDate fim = mes.plusMonths(1).atDay(1);
        List<DespesaResposta> lista = despesas.doMes(usuarioId, inicio, fim).stream()   // Q2a
                .map(DespesaService::resposta)
                .toList();
        BigDecimal total = despesas.totalDoMes(usuarioId, inicio, fim);                   // Q2b
        return new DespesasMesResposta(Parametros.texto(mes), Dinheiro.texto(total), lista);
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
        return resposta(d);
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
        return resposta(d);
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
        despesas.delete(d);
        despesas.flush();                   // o DELETE vai ao banco agora, dentro da transação
    }

    /**
     * Validação compartilhada por POST e PUT: acumula todos os erros e lança um único 422
     * com a lista de campos (formato único de erro da seção 6.2).
     */
    private Campos validar(DespesaRequest req) {
        DespesaRequest r = req == null ? new DespesaRequest(null, null, null, null) : req;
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
        v.lancarSeHouver();
        return new Campos(descricao, categoria, data, valor);
    }

    /** Os 4 campos já validados; aplicarEm copia para a entidade (usado no criar e no editar). */
    private record Campos(String descricao, Categoria categoria, LocalDate data, BigDecimal valor) {
        void aplicarEm(Despesa d) {
            d.setDescricao(descricao);
            d.setCategoria(categoria);
            d.setData(data);
            d.setValor(valor);
        }
    }

    private static DespesaResposta resposta(Despesa d) {
        Categoria c = d.getCategoria();
        return new DespesaResposta(d.getId(), d.getDescricao(), new CategoriaRef(c.getCodigo(), c.getNome()),
                Parametros.dia(d.getData()), Dinheiro.texto(d.getValor()));
    }
}
