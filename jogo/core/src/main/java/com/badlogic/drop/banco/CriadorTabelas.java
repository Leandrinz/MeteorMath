package com.badlogic.drop.banco;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class CriadorTabelas {

    private static boolean criadas = false;

    private CriadorTabelas() { }

    /** Cria as tabelas do schema.sql, se ainda não existirem. */
    public static synchronized void garantirTabelas() {
        if (criadas) return;

        String sql = lerSchema();
        try (Connection conexao = ConexaoBanco.getConexao();
             Statement st = conexao.createStatement()) {
            st.execute(sql);
            criadas = true;
        } catch (SQLException e) {
            throw new BancoException("Erro ao criar as tabelas do banco.", e);
        }
    }

    private static String lerSchema() {
        try (InputStream in = CriadorTabelas.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new BancoException("Arquivo schema.sql não encontrado (src/main/resources).");
            }
            BufferedReader leitor = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String linha;
            while ((linha = leitor.readLine()) != null) {
                sb.append(linha).append('\n');
            }
            return sb.toString();
        } catch (IOException e) {
            throw new BancoException("Erro ao ler o schema.sql.", e);
        }
    }
}