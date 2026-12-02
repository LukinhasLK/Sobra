package com.Sobra.Aplicativo.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Contas do mês: listar, status por data (relógio fixo em 2026-09-18), pagar, desfazer e isolamento. */
class ContasApiTest extends ApiTeste {

    static String conta(String descricao, String valor, String categoria, Object dia) {
        return """
                {"descricao": "%s", "valor": "%s", "categoria_codigo": "%s", "dia_vencimento": %s}
                """.formatted(descricao, valor, categoria, dia);
    }

    private String criar(String token, String descricao, String valor, int dia) {
        Resposta r = post("/api/v1/contas", conta(descricao, valor, "MORADIA", dia), token);
        assertEquals(201, r.status(), r.bruta().body());
        return r.texto("id");
    }

    @Test
    void listaOrdenadaPorVencimentoComStatusPorData() {
        String t = novoUsuario();
        criar(t, "Academia", "100.00", 25);   // a vencer
        criar(t, "Luz", "200.00", 18);        // vence hoje
        criar(t, "Aluguel", "1000.00", 5);    // atrasada
        Resposta r = get("/api/v1/contas?mes=2026-09", t);
        assertEquals(200, r.status());
        assertEquals("Aluguel", r.texto("contas.0.descricao"));
        assertEquals("ATRASADA", r.texto("contas.0.status"));
        assertEquals("2026-09-05", r.texto("contas.0.vencimento"));
        assertEquals("VENCE_HOJE", r.texto("contas.1.status"));
        assertEquals("A_VENCER", r.texto("contas.2.status"));
        dinheiro("1300.00", r.em("total_a_pagar"));
        dinheiro("0.00", r.em("total_pago"));
        // Sem ?mes usa o mês corrente
        assertEquals("2026-09", get("/api/v1/contas", t).texto("mes"));
    }

    @Test
    void dia31CaiNoUltimoDiaDeMesCurtoEContaNaoApareceAntesDoCadastro() {
        String t = novoUsuario();
        criar(t, "Internet", "100.00", 31);
        Resposta out = get("/api/v1/contas?mes=2026-10", t);
        assertEquals("2026-10-31", out.texto("contas.0.vencimento"));
        assertEquals("A_VENCER", out.texto("contas.0.status"));
        assertEquals("2026-11-30", get("/api/v1/contas?mes=2026-11", t).texto("contas.0.vencimento"));
        assertEquals("2027-02-28", get("/api/v1/contas?mes=2027-02", t).texto("contas.0.vencimento"));
        assertTrue(get("/api/v1/contas?mes=2026-08", t).lista("contas").isEmpty());   // cadastrada em setembro
    }

    @Test
    void pagarCriaDespesaEEntraNosGastosEDesfazerApaga() {
        String t = novoUsuario();
        put("/api/v1/configuracao/renda", "{\"valor\": \"3000.00\"}", t);
        String id = criar(t, "Aluguel", "1000.00", 5);

        Resposta paga = post("/api/v1/contas/" + id + "/pagamento", null, t);
        assertEquals(200, paga.status(), paga.bruta().body());
        assertEquals("PAGA", paga.texto("status"));
        assertEquals("2026-09-18", paga.texto("pago_em"));
        Long despesaId = ((Number) paga.em("despesa_id")).longValue();
        assertEquals("1000.00", jdbc.queryForObject("SELECT valor::text FROM despesa WHERE id = ?", String.class, despesaId));
        assertEquals("Aluguel", jdbc.queryForObject("SELECT descricao FROM despesa WHERE id = ?", String.class, despesaId));

        dinheiro("1000.00", get("/api/v1/home?mes=2026-09", t).em("gastos"));
        dinheiro("2000.00", get("/api/v1/home?mes=2026-09", t).em("disponivel"));
        Resposta lista = get("/api/v1/contas?mes=2026-09", t);
        assertEquals("PAGA", lista.texto("contas.0.status"));
        dinheiro("1000.00", lista.em("total_pago"));
        dinheiro("0.00", lista.em("total_a_pagar"));

        erro(post("/api/v1/contas/" + id + "/pagamento", null, t), 409, "CONTA_JA_PAGA");

        Resposta desfeita = enviar("DELETE", "/api/v1/contas/" + id + "/pagamento", null, t);
        assertEquals(204, desfeita.status());
        assertEquals("ATRASADA", get("/api/v1/contas?mes=2026-09", t).texto("contas.0.status"));
        assertNull(get("/api/v1/contas?mes=2026-09", t).em("contas.0.pago_em"));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM despesa WHERE id = ?", Integer.class, despesaId));
        dinheiro("0.00", get("/api/v1/home?mes=2026-09", t).em("gastos"));
        erro(enviar("DELETE", "/api/v1/contas/" + id + "/pagamento", null, t), 409, "CONTA_NAO_PAGA");
    }

