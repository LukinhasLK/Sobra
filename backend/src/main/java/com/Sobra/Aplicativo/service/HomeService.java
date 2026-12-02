package com.Sobra.Aplicativo.service;

import com.Sobra.Aplicativo.comum.ErroApi;
import com.Sobra.Aplicativo.comum.Parametros;
import com.Sobra.Aplicativo.config.Relogio;
import com.Sobra.Aplicativo.dominio.Dinheiro;
import com.Sobra.Aplicativo.dominio.RegrasPrevisao;
import com.Sobra.Aplicativo.dominio.Nomes;
import com.Sobra.Aplicativo.dto.HomeDtos.GastoCategoria;
import com.Sobra.Aplicativo.dto.HomeDtos.HomeResposta;
import com.Sobra.Aplicativo.dto.HomeDtos.Previsao;
import com.Sobra.Aplicativo.dto.HomeDtos.UsuarioHome;
import com.Sobra.Aplicativo.model.Usuario;
import com.Sobra.Aplicativo.repository.DespesaRepository;
import com.Sobra.Aplicativo.repository.RendaVigenciaRepository;
import com.Sobra.Aplicativo.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** OP-10 · RF-10. RN-02: o banco soma; o servidor calcula disponível = renda − gastos. */
@Service
public class HomeService {

    private final UsuarioRepository usuarios;
    private final RendaVigenciaRepository rendas;
    private final DespesaRepository despesas;
    private final ContaService contas;
    private final Relogio relogio;

    public HomeService(UsuarioRepository usuarios, RendaVigenciaRepository rendas, DespesaRepository despesas,
                       ContaService contas, Relogio relogio) {
        this.contas = contas;
        this.relogio = relogio;
        this.usuarios = usuarios;
        this.rendas = rendas;
        this.despesas = despesas;
    }

    @Transactional(readOnly = true)
    public HomeResposta resumo(Long usuarioId, YearMonth mes) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow(ErroApi::naoAutenticado);  // Q1c
        LocalDate inicio = mes.atDay(1);
        LocalDate fim = mes.plusMonths(1).atDay(1);

        BigDecimal renda = rendas.rendaVigente(usuarioId, inicio);                         // Q1a
        List<GastoCategoria> categorias = new ArrayList<>();
        BigDecimal gastos = Dinheiro.ZERO;
        for (Object[] linha : despesas.gastoPorCategoria(usuarioId, inicio, fim)) {       // Q1b
            BigDecimal total = Dinheiro.de(linha[2]);
            gastos = gastos.add(total);
            categorias.add(new GastoCategoria((String) linha[0], (String) linha[1], Dinheiro.texto(total)));
        }
        BigDecimal disponivel = renda == null ? null : renda.subtract(gastos);

        return new HomeResposta(
                Parametros.texto(mes),
                new UsuarioHome(Nomes.primeiroNome(u.getNomeCompleto()), u.getAvatarUrl()),
                Dinheiro.texto(renda),
                Dinheiro.texto(gastos),
                Dinheiro.texto(disponivel),
                categorias,
                previsao(usuarioId, mes, renda, gastos, inicio, fim));
    }

    /** Só o mês corrente, e só com renda; outros meses ou sem renda: null (a Home não mostra o card). */
    private Previsao previsao(Long usuarioId, YearMonth mes, BigDecimal renda, BigDecimal gastos,
                              LocalDate inicio, LocalDate fim) {
        if (renda == null || !mes.equals(relogio.mesCorrente())) {
            return null;
        }
        // Contas fixas pagas E parcelas ficam fora da média diária: são compromissos com data, não ritmo de
        // gasto. Parcelas já nascem lançadas (uma despesa por mês), então já estão em "gastos" e não entram
        // em "a pagar" (senão contaria em dobro); "a pagar" segue sendo só conta fixa ainda não paga.
        BigDecimal deContas = Dinheiro.de(despesas.gastoDeContasDoMes(usuarioId, inicio, fim))
                .add(Dinheiro.de(despesas.gastoDeParcelasDoMes(usuarioId, inicio, fim)));
        BigDecimal aPagar = new BigDecimal(contas.doMes(usuarioId, mes).totalAPagar());
        RegrasPrevisao.Previsao p = RegrasPrevisao.calcular(renda, gastos, deContas, aPagar, relogio.hoje());
        return new Previsao(p.estavel(), p.diaDoMes(), p.diasRestantes(), Dinheiro.texto(p.mediaDiaria()),
                Dinheiro.texto(p.projecaoVariaveis()), Dinheiro.texto(p.contasAPagar()), Dinheiro.texto(p.sobra()));
    }
}
