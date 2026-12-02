package com.Sobra.Aplicativo.api;

import org.junit.jupiter.api.Test;

import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Páginas estáticas que o Google Play pede por link (política de privacidade e exclusão de conta)
 * e a de nova senha: abrem sem login.
 */
class PaginasPublicasApiTest extends ApiTeste {

    private void abreSemToken(String caminho, String trecho) {
        HttpResponse<String> r = getPagina(caminho);
        assertEquals(200, r.statusCode(), caminho);
        assertTrue(r.headers().firstValue("Content-Type").orElse("").startsWith("text/html"), caminho);
        assertTrue(r.body().contains(trecho), () -> caminho + " sem o trecho: " + trecho);
    }

    @Test
    void paginasAbremSemToken() {
        abreSemToken("/privacidade.html", "Política de Privacidade");
        abreSemToken("/excluir-conta.html", "Excluir conta");
        abreSemToken("/redefinir-senha.html", "Criar nova senha");
    }
}
