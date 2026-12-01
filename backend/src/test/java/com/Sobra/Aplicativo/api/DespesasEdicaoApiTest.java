package com.Sobra.Aplicativo.api;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.Sobra.Aplicativo.api.HomeEGastosApiTest.despesa;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Editar (PUT /despesas/{id}) e apagar (DELETE /despesas/{id}) despesas.
 *
 * Cada teste cria um usuário novo (relógio fixo em 2026-09-18), então nada aqui
 * mexe nos dados do Lucas e a suíte pode rodar várias vezes no mesmo banco.
 */
class DespesasEdicaoApiTest extends ApiTeste {

    private Resposta delete(String caminho, String token) {
        return enviar("DELETE", caminho, null, token);
    }

    /** Cria uma despesa e devolve o id dela (o leitor de JSON dos testes lê números como BigDecimal). */
    private long criar(String token, String descricao, String categoria, String data, String valor) {
        Resposta r = post("/api/v1/despesas", despesa(descricao, categoria, data, valor), token);
        assertEquals(201, r.status(), r.bruta().body());
        return ((BigDecimal) r.em("id")).longValue();
    }

    // ------------------------------------------------------------------ editar

    @Test
    void editarDespesaAtualizaListaEHome() {
        String token = novoUsuario();
        put("/api/v1/configuracao/renda", "{\"valor\": \"3000.00\"}", token);
        long id = criar(token, "Mercado", "ALIMENTACAO", "2026-09-10", "100.00");

        Resposta r = put("/api/v1/despesas/" + id, despesa("Farmácia", "SAUDE", "2026-09-12", "250.50"), token);
        assertEquals(200, r.status(), r.bruta().body());
        assertEquals(id, ((BigDecimal) r.em("id")).longValue());      // mesmo id: é edição, não criação
        assertEquals("Farmácia", r.texto("descricao"));
        assertEquals("SAUDE", r.texto("categoria.codigo"));
        assertEquals("Saúde", r.texto("categoria.nome"));
        assertEquals("2026-09-12", r.texto("data"));
        dinheiro("250.50", r.em("valor"));

        Resposta lista = get("/api/v1/despesas?mes=2026-09", token);
        assertEquals(1, lista.lista("despesas").size());
        assertEquals("Farmácia", lista.texto("despesas.0.descricao"));
        dinheiro("250.50", lista.em("total"));

        Resposta home = get("/api/v1/home?mes=2026-09", token);
        dinheiro("250.50", home.em("gastos"));
        dinheiro("2749.50", home.em("disponivel"));
        assertEquals(1, home.lista("categorias").size());
        assertEquals("SAUDE", home.texto("categorias.0.codigo"));   // saiu de Alimentação
        dinheiro("250.50", home.em("categorias.0.valor"));

        // o dono continua o mesmo
        assertEquals(usuarioDoToken(token),
                jdbc.queryForObject("SELECT usuario_id FROM despesa WHERE id = ?", Long.class, id));
    }

    @Test
    void editarADataMoveADespesaParaOutroMes() {
        String token = novoUsuario();
        long id = criar(token, "Cinema", "LAZER", "2026-09-05", "40.00");

        Resposta r = put("/api/v1/despesas/" + id, despesa("Cinema", "LAZER", "2026-08-20", "40.00"), token);
        assertEquals(200, r.status(), r.bruta().body());

        Resposta setembro = get("/api/v1/despesas?mes=2026-09", token);
        assertTrue(setembro.lista("despesas").isEmpty());
        dinheiro("0.00", setembro.em("total"));
        dinheiro("0.00", get("/api/v1/home?mes=2026-09", token).em("gastos"));

        Resposta agosto = get("/api/v1/despesas?mes=2026-08", token);
        assertEquals(1, agosto.lista("despesas").size());
        assertEquals("2026-08-20", agosto.texto("despesas.0.data"));
        dinheiro("40.00", agosto.em("total"));
        Resposta homeAgosto = get("/api/v1/home?mes=2026-08", token);
        dinheiro("40.00", homeAgosto.em("gastos"));
        assertEquals("LAZER", homeAgosto.texto("categorias.0.codigo"));
    }

