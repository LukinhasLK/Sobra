package com.Sobra.Aplicativo.api;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.Sobra.Aplicativo.api.HomeEGastosApiTest.despesa;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Compras parceladas, divisão de conta ("a receber") e previsão com parcelas.
 * Relógio fixo em 2026-09-18; cada teste usa um usuário novo.
 */
class ParcelasEDivisaoApiTest extends ApiTeste {

    private Resposta delete(String caminho, String token) {
        return enviar("DELETE", caminho, null, token);
    }

    private static String compra(String descricao, String data, String total, int parcelas) {
        return """
                {"descricao": "%s", "categoria_codigo": "MORADIA", "data": "%s", "valor_total": "%s", "parcelas": %d}
                """.formatted(descricao, data, total, parcelas);
    }

    private long criarCompra(String token, String descricao, String data, String total, int parcelas) {
        Resposta r = post("/api/v1/despesas/parceladas", compra(descricao, data, total, parcelas), token);
        assertEquals(201, r.status(), r.bruta().body());
        return ((BigDecimal) r.em("compra_id")).longValue();
    }

    private long criarDespesa(String token, String json) {
        Resposta r = post("/api/v1/despesas", json, token);
        assertEquals(201, r.status(), r.bruta().body());
        return ((BigDecimal) r.em("id")).longValue();
    }

