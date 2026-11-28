package com.badlogic.drop;

import com.badlogic.drop.screen.GameScreen;
import com.badlogic.drop.screen.TipoTela;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

public class Main extends Game {

    public SpriteBatch batch;
    public BitmapFont font;

    private TipoTela telaPedida = null;

    @Override
    public void create() {
        batch = new SpriteBatch();

        font = new BitmapFont();
        // Filtro linear deixa o texto pequeno mais nítido (menos "borrado/embolado")
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        // Impede que a fonte arredonde posições para inteiros (o que quebra com escala pequena)
        font.setUseIntegerPositions(false);

        trocarTela(TipoTela.JOGO);   // por enquanto só existe o jogo
    }

    /** As telas chamam isto para PEDIR a troca de tela. */
    public void irPara(TipoTela tela) {
        telaPedida = tela;
    }

    @Override
    public void render() {
        if (telaPedida != null) {
            trocarTela(telaPedida);
            telaPedida = null;
        }
        super.render();
    }

    private void trocarTela(TipoTela tipo) {
        Screen antiga = getScreen();

        switch (tipo) {
            case JOGO:
                setScreen(new GameScreen(this));
                break;
            // Quando criar as outras telas, acrescente um case para cada uma
        }

        if (antiga != null) antiga.dispose();
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        batch.dispose();
        font.dispose();
    }
}