    @Test
    void editarComCorpoInvalidoDevolve422ENaoAltera() {
        String token = novoUsuario();
        long id = criar(token, "Original", "MORADIA", "2026-09-01", "10.00");
        String rota = "/api/v1/despesas/" + id;

        // Os mesmos casos do POST (HomeEGastosApiTest#despesaInvalidaDevolve422)
        erroDeCampo(put(rota, despesa("X", "MORADIA", "2026-09-01", "0"), token), "valor", "DEVE_SER_POSITIVO");
        erroDeCampo(put(rota, despesa("X", "MORADIA", "2026-09-01", "-5.00"), token), "valor", "DEVE_SER_POSITIVO");
        erroDeCampo(put(rota, despesa("X", "MORADIA", "2026-09-01", "1.999"), token), "valor", "FORMATO_INVALIDO");
        erroDeCampo(put(rota, despesa("X", "MORADIA", "2026-09-01", "100000000.00"), token), "valor", "FORA_DO_LIMITE");
        erroDeCampo(put(rota, despesa("X", "PETS", "2026-09-01", "10.00"), token), "categoria_codigo", "CATEGORIA_DESCONHECIDA");
        erroDeCampo(put(rota, despesa("X", "MORADIA", "2026-09-19", "10.00"), token), "data", "DATA_INVALIDA");
        erroDeCampo(put(rota, despesa("X", "MORADIA", "1999-12-31", "10.00"), token), "data", "DATA_INVALIDA");
        erroDeCampo(put(rota, despesa("X", "MORADIA", "18/09/2026", "10.00"), token), "data", "DATA_INVALIDA");
        erroDeCampo(put(rota, despesa("   ", "MORADIA", "2026-09-01", "10.00"), token), "descricao", "OBRIGATORIO");
        erroDeCampo(put(rota, despesa("x".repeat(121), "MORADIA", "2026-09-01", "10.00"), token), "descricao", "FORA_DO_LIMITE");

        // Validação acumulada: corpo vazio aponta os 4 campos de uma vez
        Resposta vazio = put(rota, "{}", token);
        erroDeCampo(vazio, "descricao", "OBRIGATORIO");
        erroDeCampo(vazio, "categoria_codigo", "OBRIGATORIO");
        erroDeCampo(vazio, "data", "OBRIGATORIO");
        erroDeCampo(vazio, "valor", "OBRIGATORIO");

        // Nada mudou
        Resposta lista = get("/api/v1/despesas?mes=2026-09", token);
        assertEquals("Original", lista.texto("despesas.0.descricao"));
        dinheiro("10.00", lista.em("despesas.0.valor"));
    }

    // ------------------------------------------------------------------ apagar

    @Test
    void apagarDespesaSomeDaListaEDaHome() {
        String token = novoUsuario();
        long fica = criar(token, "Aluguel", "MORADIA", "2026-09-01", "1000.00");
        long sai = criar(token, "Uber", "TRANSPORTE", "2026-09-03", "30.00");

        Resposta r = delete("/api/v1/despesas/" + sai, token);
        assertEquals(204, r.status(), r.bruta().body());
        assertTrue(r.bruta().body().isEmpty(), "204 não tem corpo");

        Resposta lista = get("/api/v1/despesas?mes=2026-09", token);
        assertEquals(1, lista.lista("despesas").size());
        assertEquals(fica, ((BigDecimal) lista.em("despesas.0.id")).longValue());
        dinheiro("1000.00", lista.em("total"));

        Resposta home = get("/api/v1/home?mes=2026-09", token);
        dinheiro("1000.00", home.em("gastos"));
        assertEquals(1, home.lista("categorias").size());
        assertEquals("MORADIA", home.texto("categorias.0.codigo"));

        // Exclusão definitiva: a linha não existe mais no banco
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM despesa WHERE id = ?", Integer.class, sai));
    }

    @Test
    void apagarDuasVezesDa404NaSegunda() {
        String token = novoUsuario();
        long id = criar(token, "Padaria", "ALIMENTACAO", "2026-09-02", "15.00");
        assertEquals(204, delete("/api/v1/despesas/" + id, token).status());
        erro(delete("/api/v1/despesas/" + id, token), 404, "NAO_ENCONTRADO");
        // e editar a despesa apagada também é 404
        erro(put("/api/v1/despesas/" + id, despesa("Padaria", "ALIMENTACAO", "2026-09-02", "15.00"), token),
                404, "NAO_ENCONTRADO");
    }

