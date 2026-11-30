package com.badlogic.drop.usuario;

import com.badlogic.drop.banco.GenericDAO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

public class UsuarioDAO extends GenericDAO<Usuario, String> {

    @Override
    protected String getTabela() {
        return "usuario";
    }

    @Override
    protected String getColunaId() {
        return "nome";
    }

    @Override
    protected List<String> getColunasDados() {
        return Arrays.asList("pontos");
    }

    @Override
    protected String getId(Usuario usuario) {
        return usuario.getNome();
    }

    @Override
    protected Object[] getValoresDados(Usuario usuario) {
        return new Object[] { usuario.getPontos() };
    }

    @Override
    protected Usuario mapear(ResultSet rs) throws SQLException {
        return new Usuario(rs.getString("nome"), rs.getInt("pontos"));
    }

    // ---------- ESPECÍFICOS DO JOGO ----------

    /** @return o usuário, ou null se não existir */
    public Usuario buscarPorNome(String nome) {
        return buscarPorId(nome).orElse(null);
    }

    /** Os melhores jogadores, do maior para o menor. */
    public List<Usuario> listarTop(int limite) {
        return listarOrdenado("pontos", true, limite);
    }

    /**
     * Guarda a pontuação como recorde, mas só se for maior que a já salva.
     * Também atualiza o objeto Usuario em memória com o recorde final.
     */
    public void salvarPontuacaoSeMaior(Usuario usuario, int pontos) {
        String sql = "UPDATE usuario SET pontos = GREATEST(pontos, ?) WHERE nome = ? RETURNING pontos";
        try (Connection conexao = abrirConexao();
             PreparedStatement ps = conexao.prepareStatement(sql)) {
            ps.setInt(1, pontos);
            ps.setString(2, usuario.getNome());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    usuario.atualizaPontos(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw erro(e);
        }
    }
}