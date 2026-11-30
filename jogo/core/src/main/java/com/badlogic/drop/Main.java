package com.badlogic.drop;

import com.badlogic.drop.screen.GameScreen;
import com.badlogic.drop.screen.LoginScreen;
import com.badlogic.drop.screen.MenuScreen;
import com.badlogic.drop.screen.RankScreen;
import com.badlogic.drop.screen.TipoTela;
import com.badlogic.drop.usuario.Usuario;
import com.badlogic.drop.usuario.UsuarioDAO;
import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

public class Main extends Game {

    public SpriteBatch batch;
    public BitmapFont font;

    /** Acesso ao banco para os usuários. */
    public final UsuarioDAO usuarioDAO = new UsuarioDAO();

    /** Usuário logado no momento (null enquanto ninguém estiver logado). */
    public Usuario usuarioAtual;

    private TipoTela telaPedida = null;

    @Override
    public void create() {
        batch = new SpriteBatch();

        font = new BitmapFont();
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        font.setUseIntegerPositions(false);

        trocarTela(TipoTela.LOGIN);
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
            case LOGIN:
                setScreen(new LoginScreen(this));
                break;
            case MENU:
                setScreen(new MenuScreen(this));
                break;
            case JOGO:
                setScreen(new GameScreen(this));
                break;
            case RANK:
                setScreen(new RankScreen(this));
                break;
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