    // ------------------------------------------------------------------ isolamento e erros de rota

    @Test
    void outroUsuarioNaoEditaNemApagaEODadoContinuaIntacto() {
        String a = novoUsuario();
        String b = novoUsuario();
        long idA = criar(a, "Despesa de A", "LAZER", "2026-09-10", "77.00");

        Resposta putAlheio = erro(put("/api/v1/despesas/" + idA, despesa("Hackeada", "OUTROS", "2026-09-11", "1.00"), b),
                404, "NAO_ENCONTRADO");
        Resposta delAlheio = erro(delete("/api/v1/despesas/" + idA, b), 404, "NAO_ENCONTRADO");
        // Corpo inválido em despesa alheia: 404 (o dono é conferido antes da validação; 422 revelaria que o id existe)
        erro(put("/api/v1/despesas/" + idA, "{}", b), 404, "NAO_ENCONTRADO");

        // Mesma resposta de um id que não existe
        Resposta inexistente = erro(delete("/api/v1/despesas/999999999", b), 404, "NAO_ENCONTRADO");
        assertEquals(inexistente.texto("erro.mensagem"), putAlheio.texto("erro.mensagem"));
        assertEquals(inexistente.texto("erro.mensagem"), delAlheio.texto("erro.mensagem"));

        // A despesa de A continua igual
        Resposta listaA = get("/api/v1/despesas?mes=2026-09", a);
        assertEquals(1, listaA.lista("despesas").size());
        assertEquals("Despesa de A", listaA.texto("despesas.0.descricao"));
        assertEquals("LAZER", listaA.texto("despesas.0.categoria.codigo"));
        assertEquals("2026-09-10", listaA.texto("despesas.0.data"));
        dinheiro("77.00", listaA.em("despesas.0.valor"));
    }

    @Test
    void despesaDoLucasNaoPodeSerEditadaNemApagadaPorOutro() {
        String token = novoUsuario();
        Long aluguel = jdbc.queryForObject(
                "SELECT id FROM despesa WHERE usuario_id = ? AND descricao = 'Aluguel' AND data = DATE '2026-09-01'",
                Long.class, idLucas());
        erro(put("/api/v1/despesas/" + aluguel, despesa("X", "OUTROS", "2026-09-01", "1.00"), token), 404, "NAO_ENCONTRADO");
        erro(delete("/api/v1/despesas/" + aluguel, token), 404, "NAO_ENCONTRADO");
        dinheiro("3480.00", get("/api/v1/home?mes=2026-09", TOKEN_LUCAS).em("gastos"));
    }

    @Test
    void idQueNaoENumeroDa404ComoEmObjetivos() {
        String token = novoUsuario();
        erro(put("/api/v1/despesas/abc", despesa("X", "OUTROS", "2026-09-01", "1.00"), token), 404, "NAO_ENCONTRADO");
        erro(delete("/api/v1/despesas/abc", token), 404, "NAO_ENCONTRADO");
        erro(delete("/api/v1/despesas/0", token), 404, "NAO_ENCONTRADO");
        erro(delete("/api/v1/despesas/-1", token), 404, "NAO_ENCONTRADO");
    }

    @Test
    void semTokenDa401() {
        String token = novoUsuario();
        long id = criar(token, "Mercado", "ALIMENTACAO", "2026-09-10", "100.00");

        erro(put("/api/v1/despesas/" + id, despesa("X", "OUTROS", "2026-09-01", "1.00"), null), 401, "NAO_AUTENTICADO");
        erro(delete("/api/v1/despesas/" + id, null), 401, "NAO_AUTENTICADO");
        erro(delete("/api/v1/despesas/" + id, "token-que-nao-existe"), 401, "NAO_AUTENTICADO");

        // continua lá, sem alteração
        Resposta lista = get("/api/v1/despesas?mes=2026-09", token);
        assertEquals(1, lista.lista("despesas").size());
        assertEquals("Mercado", lista.texto("despesas.0.descricao"));
    }
}
