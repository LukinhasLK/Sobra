package com.Sobra.Aplicativo.config;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Conversão do DATABASE_URL do Render para as variáveis SOBRA_DB_*. Sem banco. */
class UrlBancoTest {

    @Test
    void converteFormatoDoRender() {
        Map<String, Object> p = UrlBanco.propriedades(Map.of(
                "DATABASE_URL", "postgresql://sobra_user:s3nh4@dpg-abc123-a.oregon-postgres.render.com:5432/sobra_db"));
        assertEquals("jdbc:postgresql://dpg-abc123-a.oregon-postgres.render.com:5432/sobra_db", p.get("SOBRA_DB_URL"));
        assertEquals("sobra_user", p.get("SOBRA_DB_USUARIO"));
        assertEquals("s3nh4", p.get("SOBRA_DB_SENHA"));
    }

    @Test
    void aceitaPostgresSemPortaEMantemParametros() {
        Map<String, Object> p = UrlBanco.propriedades(Map.of(
                "DATABASE_URL", "postgres://u:p@dpg-abc123-a/banco?sslmode=require"));
        assertEquals("jdbc:postgresql://dpg-abc123-a/banco?sslmode=require", p.get("SOBRA_DB_URL"));
        assertEquals("u", p.get("SOBRA_DB_USUARIO"));
        assertEquals("p", p.get("SOBRA_DB_SENHA"));
    }

    @Test
    void decodificaSenhaComCaracteresEspeciais() {
        Map<String, Object> p = UrlBanco.propriedades(Map.of(
                "DATABASE_URL", "postgresql://u:a%40b%3Ac+d@host:5432/banco"));
        assertEquals("a@b:c+d", p.get("SOBRA_DB_SENHA"));
    }

    @Test
    void naoFazNadaSemDatabaseUrlOuComSobraDbUrlDefinida() {
        assertTrue(UrlBanco.propriedades(Map.of()).isEmpty());
        assertTrue(UrlBanco.propriedades(Map.of(
                "DATABASE_URL", "postgresql://u:p@host/banco",
                "SOBRA_DB_URL", "jdbc:postgresql://outro/banco")).isEmpty());
    }

    @Test
    void recusaUrlQueNaoEPostgres() {
        assertThrows(IllegalArgumentException.class,
                () -> UrlBanco.propriedades(Map.of("DATABASE_URL", "mysql://u:p@host/banco")));
        assertThrows(IllegalArgumentException.class,
                () -> UrlBanco.propriedades(Map.of("DATABASE_URL", "postgresql://u:p@host")));
    }
}
