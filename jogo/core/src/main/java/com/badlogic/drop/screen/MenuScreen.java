package com.badlogic.drop.screen;

import com.badlogic.drop.Main;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;

public class MenuScreen extends TelaBase {

    private static final String[] OPCOES = { "Jogar", "Ranking", "Trocar de usuário", "Sair" };

    private static final float OPCAO_LARGURA = 10f;
    private static final float OPCAO_ALTURA = 1.4f;
    private static final float OPCAO_ESPACO = 1.8f;
    private static final float OPCAO_PRIMEIRA_Y = 9f;   // centro vertical da primeira opção

    private int selecionada = 0;

    public MenuScreen(Main game) {
        super(game);
    }

    @Override
    protected InputProcessor criarInput() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.UP || keycode == Input.Keys.W) {
                    selecionada = (selecionada - 1 + OPCOES.length) % OPCOES.length;
                } else if (keycode == Input.Keys.DOWN || keycode == Input.Keys.S) {
                    selecionada = (selecionada + 1) % OPCOES.length;
                } else if (keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER) {
                    confirmar();
                }
                return true;
            }

            @Override
            public boolean mouseMoved(int screenX, int screenY) {
                int indice = opcaoEm(screenX, screenY);
                if (indice >= 0) selecionada = indice;
                return true;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                int indice = opcaoEm(screenX, screenY);
                if (button == Input.Buttons.LEFT && indice >= 0) {
                    selecionada = indice;
                    confirmar();
                }
                return true;
            }
        };
    }

    private void confirmar() {
        switch (selecionada) {
            case 0:
                game.irPara(TipoTela.JOGO);
                break;
            case 1:
                game.irPara(TipoTela.RANK);
                break;
            case 2:
                game.usuarioAtual = null;     // "desloga" e volta para o login
                game.irPara(TipoTela.LOGIN);
                break;
            case 3:
                Gdx.app.exit();
                break;
        }
    }

    private float centroY(int indice) {
        return OPCAO_PRIMEIRA_Y - indice * OPCAO_ESPACO;
    }

    /** Devolve o índice da opção sob o mouse, ou -1 se não houver. */
    private int opcaoEm(int screenX, int screenY) {
        Vector2 p = paraMundo(screenX, screenY);
        for (int i = 0; i < OPCOES.length; i++) {
            boolean dentroX = Math.abs(p.x - LARGURA_MUNDO / 2f) <= OPCAO_LARGURA / 2f;
            boolean dentroY = Math.abs(p.y - centroY(i)) <= OPCAO_ALTURA / 2f;
            if (dentroX && dentroY) return i;
        }
        return -1;
    }

    @Override
    protected void desenharConteudo(float delta) {
        desenharTexto("MENU", LARGURA_MUNDO / 2f, 13f, 0.5f, 0.16f, DESTAQUE);

        if (game.usuarioAtual != null) {
            String info = "Jogador: " + game.usuarioAtual.getNome()
                + "   |   Pontos: " + game.usuarioAtual.getPontos();
            desenharTexto(info, LARGURA_MUNDO / 2f, 11.2f, 0.5f, FONTE_ESCALA, Color.WHITE);
        }

        for (int i = 0; i < OPCOES.length; i++) {
            float cy = centroY(i);
            Color corBloco = (i == selecionada) ? SELECAO_COR : BLOCO_COR;
            desenharBloco((LARGURA_MUNDO - OPCAO_LARGURA) / 2f, cy - OPCAO_ALTURA / 2f,
                OPCAO_LARGURA, OPCAO_ALTURA, corBloco);
            desenharTexto(OPCOES[i], LARGURA_MUNDO / 2f, cy, 0.5f, FONTE_ESCALA, Color.WHITE);
        }

        desenharTexto("Setas CIMA/BAIXO e ENTER (ou use o mouse)",
            LARGURA_MUNDO / 2f, 1.5f, 0.5f, FONTE_ESCALA, Color.LIGHT_GRAY);
    }
}