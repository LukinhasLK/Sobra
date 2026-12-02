package com.Sobra.Aplicativo.api;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Excluir conta (DELETE /perfil com {"senha": "..."}): exigência do Google Play e direito da LGPD.
 * Cada teste cria usuários novos; nada aqui mexe nos dados do Lucas.
 */
class ExcluirContaApiTest extends ApiTeste {

    /** Todas as tabelas com dados de uma pessoa (o aporte é contado pelo objetivo). */
    private static final List<String> TABELAS = List.of(
            "renda_vigencia", "orcamento_categoria", "despesa", "objetivo", "simulacao", "sessao", "recuperacao_senha");

    private Resposta excluir(String senha, String token) {
        String corpo = senha == null ? null : "{\"senha\": \"" + senha + "\"}";
        return enviar("DELETE", "/api/v1/perfil", corpo, token);
    }

    private String emailDe(Long id) {
        return jdbc.queryForObject("SELECT email FROM usuario WHERE id = ?", String.class, id);
    }

    /** Usuário com um pouco de tudo: renda, orçamento, despesa, objetivo com aporte, simulação, recuperação e 2 sessões. */
    private String usuarioComDados() {
        String token = novoUsuario();
        assertEquals(200, put("/api/v1/configuracao/renda", "{\"valor\": \"4000.00\"}", token).status());
        assertEquals(200, put("/api/v1/configuracao/categorias", ConfiguracaoApiTest.SETE, token).status());
        assertEquals(201, post("/api/v1/despesas",
                HomeEGastosApiTest.despesa("Mercado", "ALIMENTACAO", "2026-09-10", "100.00"), token).status());
        Resposta objetivo = post("/api/v1/objetivos",
                "{\"nome\": \"Viagem\", \"valor_meta\": \"1000.00\", \"prazo_meses\": 10}", token);
        assertEquals(201, objetivo.status(), objetivo.bruta().body());
        assertEquals(201, post("/api/v1/objetivos/" + objetivo.texto("id") + "/aportes",
                "{\"tipo\": \"EXTRA\", \"valor\": \"10.00\", \"data\": \"2026-09-01\"}", token).status());
        assertEquals(201, post("/api/v1/simulacoes", SimulacaoApiTest.ENTRADA, token).status());
        String email = emailDe(usuarioDoToken(token));
        assertEquals(202, post("/api/v1/auth/recuperar-senha", "{\"email\": \"" + email + "\"}", null).status());
        assertEquals(200, post("/api/v1/auth/login",
                "{\"email\": \"%s\", \"senha\": \"%s\"}".formatted(email, SENHA), null).status());
        return token;
    }

    private Map<String, Integer> contagens(Long usuarioId) {
        Map<String, Integer> m = new java.util.LinkedHashMap<>();
        m.put("usuario", jdbc.queryForObject("SELECT COUNT(*) FROM usuario WHERE id = ?", Integer.class, usuarioId));
        for (String t : TABELAS) {
            m.put(t, jdbc.queryForObject("SELECT COUNT(*) FROM " + t + " WHERE usuario_id = ?", Integer.class, usuarioId));
        }
        m.put("aporte", jdbc.queryForObject(
                "SELECT COUNT(*) FROM aporte a JOIN objetivo o ON o.id = a.objetivo_id WHERE o.usuario_id = ?",
                Integer.class, usuarioId));
        return m;
    }

    @Test
    void excluirApagaTudoEOTokenDeixaDeValer() {
        String token = usuarioComDados();
        Long id = usuarioDoToken(token);
        String email = emailDe(id);
        Long objetivoId = jdbc.queryForObject("SELECT id FROM objetivo WHERE usuario_id = ?", Long.class, id);
        contagens(id).forEach((tabela, n) -> assertTrue(n > 0, "antes: sem dados em " + tabela));
        assertEquals(2, contagens(id).get("sessao"));

        Resposta r = excluir(SENHA, token);
        assertEquals(204, r.status(), r.bruta().body());
        assertTrue(r.bruta().body().isEmpty(), "204 não tem corpo");

        contagens(id).forEach((tabela, n) -> assertEquals(0, n, "depois: sobrou dado em " + tabela));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM aporte WHERE objetivo_id = ?", Integer.class, objetivoId));

        // O token antigo não existe mais: o app volta para o login
        erro(get("/api/v1/perfil", token), 401, "NAO_AUTENTICADO");
        // e o e-mail não entra mais
        erro(post("/api/v1/auth/login", "{\"email\": \"%s\", \"senha\": \"%s\"}".formatted(email, SENHA), null),
                401, "CREDENCIAIS_INVALIDAS");
        // O mesmo e-mail pode criar uma conta nova do zero
        novoUsuario("Pessoa de Volta", email);
    }

    @Test
    void senhaErradaNaoApagaNada() {
        String token = usuarioComDados();
        Long id = usuarioDoToken(token);
        Map<String, Integer> antes = contagens(id);

        Resposta r = erro(excluir("SenhaErrada#2026", token), 401, "CREDENCIAIS_INVALIDAS");
        assertEquals("Senha incorreta.", r.texto("erro.mensagem"));

        assertEquals(antes, contagens(id));
        assertEquals(200, get("/api/v1/perfil", token).status()); // a sessão continua valendo
    }

    @Test
    void senhaAusenteOuComTipoErradoDa422() {
        String token = novoUsuario();
        erroDeCampo(excluir(null, token), "senha", "OBRIGATORIO");
        erroDeCampo(enviar("DELETE", "/api/v1/perfil", "{}", token), "senha", "OBRIGATORIO");
        erroDeCampo(excluir("", token), "senha", "OBRIGATORIO");
        erroDeCampo(enviar("DELETE", "/api/v1/perfil", "{\"senha\": 123}", token), "senha", "FORMATO_INVALIDO");
        assertEquals(200, get("/api/v1/perfil", token).status());
    }

    @Test
    void semTokenDa401() {
        erro(excluir(SENHA, null), 401, "NAO_AUTENTICADO");
        erro(excluir(SENHA, "token-que-nao-existe"), 401, "NAO_AUTENTICADO");
    }

    @Test
    void outroUsuarioNaoEAfetado() {
        String a = usuarioComDados();
        String b = usuarioComDados();
        Long idB = usuarioDoToken(b);
        Map<String, Integer> antesB = contagens(idB);

        assertEquals(204, excluir(SENHA, a).status());

        assertEquals(antesB, contagens(idB));
        assertEquals(200, get("/api/v1/perfil", b).status());
        assertEquals(1, get("/api/v1/objetivos", b).lista("objetivos").size());
        // E o Lucas também continua lá
        dinheiro("3480.00", get("/api/v1/home?mes=2026-09", TOKEN_LUCAS).em("gastos"));
    }

    @Test
    void excluirDuasVezesDa401NaSegunda() {
        String token = novoUsuario();
        assertEquals(204, excluir(SENHA, token).status());
        erro(excluir(SENHA, token), 401, "NAO_AUTENTICADO");
    }

    @Test
    void muitasSenhasErradasDa429() {
        String token = novoUsuario();
        for (int i = 0; i < 5; i++) {
            erro(excluir("SenhaErrada#" + i, token), 401, "CREDENCIAIS_INVALIDAS");
        }
        Resposta r = erro(excluir(SENHA, token), 429, "LIMITE_REQUISICOES");
        assertTrue(Long.parseLong(r.cabecalho("Retry-After")) > 0);
        assertEquals(200, get("/api/v1/perfil", token).status()); // nada foi apagado
    }
}
