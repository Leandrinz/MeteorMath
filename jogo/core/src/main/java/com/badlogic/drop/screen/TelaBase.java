package com.badlogic.drop.screen;

import com.badlogic.drop.Main;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** Base das telas de menu: cuida de fundo, viewport e dos desenhos de texto/bloco. */
public abstract class TelaBase implements Screen {

    protected static final float LARGURA_MUNDO = 25f;
    protected static final float ALTURA_MUNDO = 15f;

    protected static final float FONTE_ESCALA = 0.08f;
    protected static final float BLOCO_PADDING = 0.25f;

    protected static final Color BLOCO_COR = new Color(0f, 0f, 0f, 0.75f);
    protected static final Color FUNDO_COR = new Color(0f, 0f, 0f, 0.55f);
    protected static final Color SELECAO_COR = new Color(0.2f, 0.35f, 0.8f, 0.85f);
    protected static final Color DESTAQUE = Color.YELLOW;

    protected final Main game;
    protected final SpriteBatch batch;
    protected final BitmapFont font;
    protected final FitViewport viewport = new FitViewport(LARGURA_MUNDO, ALTURA_MUNDO);
    protected final GlyphLayout layout = new GlyphLayout();

    private final Texture backgroundTexture;
    private final Texture pixelBranco;
    private final Vector2 temp = new Vector2();

    protected TelaBase(Main game) {
        this.game = game;
        this.batch = game.batch;
        this.font = game.font;

        backgroundTexture = new Texture("background.png");

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        pixelBranco = new Texture(pixmap);
        pixmap.dispose();
    }

    /** Cada tela devolve o seu tratamento de teclado/mouse. */
    protected abstract InputProcessor criarInput();

    /** Cada tela desenha aqui o seu conteúdo (já dentro do batch.begin/end). */
    protected abstract void desenharConteudo(float delta);

    // ---------- CICLO DE VIDA ----------

    @Override
    public void show() {
        font.getData().setScale(FONTE_ESCALA);
        font.setColor(Color.WHITE);
        Gdx.input.setInputProcessor(criarInput());
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();

        batch.draw(backgroundTexture, 0, 0, LARGURA_MUNDO, ALTURA_MUNDO);
        desenharBloco(0, 0, LARGURA_MUNDO, ALTURA_MUNDO, FUNDO_COR); // escurece o fundo
        desenharConteudo(delta);

        batch.end();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }

    @Override
    public void dispose() {
        backgroundTexture.dispose();
        pixelBranco.dispose();
    }

    // ---------- AJUDANTES DE DESENHO ----------

    protected void desenharBloco(float x, float y, float largura, float altura, Color cor) {
        batch.setColor(cor);
        batch.draw(pixelBranco, x, y, largura, altura);
        batch.setColor(Color.WHITE);
    }

    /**
     * Desenha um texto.
     * @param ancora 0 = alinhado à esquerda de x, 0.5 = centralizado em x, 1 = alinhado à direita de x
     * @param y      centro vertical do texto
     */
    protected void desenharTexto(String texto, float x, float y, float ancora, float escala, Color cor) {
        font.getData().setScale(escala);
        font.setColor(cor);
        layout.setText(font, texto);
        font.draw(batch, layout, x - layout.width * ancora, y + layout.height / 2f);

        font.getData().setScale(FONTE_ESCALA);
        font.setColor(Color.WHITE);
    }

    /** Texto centralizado com um bloco escuro atrás, igual ao do jogo. */
    protected void desenharTextoComBloco(String texto, float centroX, float centroY, float escala, Color cor) {
        font.getData().setScale(escala);
        layout.setText(font, texto);
        float largura = layout.width + BLOCO_PADDING * 2;
        float altura = layout.height + BLOCO_PADDING * 2;
        font.getData().setScale(FONTE_ESCALA);

        desenharBloco(centroX - largura / 2f, centroY - altura / 2f, largura, altura, BLOCO_COR);
        desenharTexto(texto, centroX, centroY, 0.5f, escala, cor);
    }

    /** Converte uma posição da janela (pixels) para o mundo do jogo (usado no mouse). */
    protected Vector2 paraMundo(int screenX, int screenY) {
        return viewport.unproject(temp.set(screenX, screenY));
    }
}