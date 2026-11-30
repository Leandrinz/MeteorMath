package com.badlogic.drop.banco;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConexaoBanco {

    private static final String URL =
        lerConfig("DB_URL", "jdbc:postgresql://localhost:5433/meteormath");
    private static final String USUARIO = lerConfig("DB_USER", "meteormath");
    private static final String SENHA = lerConfig("DB_PASSWORD", "meteormath123");

    private ConexaoBanco() { }

    /** Abre uma nova conexão. Quem chamar deve fechá-la (use try-with-resources). */
    public static Connection getConexao() {
        try {
            Class.forName("org.postgresql.Driver");
            DriverManager.setLoginTimeout(3); // não deixa o jogo travado se o banco estiver fora
            return DriverManager.getConnection(URL, USUARIO, SENHA);
        } catch (ClassNotFoundException e) {
            throw new BancoException("Driver do PostgreSQL não encontrado. Confira o build.gradle.", e);
        } catch (SQLException e) {
            throw new BancoException("Não foi possível conectar ao banco de dados.", e);
        }
    }

    private static String lerConfig(String chave, String padrao) {
        String valor = System.getenv(chave);
        return (valor == null || valor.isEmpty()) ? padrao : valor;
    }
}