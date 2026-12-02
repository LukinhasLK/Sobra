package com.Sobra.Aplicativo.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Hospedagens como o Render entregam o banco numa variável DATABASE_URL no formato
 * postgres://usuario:senha@host:porta/banco, mas o driver JDBC quer jdbc:postgresql://host:porta/banco
 * com usuário e senha separados. Esta classe faz a conversão na subida da aplicação.
 *
 * Só age quando SOBRA_DB_URL não foi definida: quem configura as variáveis SOBRA_DB_* à mão
 * continua mandando.
 */
public final class UrlBanco {

    private UrlBanco() {
    }

    /**
     * Devolve SOBRA_DB_URL, SOBRA_DB_USUARIO e SOBRA_DB_SENHA a partir de DATABASE_URL,
     * ou um mapa vazio se não houver nada a converter.
     */
    public static Map<String, Object> propriedades(Map<String, String> ambiente) {
        String databaseUrl = ambiente.get("DATABASE_URL");
        String sobraDbUrl = ambiente.get("SOBRA_DB_URL");
        if (databaseUrl == null || databaseUrl.isBlank() || (sobraDbUrl != null && !sobraDbUrl.isBlank())) {
            return Map.of();
        }
        URI uri = URI.create(databaseUrl.trim());
        String esquema = uri.getScheme();
        if (!"postgres".equals(esquema) && !"postgresql".equals(esquema)) {
            throw new IllegalArgumentException("DATABASE_URL deve começar com postgres:// ou postgresql://");
        }
        if (uri.getHost() == null || uri.getRawPath() == null || uri.getRawPath().length() < 2) {
            throw new IllegalArgumentException("DATABASE_URL sem host ou sem nome do banco");
        }
        String jdbc = "jdbc:postgresql://" + uri.getHost()
                + (uri.getPort() == -1 ? "" : ":" + uri.getPort())
                + uri.getRawPath()
                + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());

        Map<String, Object> props = new HashMap<>();
        props.put("SOBRA_DB_URL", jdbc);
        String userInfo = uri.getRawUserInfo();
        if (userInfo != null) {
            int doisPontos = userInfo.indexOf(':');
            String usuario = doisPontos < 0 ? userInfo : userInfo.substring(0, doisPontos);
            props.put("SOBRA_DB_USUARIO", decodificar(usuario));
            if (doisPontos >= 0) {
                props.put("SOBRA_DB_SENHA", decodificar(userInfo.substring(doisPontos + 1)));
            }
        }
        return props;
    }

    // Senhas com caracteres especiais chegam codificadas na URL (ex.: %40 para @).
    // O "+" é literal numa URL (não é espaço como em formulário), por isso é protegido antes.
    private static String decodificar(String s) {
        return URLDecoder.decode(s.replace("+", "%2B"), StandardCharsets.UTF_8);
    }
}
