package com.badlogic.drop.screen;

import com.badlogic.drop.Main;
import com.badlogic.drop.banco.BancoException;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class GameScreen implements Screen {

    // ------------------------------------------------------------------
    // CONSTANTES (mexa aqui para ajustar o jogo)
    // ------------------------------------------------------------------

    // Tamanho do mundo (em unidades, não em pixels)
    private static final float LARGURA_MUNDO = 25f;
    private static final float ALTURA_MUNDO = 15f;

    // Foguete
    private static final float FOGUETE_LARGURA = 4f;
    private static final float FOGUETE_ALTURA = 5f;

    // Meteoros
    private static final float METEORO_TAMANHO = 4f;
    private static final float METEORO_VELOCIDADE = 2.0f;   // unidades por segundo
    private static final float METEORO_INTERVALO = 2.4f;    // segundos entre cada meteoro
    private static final float METEORO_ESPACO_MINIMO = 0.5f; // folga mínima entre meteoros
    private static final int TENTATIVAS_POSICAO = 10;        // tentativas de achar um lugar livre

    // Explosão (sprite sheet: explosao.png, frames lado a lado numa única linha)
    private static final int EXPLOSAO_FRAMES = 8;            // quantos frames tem a imagem
    private static final float EXPLOSAO_DURACAO_FRAME = 0.06f; // segundos por frame (menor = mais rápido)
    private static final float EXPLOSAO_TAMANHO = 6f;        // tamanho no mundo (meteoro tem 4)

    // Raio (sai do foguete e vai até o meteoro que será destruído)
    private static final float RAIO_VIAGEM = 0.08f;          // segundos para o raio "esticar" até o meteoro
    private static final float RAIO_DURACAO = 0.20f;         // segundos até o raio sumir por completo
    private static final float RAIO_ESPESSURA_NUCLEO = 0.12f; // linha branca do meio
    private static final float RAIO_ESPESSURA_BRILHO = 0.45f; // brilho colorido em volta
    private static final float RAIO_ORIGEM_Y = FOGUETE_ALTURA - 0.4f; // altura da "ponta" do foguete
    private static final float EXPLOSAO_ATRASO = RAIO_VIAGEM; // explosão começa quando o raio chega

    // Áudio (coloque os arquivos na pasta assets; se não existirem, o jogo roda sem som)
    private static final String ARQUIVO_MUSICA = "musica_fundo.mp3";
    private static final String ARQUIVO_SOM_EXPLOSAO = "som_explosao.mp3";
    private static final float VOLUME_MUSICA = 0.4f;
    private static final float VOLUME_EXPLOSAO = 0.8f;

    // Regras
    private static final int VIDA_INICIAL = 3;
    private static final int PONTOS_POR_ACERTO = 10;         // pontos por meteoro destruído

    // Texto
    private static final float FONTE_ESCALA = 0.08f;
    private static final float BLOCO_PADDING = 0.25f;        // espaço entre o texto e a borda do bloco
    private static final Color BLOCO_COR = new Color(0f, 0f, 0f, 0.75f);

    // Telas de pause / game over
    private static final Color OVERLAY_COR = new Color(0f, 0f, 0f, 0.6f);
    private static final Color SELECAO_COR = new Color(0.2f, 0.35f, 0.8f, 0.85f);
    private static final float OPCAO_LARGURA = 10f;
    private static final float OPCAO_ALTURA = 1.4f;
    private static final float OPCAO_ESPACO = 1.8f;
    private static final float OPCAO_PRIMEIRA_Y = 6.2f;      // centro vertical da primeira opção
    private static final String[] OPCOES_PAUSA = { "Voltar ao jogo", "Voltar ao menu" };
    private static final String[] OPCOES_GAME_OVER = { "Jogar novamente", "Voltar ao menu" };

    // ------------------------------------------------------------------
    // CLASSES AUXILIARES
    // ------------------------------------------------------------------

    /** Um meteoro com a sua equação e a resposta correta. */
    public static class MeteoroObjeto {
        public final Sprite sprite;
        public final String equacao;
        public final int respostaCorreta;

        public MeteoroObjeto(Sprite sprite, String equacao, int respostaCorreta) {
            this.sprite = sprite;
            this.equacao = equacao;
            this.respostaCorreta = respostaCorreta;
        }
    }

    /** Uma explosão em andamento: posição do centro e há quanto tempo está rodando. */
    private static class Explosao {
        final float centroX;
        final float centroY;
        float tempo;               // começa negativo: é o atraso até o raio chegar
        boolean tocouSom = false;

        Explosao(float centroX, float centroY, float atraso) {
            this.centroX = centroX;
            this.centroY = centroY;
            this.tempo = -atraso;
        }
    }

    /** Um raio do foguete até o ponto onde o meteoro estava. */
    private static class Raio {
        final float origemX, origemY;
        final float destinoX, destinoY;
        float tempo = 0f;

        Raio(float origemX, float origemY, float destinoX, float destinoY) {
            this.origemX = origemX;
            this.origemY = origemY;
            this.destinoX = destinoX;
            this.destinoY = destinoY;
        }
    }

    private enum Estado { JOGANDO, PAUSADO, GAME_OVER }

    // ------------------------------------------------------------------
    // ATRIBUTOS
    // ------------------------------------------------------------------

    private final Main game;

    // Compartilhados com a Main (atalhos)
    private final SpriteBatch spriteBatch;
    private final BitmapFont font;

    // Texturas
    private Texture backgroundTexture;
    private Texture fogueteTexture;
    private Texture meteoroTexture;
    private Texture explosaoTexture;
    private Texture pixelBranco; // 1x1 branco, usado para desenhar os blocos

    // Frames da explosão (o "vetor de sprites")
    private TextureRegion[] explosaoFrames;

    // Região do pixel branco, usada para desenhar o raio (esticado e rotacionado)
    private TextureRegion pixelBrancoRegiao;

    // Áudio (pode ser null se o arquivo não existir)
    private Music musicaFundo;
    private Sound somExplosao;

    // Desenho
    private FitViewport viewport;
    private final GlyphLayout layout = new GlyphLayout(); // mede o tamanho do texto
    private final Vector2 ponteiro = new Vector2();

    // Objetos do jogo
    private Sprite fogueteSprite;
    private Array<MeteoroObjeto> meteoros;
    private Array<Explosao> explosoes;
    private Array<Raio> raios;

    // Estado do jogo
    private Estado estado = Estado.JOGANDO;
    private int opcaoSelecionada = 0;
    private float meteoroTimer;
    private final StringBuilder entradaUsuario = new StringBuilder();
    private int vida = VIDA_INICIAL;
    private int pontos = 0;
    private String avisoSalvamento = "";

    // Retângulos reutilizados (evita criar objetos novos a cada frame)
    private final Rectangle retanguloNovo = new Rectangle();
    private final Rectangle retanguloExistente = new Rectangle();

    // ------------------------------------------------------------------
    // CICLO DE VIDA
    // ------------------------------------------------------------------

    public GameScreen(Main game) {
        this.game = game;
        this.spriteBatch = game.batch;
        this.font = game.font;

        backgroundTexture = new Texture("background.png");
        fogueteTexture = new Texture("foguete.png");
        meteoroTexture = new Texture("meteoro.png");
        explosaoTexture = new Texture("explosao.png");
        pixelBranco = criarPixelBranco();

        explosaoFrames = cortarFramesDaExplosao();
        pixelBrancoRegiao = new TextureRegion(pixelBranco);

        musicaFundo = carregarMusica(ARQUIVO_MUSICA);
        somExplosao = carregarSom(ARQUIVO_SOM_EXPLOSAO);

        viewport = new FitViewport(LARGURA_MUNDO, ALTURA_MUNDO);

        fogueteSprite = new Sprite(fogueteTexture);
        fogueteSprite.setSize(FOGUETE_LARGURA, FOGUETE_ALTURA);
        // O foguete fica sempre centralizado na parte de baixo
        fogueteSprite.setPosition((LARGURA_MUNDO - FOGUETE_LARGURA) / 2f, 0);

        meteoros = new Array<MeteoroObjeto>();
        explosoes = new Array<Explosao>();
        raios = new Array<Raio>();
    }

    @Override
    public void show() {
        font.getData().setScale(FONTE_ESCALA);
        font.setColor(Color.WHITE);
        configurarInput();
        tocarMusica();
    }

    @Override
    public void render(float delta) {
        if (estado == Estado.JOGANDO) {
            atualizar(delta);
        }
        desenhar();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void pause() { }

    @Override
    public void resume() { }

    @Override
    public void hide() {
        if (musicaFundo != null) musicaFundo.stop();
    }

    @Override
    public void dispose() {
        // Só o que esta tela criou. batch e font são da Main.
        backgroundTexture.dispose();
        fogueteTexture.dispose();
        meteoroTexture.dispose();
        explosaoTexture.dispose();
        pixelBranco.dispose();
        if (musicaFundo != null) musicaFundo.dispose();
        if (somExplosao != null) somExplosao.dispose();
    }

    // ------------------------------------------------------------------
    // CONFIGURAÇÃO INICIAL
    // ------------------------------------------------------------------

    /** Cria uma textura de 1x1 pixel branco. Esticada, vira qualquer retângulo colorido. */
    private Texture criarPixelBranco() {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        Texture textura = new Texture(pixmap);
        pixmap.dispose();
        return textura;
    }

    /** Carrega a música de fundo; devolve null (sem travar o jogo) se o arquivo não existir. */
    private Music carregarMusica(String arquivo) {
        if (!Gdx.files.internal(arquivo).exists()) {
            Gdx.app.log("GameScreen", "Música não encontrada: " + arquivo + " (jogo seguirá sem música)");
            return null;
        }
        Music musica = Gdx.audio.newMusic(Gdx.files.internal(arquivo));
        musica.setLooping(true);
        musica.setVolume(VOLUME_MUSICA);
        return musica;
    }

    /** Carrega um efeito sonoro; devolve null (sem travar o jogo) se o arquivo não existir. */
    private Sound carregarSom(String arquivo) {
        if (!Gdx.files.internal(arquivo).exists()) {
            Gdx.app.log("GameScreen", "Som não encontrado: " + arquivo + " (jogo seguirá sem esse som)");
            return null;
        }
        return Gdx.audio.newSound(Gdx.files.internal(arquivo));
    }

    private void tocarMusica() {
        if (musicaFundo != null && !musicaFundo.isPlaying()) musicaFundo.play();
    }

    /** Recorta explosao.png (frames lado a lado) em um vetor de TextureRegion. */
    private TextureRegion[] cortarFramesDaExplosao() {
        int larguraFrame = explosaoTexture.getWidth() / EXPLOSAO_FRAMES;
        int alturaFrame = explosaoTexture.getHeight();

        TextureRegion[] frames = new TextureRegion[EXPLOSAO_FRAMES];
        for (int i = 0; i < EXPLOSAO_FRAMES; i++) {
            frames[i] = new TextureRegion(explosaoTexture, i * larguraFrame, 0, larguraFrame, alturaFrame);
        }
        return frames;
    }

    private void configurarInput() {
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyTyped(char caractere) {
                if (estado == Estado.JOGANDO) {
                    tratarTecla(caractere);
                }
                return true;
            }

            @Override
            public boolean keyDown(int keycode) {
                tratarTeclaDeControle(keycode);
                return true;
            }

            @Override
            public boolean mouseMoved(int screenX, int screenY) {
                int indice = opcaoEm(screenX, screenY);
                if (indice >= 0) opcaoSelecionada = indice;
                return true;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                int indice = opcaoEm(screenX, screenY);
                if (button == Input.Buttons.LEFT && indice >= 0) {
                    opcaoSelecionada = indice;
                    confirmarOpcao();
                }
                return true;
            }
        });
    }

    // ------------------------------------------------------------------
    // INPUT
    // ------------------------------------------------------------------

    private void tratarTecla(char caractere) {
        if (caractere == '\n' || caractere == '\r') {
            confirmarResposta();
        } else if (caractere == '\b') {
            apagarUltimoDigito();
        } else if (Character.isDigit(caractere)) {
            entradaUsuario.append(caractere);
        }
    }

    /** Teclas de controle: ESC (pause) e navegação nas telas de pause / game over. */
    private void tratarTeclaDeControle(int keycode) {
        if (keycode == Input.Keys.ESCAPE) {
            if (estado == Estado.JOGANDO) {
                pausar();
            } else if (estado == Estado.PAUSADO) {
                retomar();
            }
            return;
        }

        if (estado == Estado.JOGANDO) return;

        int total = opcoesAtuais().length;
        if (keycode == Input.Keys.UP || keycode == Input.Keys.W) {
            opcaoSelecionada = (opcaoSelecionada - 1 + total) % total;
        } else if (keycode == Input.Keys.DOWN || keycode == Input.Keys.S) {
            opcaoSelecionada = (opcaoSelecionada + 1) % total;
        } else if (keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER) {
            confirmarOpcao();
        }
    }

    private void apagarUltimoDigito() {
        if (entradaUsuario.length() > 0) {
            entradaUsuario.deleteCharAt(entradaUsuario.length() - 1);
        }
    }

    /** Chamado ao apertar Enter: destrói os meteoros cuja resposta bate com a digitada. */
    private void confirmarResposta() {
        if (entradaUsuario.length() == 0) return;

        try {
            int respostaDigitada = Integer.parseInt(entradaUsuario.toString().trim());
            int destruidos = destruirMeteoroComResposta(respostaDigitada);
            pontos += destruidos * PONTOS_POR_ACERTO;
        } catch (NumberFormatException e) {
            // Entrada inválida: ignora
        }

        entradaUsuario.setLength(0);
    }

    /** @return quantos meteoros foram destruídos */
    private int destruirMeteoroComResposta(int resposta) {
        int destruidos = 0;
        // De trás pra frente, para remover itens sem pular nenhum
        for (int i = meteoros.size - 1; i >= 0; i--) {
            MeteoroObjeto meteoro = meteoros.get(i);
            if (meteoro.respostaCorreta == resposta) {
                criarExplosao(meteoro.sprite);   // explode no lugar onde o meteoro estava
                meteoros.removeIndex(i);
                destruidos++;
            }
        }
        return destruidos;
    }

    // ------------------------------------------------------------------
    // ESTADOS: PAUSE, GAME OVER, REINICIAR
    // ------------------------------------------------------------------

    private void pausar() {
        estado = Estado.PAUSADO;
        opcaoSelecionada = 0;
        avisoSalvamento = "";
        entradaUsuario.setLength(0);   // evita enviar uma resposta pela metade ao retomar
        if (musicaFundo != null) musicaFundo.pause();
    }

    private void retomar() {
        estado = Estado.JOGANDO;
        tocarMusica();
    }

    private void fimDeJogo() {
        vida = 0;
        estado = Estado.GAME_OVER;
        opcaoSelecionada = 0;
        entradaUsuario.setLength(0);
        if (musicaFundo != null) musicaFundo.stop();
        salvarPontuacao();
    }

    private void reiniciar() {
        vida = VIDA_INICIAL;
        pontos = 0;
        meteoros.clear();
        explosoes.clear();
        raios.clear();
        meteoroTimer = 0;
        entradaUsuario.setLength(0);
        avisoSalvamento = "";
        estado = Estado.JOGANDO;
        tocarMusica();
    }

    /** Guarda a pontuação no banco (vira recorde se for maior que a já salva). */
    private void salvarPontuacao() {
        avisoSalvamento = "";
        if (game.usuarioAtual == null) return;

        try {
            game.usuarioDAO.salvarPontuacaoSeMaior(game.usuarioAtual, pontos);
        } catch (BancoException e) {
            Gdx.app.error("GameScreen", "Falha ao salvar a pontuação", e);
            avisoSalvamento = "Não foi possível salvar a pontuação.";
        }
    }

    private String[] opcoesAtuais() {
        return (estado == Estado.GAME_OVER) ? OPCOES_GAME_OVER : OPCOES_PAUSA;
    }

    private void confirmarOpcao() {
        if (estado == Estado.PAUSADO) {
            if (opcaoSelecionada == 0) {
                retomar();
            } else {
                salvarPontuacao();               // salva o score do momento do pause
                game.irPara(TipoTela.MENU);
            }
        } else if (estado == Estado.GAME_OVER) {
            if (opcaoSelecionada == 0) {
                reiniciar();
            } else {
                game.irPara(TipoTela.MENU);      // já foi salvo ao morrer
            }
        }
    }

    private float opcaoCentroY(int indice) {
        return OPCAO_PRIMEIRA_Y - indice * OPCAO_ESPACO;
    }

    /** Devolve o índice da opção sob o mouse, ou -1 (só vale nas telas de pause / game over). */
    private int opcaoEm(int screenX, int screenY) {
        if (estado == Estado.JOGANDO) return -1;

        viewport.unproject(ponteiro.set(screenX, screenY));
        for (int i = 0; i < opcoesAtuais().length; i++) {
            boolean dentroX = Math.abs(ponteiro.x - LARGURA_MUNDO / 2f) <= OPCAO_LARGURA / 2f;
            boolean dentroY = Math.abs(ponteiro.y - opcaoCentroY(i)) <= OPCAO_ALTURA / 2f;
            if (dentroX && dentroY) return i;
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // LÓGICA
    // ------------------------------------------------------------------

    private void atualizar(float delta) {
        moverMeteoros(delta);
        atualizarRaios(delta);
        atualizarExplosoes(delta);

        if (vida <= 0) {
            fimDeJogo();
            return;
        }

        atualizarSpawnDeMeteoros(delta);
    }

    private void moverMeteoros(float delta) {
        // Percorre de trás pra frente para poder remover itens com segurança
        for (int i = meteoros.size - 1; i >= 0; i--) {
            Sprite sprite = meteoros.get(i).sprite;
            sprite.translateY(-METEORO_VELOCIDADE * delta);

            // Saiu da tela por baixo: perde uma vida
            if (sprite.getY() < -sprite.getHeight()) {
                meteoros.removeIndex(i);
                vida -= 1;
            }
        }
    }

    /** Dispara um raio do foguete até o meteoro destruído e agenda a explosão para quando ele chegar. */
    private void criarExplosao(Sprite meteoro) {
        float centroX = meteoro.getX() + meteoro.getWidth() / 2f;
        float centroY = meteoro.getY() + meteoro.getHeight() / 2f;

        raios.add(new Raio(LARGURA_MUNDO / 2f, RAIO_ORIGEM_Y, centroX, centroY));
        explosoes.add(new Explosao(centroX, centroY, EXPLOSAO_ATRASO));
    }

    /** Avança o tempo de cada raio e remove os que já sumiram. */
    private void atualizarRaios(float delta) {
        for (int i = raios.size - 1; i >= 0; i--) {
            Raio raio = raios.get(i);
            raio.tempo += delta;
            if (raio.tempo >= RAIO_DURACAO) {
                raios.removeIndex(i);
            }
        }
    }

    /** Avança o tempo de cada explosão, toca o som quando ela começa e remove as que terminaram. */
    private void atualizarExplosoes(float delta) {
        float duracaoTotal = EXPLOSAO_FRAMES * EXPLOSAO_DURACAO_FRAME;
        for (int i = explosoes.size - 1; i >= 0; i--) {
            Explosao explosao = explosoes.get(i);
            explosao.tempo += delta;

            if (explosao.tempo >= 0 && !explosao.tocouSom) {
                explosao.tocouSom = true;
                if (somExplosao != null) somExplosao.play(VOLUME_EXPLOSAO);
            }

            if (explosao.tempo >= duracaoTotal) {
                explosoes.removeIndex(i);
            }
        }
    }

    private void atualizarSpawnDeMeteoros(float delta) {
        meteoroTimer += delta;
        if (meteoroTimer < METEORO_INTERVALO) return;

        // Só zera o timer se conseguiu criar; se não houver espaço livre,
        // tenta de novo no próximo frame.
        if (criarMeteoro()) {
            meteoroTimer = 0;
        }
    }

    /**
     * Cria um meteoro numa posição horizontal que não colide com os outros.
     * @return true se criou, false se não achou espaço livre
     */
    private boolean criarMeteoro() {
        float x = encontrarXLivre();
        if (x < 0) return false;

        Sprite sprite = new Sprite(meteoroTexture);
        sprite.setSize(METEORO_TAMANHO, METEORO_TAMANHO);
        sprite.setPosition(x, ALTURA_MUNDO);

        int a = MathUtils.random(10, 20);
        int b = MathUtils.random(10, 20);

        meteoros.add(new MeteoroObjeto(sprite, a + "+" + b, a + b));
        return true;
    }

    /** Sorteia posições X até achar uma que não sobreponha outro meteoro. Retorna -1 se falhar. */
    private float encontrarXLivre() {
        for (int tentativa = 0; tentativa < TENTATIVAS_POSICAO; tentativa++) {
            float x = MathUtils.random(0f, LARGURA_MUNDO - METEORO_TAMANHO);
            retanguloNovo.set(x, ALTURA_MUNDO, METEORO_TAMANHO, METEORO_TAMANHO);

            if (!sobrepoeAlgumMeteoro(retanguloNovo)) {
                return x;
            }
        }
        return -1f;
    }

    private boolean sobrepoeAlgumMeteoro(Rectangle area) {
        for (MeteoroObjeto meteoro : meteoros) {
            Sprite s = meteoro.sprite;
            // Aumenta um pouco o retângulo existente para manter uma folga entre eles
            retanguloExistente.set(
                s.getX() - METEORO_ESPACO_MINIMO,
                s.getY() - METEORO_ESPACO_MINIMO,
                s.getWidth() + METEORO_ESPACO_MINIMO * 2,
                s.getHeight() + METEORO_ESPACO_MINIMO * 2
            );
            if (area.overlaps(retanguloExistente)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------
    // DESENHO
    // ------------------------------------------------------------------

    private void desenhar() {
        viewport.apply();
        spriteBatch.setProjectionMatrix(viewport.getCamera().combined);
        spriteBatch.begin();

        spriteBatch.draw(backgroundTexture, 0, 0, LARGURA_MUNDO, ALTURA_MUNDO);
        fogueteSprite.draw(spriteBatch);

        desenharPainelNoCanto("Vida: " + vida, false);
        desenharPainelNoCanto("Pontos: " + pontos, true);

        for (MeteoroObjeto meteoro : meteoros) {
            desenharMeteoro(meteoro);
        }

        desenharRaios();
        desenharExplosoes();

        desenharEntradaDoUsuario();

        if (estado != Estado.JOGANDO) {
            desenharTelaSobreposta();
        }

        spriteBatch.end();
    }

    /** Desenha cada raio: um brilho colorido por baixo e uma linha branca fina por cima. */
    private void desenharRaios() {
        for (Raio raio : raios) {
            float progresso = Math.min(1f, raio.tempo / RAIO_VIAGEM);
            float alpha = (raio.tempo < RAIO_VIAGEM)
                ? 1f
                : 1f - (raio.tempo - RAIO_VIAGEM) / (RAIO_DURACAO - RAIO_VIAGEM);
            alpha = MathUtils.clamp(alpha, 0f, 1f);

            float dx = raio.destinoX - raio.origemX;
            float dy = raio.destinoY - raio.origemY;
            float comprimento = (float) Math.sqrt(dx * dx + dy * dy) * progresso;
            float angulo = MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees;

            desenharFeixe(raio.origemX, raio.origemY, comprimento, angulo,
                RAIO_ESPESSURA_BRILHO, 0.2f, 0.8f, 1f, alpha * 0.5f);
            desenharFeixe(raio.origemX, raio.origemY, comprimento, angulo,
                RAIO_ESPESSURA_NUCLEO, 1f, 1f, 1f, alpha);
        }
    }

    /** Retângulo fino que começa em (x, y), tem o comprimento dado e está girado em 'angulo' graus. */
    private void desenharFeixe(float x, float y, float comprimento, float angulo,
                               float espessura, float r, float g, float b, float a) {
        spriteBatch.setColor(r, g, b, a);
        spriteBatch.draw(pixelBrancoRegiao,
            x, y - espessura / 2f,         // posição (canto inferior esquerdo, antes de girar)
            0f, espessura / 2f,            // ponto de rotação: a origem do raio
            comprimento, espessura,        // tamanho
            1f, 1f, angulo);
        spriteBatch.setColor(Color.WHITE);
    }

    /** Desenha o frame atual de cada explosão em andamento. */
    private void desenharExplosoes() {
        for (Explosao explosao : explosoes) {
            if (explosao.tempo < 0) continue;   // ainda esperando o raio chegar

            int frame = (int) (explosao.tempo / EXPLOSAO_DURACAO_FRAME);
            if (frame >= EXPLOSAO_FRAMES) frame = EXPLOSAO_FRAMES - 1;

            spriteBatch.draw(explosaoFrames[frame],
                explosao.centroX - EXPLOSAO_TAMANHO / 2f,
                explosao.centroY - EXPLOSAO_TAMANHO / 2f,
                EXPLOSAO_TAMANHO, EXPLOSAO_TAMANHO);
        }
    }

    /** Desenha o meteoro e, no centro dele, um bloco escuro com a equação. */
    private void desenharMeteoro(MeteoroObjeto meteoro) {
        Sprite sprite = meteoro.sprite;
        sprite.draw(spriteBatch);

        float centroX = sprite.getX() + sprite.getWidth() / 2f;
        float centroY = sprite.getY() + sprite.getHeight() / 2f;

        desenharTextoComBloco(meteoro.equacao, centroX, centroY);
    }

    private void desenharEntradaDoUsuario() {
        // Canto inferior esquerdo; usa o mesmo estilo de bloco para ficar legível
        String texto = ": " + entradaUsuario;
        layout.setText(font, texto);
        float centroX = 1f + (layout.width / 2f) + BLOCO_PADDING;
        float centroY = 1f;
        desenharTextoComBloco(texto, centroX, centroY);
    }

    /** Desenha um texto centralizado em (centroX, centroY) com um bloco escuro atrás dele. */
    private void desenharTextoComBloco(String texto, float centroX, float centroY) {
        layout.setText(font, texto);

        float blocoLargura = layout.width + BLOCO_PADDING * 2;
        float blocoAltura = layout.height + BLOCO_PADDING * 2;
        float blocoX = centroX - blocoLargura / 2f;
        float blocoY = centroY - blocoAltura / 2f;

        desenharBloco(blocoX, blocoY, blocoLargura, blocoAltura, BLOCO_COR);

        // Texto (o BitmapFont desenha a partir do topo do texto)
        float textoX = centroX - layout.width / 2f;
        float textoY = centroY + layout.height / 2f;
        font.draw(spriteBatch, layout, textoX, textoY);
    }

    /** Painel no topo da tela: esquerda (vida) ou direita (pontos). */
    private void desenharPainelNoCanto(String texto, boolean aDireita) {
        layout.setText(font, texto);

        float largura = layout.width + BLOCO_PADDING * 2;
        float altura = layout.height + BLOCO_PADDING * 2;
        float x = aDireita ? LARGURA_MUNDO - largura : 0f;
        float y = ALTURA_MUNDO - altura;

        desenharBloco(x, y, largura, altura, BLOCO_COR);
        font.draw(spriteBatch, layout, x + BLOCO_PADDING, y + altura - BLOCO_PADDING);
    }

    /** Pause e Game Over: escurece o jogo e mostra título, pontuação e opções. */
    private void desenharTelaSobreposta() {
        boolean gameOver = (estado == Estado.GAME_OVER);

        desenharBloco(0, 0, LARGURA_MUNDO, ALTURA_MUNDO, OVERLAY_COR);

        desenharTextoCentralizado(gameOver ? "GAME OVER" : "PAUSADO",
            LARGURA_MUNDO / 2f, 12f, 0.16f, gameOver ? Color.RED : Color.YELLOW);
        desenharTextoCentralizado("Pontos: " + pontos, LARGURA_MUNDO / 2f, 10.3f, 0.1f, Color.WHITE);

        if (game.usuarioAtual != null) {
            desenharTextoCentralizado("Recorde: " + game.usuarioAtual.getPontos(),
                LARGURA_MUNDO / 2f, 9.2f, FONTE_ESCALA, Color.LIGHT_GRAY);
        }

        if (!avisoSalvamento.isEmpty()) {
            desenharTextoCentralizado(avisoSalvamento, LARGURA_MUNDO / 2f, 8.1f, FONTE_ESCALA, Color.RED);
        }

        String[] opcoes = opcoesAtuais();
        for (int i = 0; i < opcoes.length; i++) {
            float cy = opcaoCentroY(i);
            Color corBloco = (i == opcaoSelecionada) ? SELECAO_COR : BLOCO_COR;
            desenharBloco((LARGURA_MUNDO - OPCAO_LARGURA) / 2f, cy - OPCAO_ALTURA / 2f,
                OPCAO_LARGURA, OPCAO_ALTURA, corBloco);
            desenharTextoCentralizado(opcoes[i], LARGURA_MUNDO / 2f, cy, FONTE_ESCALA, Color.WHITE);
        }

        String dica = gameOver
            ? "Setas CIMA/BAIXO e ENTER (ou use o mouse)"
            : "ESC - voltar ao jogo";
        desenharTextoCentralizado(dica, LARGURA_MUNDO / 2f, 1.5f, FONTE_ESCALA, Color.LIGHT_GRAY);
    }

    private void desenharBloco(float x, float y, float largura, float altura, Color cor) {
        spriteBatch.setColor(cor);
        spriteBatch.draw(pixelBranco, x, y, largura, altura);
        spriteBatch.setColor(Color.WHITE); // volta ao normal para não tingir os próximos desenhos
    }

    /** Texto centralizado em (centroX, centroY), com escala e cor próprias. */
    private void desenharTextoCentralizado(String texto, float centroX, float centroY, float escala, Color cor) {
        font.getData().setScale(escala);
        font.setColor(cor);
        layout.setText(font, texto);
        font.draw(spriteBatch, layout, centroX - layout.width / 2f, centroY + layout.height / 2f);

        font.getData().setScale(FONTE_ESCALA);
        font.setColor(Color.WHITE);
    }
}