    @Test
    void pagarComDataPropriaEValidacaoDaData() {
        String t = novoUsuario();
        String id = criar(t, "Celular", "50.00", 10);
        erroDeCampo(post("/api/v1/contas/" + id + "/pagamento", "{\"data\": \"2026-12-01\"}", t), "data", "DATA_INVALIDA");
        Resposta r = post("/api/v1/contas/" + id + "/pagamento", "{\"data\": \"2026-09-09\"}", t);
        assertEquals("2026-09-09", r.texto("pago_em"));
        assertEquals("2026-09-09", jdbc.queryForObject("SELECT data::text FROM despesa WHERE id = ?", String.class,
                ((Number) r.em("despesa_id")).longValue()));
    }

    @Test
    void editarDesativarEValidar() {
        String t = novoUsuario();
        String id = criar(t, "Luz", "100.00", 10);
        Resposta r = put("/api/v1/contas/" + id, conta("Energia", "150.50", "OUTROS", 20), t);
        assertEquals(200, r.status(), r.bruta().body());
        assertEquals("Energia", r.texto("descricao"));
        assertEquals("OUTROS", r.texto("categoria.codigo"));
        dinheiro("150.50", r.em("valor"));

        erroDeCampo(post("/api/v1/contas", conta("", "10.00", "MORADIA", 5), t), "descricao", "OBRIGATORIO");
        erroDeCampo(post("/api/v1/contas", conta("X", "0.00", "MORADIA", 5), t), "valor", "DEVE_SER_POSITIVO");
        erroDeCampo(post("/api/v1/contas", conta("X", "10.00", "NADA", 5), t), "categoria_codigo", "CATEGORIA_DESCONHECIDA");
        erroDeCampo(post("/api/v1/contas", conta("X", "10.00", "MORADIA", 0), t), "dia_vencimento", "FORA_DO_LIMITE");
        erroDeCampo(post("/api/v1/contas", conta("X", "10.00", "MORADIA", 32), t), "dia_vencimento", "FORA_DO_LIMITE");
        erroDeCampo(post("/api/v1/contas", conta("X", "10.00", "MORADIA", "\"a\""), t), "dia_vencimento", "FORMATO_INVALIDO");
        erro(post("/api/v1/contas", conta("X", "10.00", "MORADIA", 5), null), 401, "NAO_AUTENTICADO");

        assertEquals(204, enviar("DELETE", "/api/v1/contas/" + id, null, t).status());
        assertTrue(get("/api/v1/contas?mes=2026-09", t).lista("contas").isEmpty());
        erro(put("/api/v1/contas/" + id, conta("Y", "1.00", "OUTROS", 1), t), 404, "NAO_ENCONTRADO");
        erro(get("/api/v1/contas?mes=2026-9", t), 400, "REQUISICAO_INVALIDA");
    }

