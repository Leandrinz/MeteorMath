package com.badlogic.drop.screen;

import com.badlogic.drop.Main;
import com.badlogic.drop.banco.BancoException;
import com.badlogic.drop.banco.CriadorTabelas;
import com.badlogic.drop.usuario.Usuario;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;

public class LoginScreen extends TelaBase {

    private static final int TAMANHO_MAXIMO = 15;   // igual ao VARCHAR(15) do schema.sql

    private final StringBuilder nome = new StringBuilder();
    private String mensagemErro = "";
    private float tempo = 0f;   // controla o cursor piscando

    public LoginScreen(Main game) {
        super(game);
    }

    @Override
    protected InputProcessor criarInput() {
        return new InputAdapter() {
            @Override
            public boolean keyTyped(char caractere) {
                tratarTecla(caractere);
                return true;
            }
        };
    }

    private void tratarTecla(char caractere) {
        if (caractere == '\n' || caractere == '\r') {
            entrar();
        } else if (caractere == '\b') {
            if (nome.length() > 0) nome.deleteCharAt(nome.length() - 1);
            mensagemErro = "";
        } else if ((Character.isLetterOrDigit(caractere) || caractere == '_')
                && nome.length() < TAMANHO_MAXIMO) {
            nome.append(caractere);
            mensagemErro = "";
        }
    }

    private void entrar() {
        String username = nome.toString().trim();
        if (username.isEmpty()) {
            mensagemErro = "Digite um nome de usuário.";
            return;
        }

        try {
            CriadorTabelas.garantirTabelas();

            // Busca no banco; se não existir, cria com 0 pontos
            Usuario usuario = game.usuarioDAO.buscarPorNome(username);
            if (usuario == null) {
                usuario = new Usuario(username, 0);
                game.usuarioDAO.inserir(usuario);
            }

            game.usuarioAtual = usuario;
            game.irPara(TipoTela.MENU);

        } catch (BancoException e) {
            Gdx.app.error("LoginScreen", "Falha ao acessar o banco", e);
            mensagemErro = "Banco de dados indisponível.\nVerifique se o Docker está rodando.";
        }
    }

    @Override
    protected void desenharConteudo(float delta) {
        tempo += delta;

        desenharTexto("METEOR MATH", LARGURA_MUNDO / 2f, 12f, 0.5f, 0.16f, DESTAQUE);
        desenharTexto("Digite seu nome de usuário e aperte ENTER",
            LARGURA_MUNDO / 2f, 9.5f, 0.5f, FONTE_ESCALA, Color.WHITE);

        // Caixa do campo de texto
        float caixaLargura = 12f;
        float caixaAltura = 2f;
        float caixaX = (LARGURA_MUNDO - caixaLargura) / 2f;
        float caixaCentroY = 7f;
        desenharBloco(caixaX, caixaCentroY - caixaAltura / 2f, caixaLargura, caixaAltura, BLOCO_COR);

        String cursor = ((int) (tempo * 2) % 2 == 0) ? "_" : "";
        desenharTexto(nome + cursor, caixaX + 0.6f, caixaCentroY, 0f, 0.1f, Color.WHITE);

        if (!mensagemErro.isEmpty()) {
            desenharTexto(mensagemErro, LARGURA_MUNDO / 2f, 4.3f, 0.5f, FONTE_ESCALA, Color.RED);
        }
    }
}