    private long contar(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    // ------------------------------------------------------------------ parcelas

    @Test
    void criaUmaDespesaPorMesComCentavosCertos() {
        String t = novoUsuario();
        Resposta r = post("/api/v1/despesas/parceladas", compra("Geladeira", "2026-08-31", "100.00", 3), t);
        assertEquals(201, r.status(), r.bruta().body());
        assertEquals(3, r.lista("parcelas").size());
        assertEquals("Geladeira (1/3)", r.texto("parcelas.0.descricao"));
        assertEquals("2026-08-31", r.texto("parcelas.0.data"));
        dinheiro("33.34", r.em("parcelas.0.valor"));            // a diferença vai na primeira
        assertEquals("Geladeira (2/3)", r.texto("parcelas.1.descricao"));
        assertEquals("2026-09-30", r.texto("parcelas.1.data"));   // dia 31 vira 30
        dinheiro("33.33", r.em("parcelas.1.valor"));
        assertEquals("2026-10-31", r.texto("parcelas.2.data"));
        assertEquals("3", r.texto("parcelas.2.parcela.total_parcelas"));

        // a soma das parcelas é exatamente o total
        assertEquals(0, new BigDecimal("100.00").compareTo(jdbc.queryForObject(
                "SELECT SUM(valor) FROM despesa WHERE compra_id = ?", BigDecimal.class, r.em("compra_id"))));

        // entram nos gastos do mês de cada parcela, com "n/total" na lista
        Resposta set = get("/api/v1/despesas?mes=2026-09", t);
        assertEquals(1, set.lista("despesas").size());
        assertEquals("2", set.texto("despesas.0.parcela.numero"));
        assertEquals("3", set.texto("despesas.0.parcela.total_parcelas"));
        Resposta out = get("/api/v1/despesas?mes=2026-10", t);
        dinheiro("33.33", out.em("total"));
    }

    @Test
    void validaParcelasEValor() {
        String t = novoUsuario();
        erroDeCampo(post("/api/v1/despesas/parceladas", compra("X", "2026-09-01", "100.00", 1), t), "parcelas", "FORA_DO_LIMITE");
        erroDeCampo(post("/api/v1/despesas/parceladas", compra("X", "2026-09-01", "100.00", 25), t), "parcelas", "FORA_DO_LIMITE");
        erroDeCampo(post("/api/v1/despesas/parceladas", compra("X", "2026-09-01", "0.10", 24), t), "valor_total", "FORA_DO_LIMITE");
        erroDeCampo(post("/api/v1/despesas/parceladas", compra("X", "2026-10-01", "100.00", 3), t), "data", "DATA_INVALIDA");
        erro(post("/api/v1/despesas/parceladas", compra("X", "2026-09-01", "100.00", 3), null), 401, "NAO_AUTENTICADO");
    }

    @Test
    void apagarACompraInteira() {
        String t = novoUsuario();
        long id = criarCompra(t, "TV", "2026-08-10", "1000.00", 4);
        assertEquals(204, delete("/api/v1/despesas/parceladas/" + id, t).status());
        assertEquals(0, contar("SELECT COUNT(*) FROM despesa WHERE compra_id = ?", id));
        assertEquals(0, contar("SELECT COUNT(*) FROM compra_parcelada WHERE id = ?", id));
        assertEquals(404, delete("/api/v1/despesas/parceladas/" + id, t).status());   // já não existe
    }

    @Test
    void apagarSoAsParcelasFuturas() {
        String t = novoUsuario();
        long id = criarCompra(t, "TV", "2026-08-10", "1000.00", 4);   // ago, set, out, nov
        // "esta e as próximas" a partir da 3ª: ficam a 1ª e a 2ª
        assertEquals(204, delete("/api/v1/despesas/parceladas/" + id + "?a_partir_da_parcela=3", t).status());
        assertEquals(2, contar("SELECT COUNT(*) FROM despesa WHERE compra_id = ?", id));
        assertEquals(1, contar("SELECT COUNT(*) FROM compra_parcelada WHERE id = ?", id));
        assertEquals(0, get("/api/v1/despesas?mes=2026-10", t).lista("despesas").size());
        assertEquals(1, get("/api/v1/despesas?mes=2026-09", t).lista("despesas").size());
        erroDeCampo(delete("/api/v1/despesas/parceladas/" + id + "?a_partir_da_parcela=9", t),
                "a_partir_da_parcela", "FORA_DO_LIMITE");
    }

    @Test
    void apagarSoUmaParcelaPeloEndpointDeDespesa() {
        String t = novoUsuario();
        Resposta r = post("/api/v1/despesas/parceladas", compra("Sofá", "2026-09-01", "300.00", 3), t);
        long primeira = ((BigDecimal) r.em("parcelas.0.id")).longValue();
        assertEquals(204, delete("/api/v1/despesas/" + primeira, t).status());
        assertEquals(2, contar("SELECT COUNT(*) FROM despesa WHERE compra_id = ?", r.em("compra_id")));
        // apagando as restantes uma a uma, a compra vazia some
        for (int i = 1; i <= 2; i++) {
            delete("/api/v1/despesas/" + ((BigDecimal) r.em("parcelas." + i + ".id")).longValue(), t);
        }
        assertEquals(0, contar("SELECT COUNT(*) FROM compra_parcelada WHERE id = ?", r.em("compra_id")));
    }

    @Test
    void usuarioNaoApagaCompraDeOutro() {
        String dono = novoUsuario();
        String outro = novoUsuario();
        long id = criarCompra(dono, "TV", "2026-08-10", "1000.00", 4);
        erro(delete("/api/v1/despesas/parceladas/" + id, outro), 404, "NAO_ENCONTRADO");
        assertEquals(4, contar("SELECT COUNT(*) FROM despesa WHERE compra_id = ?", id));
        assertEquals(0, get("/api/v1/despesas?mes=2026-09", outro).lista("despesas").size());
    }

    // ------------------------------------------------------------------ previsão

    @Test
    void parcelasFicamForaDaMediaDiariaEJaEstaoNosGastos() {
        String t = novoUsuario();
        put("/api/v1/configuracao/renda", "{\"valor\": \"5000.00\"}", t);
        // Parcela 3/3 cai em 2026-09-25: depois de "hoje" (18), mas já é gasto de setembro.
        criarCompra(t, "Notebook", "2026-07-25", "900.00", 3);
        criarDespesa(t, despesa("Mercado", "ALIMENTACAO", "2026-09-05", "180.00"));

        Resposta h = get("/api/v1/home?mes=2026-09", t);
        dinheiro("480.00", h.em("gastos"));
        // variáveis = 180 → projeção 180 × 12 / 18 = 120 (se a parcela entrasse na média seria 320)
        dinheiro("120.00", h.em("previsao.projecao_variaveis"));
        dinheiro("0.00", h.em("previsao.contas_a_pagar"));     // parcela não conta como "a pagar": já está lançada
        dinheiro("4400.00", h.em("previsao.sobra_prevista"));  // 5000 − 480 − 120
    }

    // ------------------------------------------------------------------ dividir conta

    private static String despesaDividida(String descricao, String valor, String pessoa, String deve) {
        return """
                {"descricao": "%s", "categoria_codigo": "LAZER", "data": "2026-09-10", "valor": "%s",
                 "divisao": {"pessoa": "%s", "valor": "%s"}}
                """.formatted(descricao, valor, pessoa, deve);
    }

    @Test
    void divisaoNaoAbateAteReceberEDepoisAbate() {
        String t = novoUsuario();
        put("/api/v1/configuracao/renda", "{\"valor\": \"3000.00\"}", t);
        Resposta c = post("/api/v1/despesas", despesaDividida("Pizza", "200.00", "Ana", "80.00"), t);
        assertEquals(201, c.status(), c.bruta().body());
        long id = ((BigDecimal) c.em("id")).longValue();
        dinheiro("200.00", c.em("valor"));                        // o gasto continua com o total pago
        assertEquals("Ana", c.texto("divisao.pessoa"));
        assertEquals("false", c.texto("divisao.recebido"));

        // pendente: Home e lista mostram o gasto inteiro
        dinheiro("200.00", get("/api/v1/home?mes=2026-09", t).em("gastos"));
        Resposta ar = get("/api/v1/despesas/a-receber", t);
        dinheiro("80.00", ar.em("total"));
        assertEquals("Ana", ar.texto("itens.0.pessoa"));
        assertEquals("Pizza", ar.texto("itens.0.descricao"));
        assertEquals("2026-09-10", ar.texto("itens.0.data"));

        // recebi: abate na Home, mas o item da lista segue com o valor total
        Resposta rec = post("/api/v1/despesas/" + id + "/recebido", null, t);
        assertEquals(200, rec.status(), rec.bruta().body());
        assertEquals("true", rec.texto("divisao.recebido"));
        Resposta home = get("/api/v1/home?mes=2026-09", t);
        dinheiro("120.00", home.em("gastos"));
        dinheiro("2880.00", home.em("disponivel"));
        dinheiro("120.00", home.em("categorias.0.valor"));
        Resposta lista = get("/api/v1/despesas?mes=2026-09", t);
        dinheiro("200.00", lista.em("despesas.0.valor"));
        dinheiro("80.00", lista.em("total_recebido"));
        dinheiro("0.00", get("/api/v1/despesas/a-receber", t).em("total"));
        assertEquals(200, post("/api/v1/despesas/" + id + "/recebido", null, t).status());   // repetir é inofensivo
        dinheiro("120.00", get("/api/v1/home?mes=2026-09", t).em("gastos"));
    }

    @Test
    void previsaoAbateDivisaoSoDepoisDeReceber() {
        String t = novoUsuario();
        put("/api/v1/configuracao/renda", "{\"valor\": \"5000.00\"}", t);
        long id = criarDespesa(t, despesaDividida("Jantar", "180.00", "Bia", "90.00"));
        // 180 em 18 dias → ritmo 10/dia; 12 restantes → projeção 120; sobra 5000 − 180 − 120
        dinheiro("4700.00", get("/api/v1/home?mes=2026-09", t).em("previsao.sobra_prevista"));
        post("/api/v1/despesas/" + id + "/recebido", null, t);
        // gasto líquido 90 → ritmo 5/dia → projeção 60; sobra 5000 − 90 − 60
        dinheiro("4850.00", get("/api/v1/home?mes=2026-09", t).em("previsao.sobra_prevista"));
    }

    @Test
    void editarDivisaoMantemRecebidoERemoverApagaAPendencia() {
        String t = novoUsuario();
        long id = criarDespesa(t, despesaDividida("Cinema", "100.00", "Caio", "50.00"));
        post("/api/v1/despesas/" + id + "/recebido", null, t);

        Resposta e = put("/api/v1/despesas/" + id, despesaDividida("Cinema", "100.00", "Caio S.", "40.00"), t);
        assertEquals(200, e.status(), e.bruta().body());
        assertEquals("Caio S.", e.texto("divisao.pessoa"));
        assertEquals("true", e.texto("divisao.recebido"));

        Resposta sem = put("/api/v1/despesas/" + id, despesa("Cinema", "LAZER", "2026-09-10", "100.00"), t);
        assertNull(sem.em("divisao"));
        assertEquals(0, contar("SELECT COUNT(*) FROM divisao WHERE despesa_id = ?", id));
    }

    @Test
    void validaDivisao() {
        String t = novoUsuario();
        erroDeCampo(post("/api/v1/despesas", despesaDividida("X", "100.00", "Ana", "100.01"), t), "divisao_valor", "FORA_DO_LIMITE");
        erroDeCampo(post("/api/v1/despesas", despesaDividida("X", "100.00", "", "10.00"), t), "divisao_pessoa", "OBRIGATORIO");
        erroDeCampo(post("/api/v1/despesas", despesaDividida("X", "100.00", "Ana", "0"), t), "divisao_valor", "DEVE_SER_POSITIVO");
        // despesa sem divisão: marcar recebido dá 404
        long id = criarDespesa(t, despesa("Mercado", "ALIMENTACAO", "2026-09-10", "10.00"));
        erro(post("/api/v1/despesas/" + id + "/recebido", null, t), 404, "NAO_ENCONTRADO");
    }

    @Test
    void buscarDespesaDevolveDivisaoEIsolaUsuarios() {
        String dono = novoUsuario();
        long id = criarDespesa(dono, despesaDividida("Pizza", "200.00", "Ana", "80.00"));
        Resposta r = get("/api/v1/despesas/" + id, dono);
        assertEquals(200, r.status(), r.bruta().body());
        assertEquals("Ana", r.texto("divisao.pessoa"));
        erro(get("/api/v1/despesas/" + id, novoUsuario()), 404, "NAO_ENCONTRADO");
    }

    @Test
    void usuarioNaoVeNemRecebeDivisaoDeOutro() {
        String dono = novoUsuario();
        String outro = novoUsuario();
        long id = criarDespesa(dono, despesaDividida("Pizza", "200.00", "Ana", "80.00"));
        erro(post("/api/v1/despesas/" + id + "/recebido", null, outro), 404, "NAO_ENCONTRADO");
        dinheiro("0.00", get("/api/v1/despesas/a-receber", outro).em("total"));
        assertEquals(0, get("/api/v1/despesas/a-receber", outro).lista("itens").size());
        dinheiro("80.00", get("/api/v1/despesas/a-receber", dono).em("total"));   // continua pendente
    }
}
