package com.badlogic.drop.banco;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * DAO genérico: inserir, atualizar, salvar, buscar, listar, excluir, contar.
 * @param <T>  tipo da entidade (ex.: Usuario)
 * @param <ID> tipo da chave primária (ex.: String)
 */
public abstract class GenericDAO<T, ID> {

    // ---------- O QUE CADA SUBCLASSE PRECISA INFORMAR ----------

    protected abstract String getTabela();

    protected abstract String getColunaId();

    /** Colunas da tabela, exceto a do id. */
    protected abstract List<String> getColunasDados();

    protected abstract ID getId(T entidade);

    /** Valores das colunas de dados, na MESMA ordem de getColunasDados(). */
    protected abstract Object[] getValoresDados(T entidade);

    /** Converte uma linha do banco em objeto. */
    protected abstract T mapear(ResultSet rs) throws SQLException;

    // ---------- OPERAÇÕES ----------

    public void inserir(T entidade) {
        List<String> colunas = todasAsColunas();

        StringBuilder marcadores = new StringBuilder();
        for (int i = 0; i < colunas.size(); i++) {
            if (i > 0) marcadores.append(", ");
            marcadores.append("?");
        }

        String sql = "INSERT INTO " + getTabela()
            + " (" + String.join(", ", colunas) + ") VALUES (" + marcadores + ")";
        executarAtualizacao(sql, valoresCompletos(entidade));
    }

    /** @return true se alguma linha foi atualizada */
    public boolean atualizar(T entidade) {
        List<String> dados = getColunasDados();

        StringBuilder set = new StringBuilder();
        for (int i = 0; i < dados.size(); i++) {
            if (i > 0) set.append(", ");
            set.append(dados.get(i)).append(" = ?");
        }

        String sql = "UPDATE " + getTabela() + " SET " + set + " WHERE " + getColunaId() + " = ?";

        Object[] valores = getValoresDados(entidade);
        Object[] parametros = Arrays.copyOf(valores, valores.length + 1);
        parametros[valores.length] = getId(entidade);

        return executarAtualizacao(sql, parametros) > 0;
    }

    /** Atualiza se já existir, senão insere. */
    public void salvar(T entidade) {
        if (existe(getId(entidade))) {
            atualizar(entidade);
        } else {
            inserir(entidade);
        }
    }

    public Optional<T> buscarPorId(ID id) {
        String sql = "SELECT * FROM " + getTabela() + " WHERE " + getColunaId() + " = ?";
        List<T> resultado = executarConsulta(sql, id);
        return resultado.isEmpty() ? Optional.<T>empty() : Optional.of(resultado.get(0));
    }

    /** Busca todos os registros em que a coluna tem o valor informado. */
    public List<T> buscarPorColuna(String coluna, Object valor) {
        String sql = "SELECT * FROM " + getTabela() + " WHERE " + validarColuna(coluna) + " = ?";
        return executarConsulta(sql, valor);
    }

    public List<T> listarTodos() {
        return executarConsulta("SELECT * FROM " + getTabela());
    }

    /**
     * Lista ordenando por uma coluna (o id desempata).
     * @param limite quantidade máxima de linhas (0 ou menos = sem limite)
     */
    public List<T> listarOrdenado(String coluna, boolean decrescente, int limite) {
        String col = validarColuna(coluna);

        StringBuilder sql = new StringBuilder("SELECT * FROM " + getTabela() + " ORDER BY " + col);
        sql.append(decrescente ? " DESC" : " ASC");
        if (!col.equals(getColunaId())) {
            sql.append(", ").append(getColunaId()).append(" ASC");
        }

        if (limite > 0) {
            sql.append(" LIMIT ?");
            return executarConsulta(sql.toString(), limite);
        }
        return executarConsulta(sql.toString());
    }

    /** @return true se algum registro foi excluído */
    public boolean excluir(ID id) {
        String sql = "DELETE FROM " + getTabela() + " WHERE " + getColunaId() + " = ?";
        return executarAtualizacao(sql, id) > 0;
    }

    public boolean existe(ID id) {
        String sql = "SELECT 1 FROM " + getTabela() + " WHERE " + getColunaId() + " = ?";
        try (Connection conexao = abrirConexao();
             PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setObject(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw erro(e);
        }
    }

    public int contar() {
        String sql = "SELECT COUNT(*) FROM " + getTabela();
        try (Connection conexao = abrirConexao();
             PreparedStatement ps = conexao.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw erro(e);
        }
    }

    // ---------- AJUDANTES (as subclasses também podem usar) ----------

    protected Connection abrirConexao() {
        return ConexaoBanco.getConexao();
    }

    protected int executarAtualizacao(String sql, Object... parametros) {
        try (Connection conexao = abrirConexao();
             PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, parametros);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw erro(e);
        }
    }

    protected List<T> executarConsulta(String sql, Object... parametros) {
        List<T> resultado = new ArrayList<>();
        try (Connection conexao = abrirConexao();
             PreparedStatement ps = conexao.prepareStatement(sql)) {
            preencher(ps, parametros);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultado.add(mapear(rs));
                }
            }
        } catch (SQLException e) {
            throw erro(e);
        }
        return resultado;
    }

    protected BancoException erro(SQLException e) {
        return new BancoException("Erro ao acessar o banco de dados.", e);
    }

    // ---------- INTERNOS ----------

    private void preencher(PreparedStatement ps, Object[] parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            ps.setObject(i + 1, parametros[i]);
        }
    }

    private List<String> todasAsColunas() {
        List<String> colunas = new ArrayList<>();
        colunas.add(getColunaId());
        colunas.addAll(getColunasDados());
        return colunas;
    }

    private Object[] valoresCompletos(T entidade) {
        Object[] dados = getValoresDados(entidade);
        Object[] todos = new Object[dados.length + 1];
        todos[0] = getId(entidade);
        System.arraycopy(dados, 0, todos, 1, dados.length);
        return todos;
    }

    /** Só aceita colunas que existem de verdade (evita montar SQL com texto qualquer). */
    private String validarColuna(String coluna) {
        if (coluna.equals(getColunaId()) || getColunasDados().contains(coluna)) {
            return coluna;
        }
        throw new IllegalArgumentException("Coluna inválida para a tabela " + getTabela() + ": " + coluna);
    }
}