    @Test
    void usuarioBNaoEnxergaNemAlteraContasDeA() {
        String a = novoUsuario();
        String b = novoUsuario();
        String id = criar(a, "Aluguel de A", "900.00", 5);

        assertTrue(get("/api/v1/contas?mes=2026-09", b).lista("contas").isEmpty());
        erro(put("/api/v1/contas/" + id, conta("De B", "1.00", "OUTROS", 1), b), 404, "NAO_ENCONTRADO");
        erro(enviar("DELETE", "/api/v1/contas/" + id, null, b), 404, "NAO_ENCONTRADO");
        erro(post("/api/v1/contas/" + id + "/pagamento", null, b), 404, "NAO_ENCONTRADO");
        erro(enviar("DELETE", "/api/v1/contas/" + id + "/pagamento", null, b), 404, "NAO_ENCONTRADO");

        post("/api/v1/contas/" + id + "/pagamento", null, a);
        erro(enviar("DELETE", "/api/v1/contas/" + id + "/pagamento", null, b), 404, "NAO_ENCONTRADO");
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM conta_pagamento WHERE conta_id = ?", Integer.class,
                Long.parseLong(id)));
        assertEquals("PAGA", get("/api/v1/contas?mes=2026-09", a).texto("contas.0.status"));
    }

    @Test
    void pagamentosSimultaneosDaMesmaContaDao200E409SemErro500() throws Exception {
        String t = novoUsuario();
        String id = criar(t, "Aluguel", "1000.00", 5);
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var largada = new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.Callable<Integer> tarefa = () -> {
                largada.await();
                return post("/api/v1/contas/" + id + "/pagamento", null, t).status();
            };
            var a = pool.submit(tarefa);
            var b = pool.submit(tarefa);
            largada.countDown();
            var status = java.util.List.of(a.get(), b.get()).stream().sorted().toList();
            assertEquals(java.util.List.of(200, 409), status);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM conta_pagamento WHERE conta_id = ?", Integer.class,
                Long.parseLong(id)));
    }

    @Test
    void pagarEDesfazerRejeitamMesForaDoPeriodo() {
        String t = novoUsuario();
        String id = criar(t, "Luz", "100.00", 10);   // cadastrada em 2026-09
        String base = "/api/v1/contas/" + id + "/pagamento";
        erroDeCampo(post(base + "?mes=2026-08", null, t), "mes", "MES_FORA_DO_PERIODO");
        erroDeCampo(post(base + "?mes=2026-11", null, t), "mes", "MES_FORA_DO_PERIODO");
        erroDeCampo(enviar("DELETE", base + "?mes=2026-08", null, t), "mes", "MES_FORA_DO_PERIODO");
        erroDeCampo(enviar("DELETE", base + "?mes=2026-11", null, t), "mes", "MES_FORA_DO_PERIODO");
        // limites permitidos: mês de cadastro e o mês seguinte ao corrente
        assertEquals(200, post(base + "?mes=2026-10", null, t).status());
        assertEquals(204, enviar("DELETE", base + "?mes=2026-10", null, t).status());
        assertEquals(200, post(base + "?mes=2026-09", null, t).status());
    }

    @Test
    void editarValorDeContaPagaNaoMudaOTotalPagoNemOValorExibido() {
        String t = novoUsuario();
        String id = criar(t, "Aluguel", "1000.00", 5);
        String outra = criar(t, "Luz", "200.00", 25);
        assertEquals(200, post("/api/v1/contas/" + id + "/pagamento", null, t).status());
        assertEquals(200, put("/api/v1/contas/" + id, conta("Aluguel", "1500.00", "MORADIA", 5), t).status());

        Resposta lista = get("/api/v1/contas?mes=2026-09", t);
        assertEquals("Aluguel", lista.texto("contas.0.descricao"));
        dinheiro("1000.00", lista.em("contas.0.valor"));      // valor da despesa gerada
        dinheiro("200.00", lista.em("contas.1.valor"));       // não paga: valor atual da conta
        dinheiro("1000.00", lista.em("total_pago"));
        dinheiro("200.00", lista.em("total_a_pagar"));
        assertEquals(outra, lista.texto("contas.1.id"));
        // Mês seguinte (não paga ainda): usa o valor atual da conta
        dinheiro("1500.00", get("/api/v1/contas?mes=2026-10", t).em("contas.0.valor"));
    }
}
