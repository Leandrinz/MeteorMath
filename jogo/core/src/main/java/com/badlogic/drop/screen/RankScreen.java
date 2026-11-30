package com.badlogic.drop.screen;

import com.badlogic.drop.Main;
import com.badlogic.drop.service.RankingService;
import com.badlogic.drop.usuario.Usuario;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.drop.banco.BancoException;
import com.badlogic.gdx.Gdx;

import java.util.ArrayList;
import java.util.List;

public class RankScreen extends TelaBase {

    private static final int MAX_JOGADORES = 20;
    private static final int LINHAS_VISIVEIS = 7;
    private static final float ALTURA_LINHA = 1.2f;

    // Painel da lista
    private static final float PAINEL_X = 5f;
    private static final float PAINEL_LARGURA = 15f;
    private static final float PAINEL_TOPO = 11.2f;
    private static final float PAINEL_PADDING = 0.3f;

    // Colunas
    private static final float COLUNA_POSICAO_X = 5.8f;
    private static final float COLUNA_NOME_X = 8.0f;
    private static final float COLUNA_PONTOS_X = 18.5f;   // alinhada à direita

    private final List<Usuario> ranking;
    private int primeiraLinha = 0;   // índice do primeiro jogador visível (scroll)
    private String mensagemErro = "";

    public RankScreen(Main game) {
        super(game);

        List<Usuario> lista = new ArrayList<>();
        try {
            lista.addAll(RankingService.buscarTop20());
        } catch (BancoException e) {
            Gdx.app.error("RankScreen", "Falha ao carregar o ranking", e);
            mensagemErro = "Não foi possível carregar\no ranking.\nVerifique o banco de dados.";
        }

        // Garante ordem do maior para o menor e o limite de 20
        lista.sort((a, b) -> Integer.compare(b.getPontos(), a.getPontos()));
        ranking = lista.size() > MAX_JOGADORES
            ? new ArrayList<>(lista.subList(0, MAX_JOGADORES))
            : lista;
    }

    // ---------- INPUT ----------

    @Override
    protected InputProcessor criarInput() {
        return new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                switch (keycode) {
                    case Input.Keys.ESCAPE:
                    case Input.Keys.BACKSPACE:
                        game.irPara(TipoTela.MENU);
                        break;
                    case Input.Keys.UP:
                    case Input.Keys.W:
                        rolar(-1);
                        break;
                    case Input.Keys.DOWN:
                    case Input.Keys.S:
                        rolar(1);
                        break;
                    case Input.Keys.PAGE_UP:
                        rolar(-LINHAS_VISIVEIS);
                        break;
                    case Input.Keys.PAGE_DOWN:
                        rolar(LINHAS_VISIVEIS);
                        break;
                    case Input.Keys.HOME:
                        rolar(-MAX_JOGADORES);
                        break;
                    case Input.Keys.END:
                        rolar(MAX_JOGADORES);
                        break;
                }
                return true;
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                rolar((int) Math.signum(amountY));
                return true;
            }
        };
    }

    private int maximoDeScroll() {
        return Math.max(0, ranking.size() - LINHAS_VISIVEIS);
    }

    private void rolar(int linhas) {
        primeiraLinha = Math.max(0, Math.min(maximoDeScroll(), primeiraLinha + linhas));
    }

    // ---------- DESENHO ----------

    @Override
    protected void desenharConteudo(float delta) {
        desenharTexto("RANKING", LARGURA_MUNDO / 2f, 13.3f, 0.5f, 0.16f, DESTAQUE);

        if (ranking.isEmpty()) {
            desenharRankingVazio();
        } else {
            desenharLista();
        }

        desenharTexto("ESC - voltar ao menu", LARGURA_MUNDO / 2f, 0.9f, 0.5f, FONTE_ESCALA, Color.LIGHT_GRAY);
    }

    private void desenharRankingVazio() {
        float altura = 6f;
        desenharBloco(PAINEL_X, 7f - altura / 2f, PAINEL_LARGURA, altura, BLOCO_COR);

        if (!mensagemErro.isEmpty()) {
            desenharTexto(mensagemErro, LARGURA_MUNDO / 2f, 7f, 0.5f, FONTE_ESCALA, Color.RED);
        } else {
            desenharTexto("Nenhum jogador no\nranking ainda.\nJogue uma partida\npara aparecer aqui!",
                LARGURA_MUNDO / 2f, 7f, 0.5f, FONTE_ESCALA, Color.WHITE);
        }
    }

    private void desenharLista() {
        int linhasMostradas = Math.min(ranking.size(), LINHAS_VISIVEIS);
        float painelAltura = PAINEL_PADDING * 2 + linhasMostradas * ALTURA_LINHA;
        float painelBase = PAINEL_TOPO - painelAltura;

        // Cabeçalho
        float cabecalhoY = PAINEL_TOPO + 0.8f;
        desenharTexto("Pos.", COLUNA_POSICAO_X, cabecalhoY, 0f, FONTE_ESCALA, Color.LIGHT_GRAY);
        desenharTexto("Jogador", COLUNA_NOME_X, cabecalhoY, 0f, FONTE_ESCALA, Color.LIGHT_GRAY);
        desenharTexto("Pontos", COLUNA_PONTOS_X, cabecalhoY, 1f, FONTE_ESCALA, Color.LIGHT_GRAY);

        // Painel de fundo (só do tamanho das linhas que existem)
        desenharBloco(PAINEL_X, painelBase, PAINEL_LARGURA, painelAltura, BLOCO_COR);

        // Linhas
        String nomeLogado = game.usuarioAtual != null ? game.usuarioAtual.getNome() : null;
        for (int i = 0; i < linhasMostradas; i++) {
            int indice = primeiraLinha + i;
            Usuario jogador = ranking.get(indice);
            float y = PAINEL_TOPO - PAINEL_PADDING - ALTURA_LINHA * (i + 0.5f);

            Color cor = jogador.getNome().equals(nomeLogado) ? DESTAQUE : Color.WHITE;
            desenharTexto((indice + 1) + "º", COLUNA_POSICAO_X, y, 0f, FONTE_ESCALA, cor);
            desenharTexto(jogador.getNome(), COLUNA_NOME_X, y, 0f, FONTE_ESCALA, cor);
            desenharTexto(jogador.getPontos() + " pts", COLUNA_PONTOS_X, y, 1f, FONTE_ESCALA, cor);
        }

        // Barra de rolagem e informação (só quando há mais jogadores do que cabem)
        if (ranking.size() > LINHAS_VISIVEIS) {
            desenharBarraDeRolagem(painelBase, painelAltura);

            int ultimo = Math.min(ranking.size(), primeiraLinha + LINHAS_VISIVEIS);
            desenharTexto("Mostrando " + (primeiraLinha + 1) + "-" + ultimo + " de " + ranking.size()
                    + "  (setas ou roda do mouse para rolar)",
                LARGURA_MUNDO / 2f, painelBase - 0.9f, 0.5f, FONTE_ESCALA, Color.LIGHT_GRAY);
        }
    }

    private void desenharBarraDeRolagem(float painelBase, float painelAltura) {
        float barraX = PAINEL_X + PAINEL_LARGURA - 0.5f;
        float trilhoAltura = painelAltura - PAINEL_PADDING * 2;
        float trilhoTopo = painelBase + painelAltura - PAINEL_PADDING;

        float total = ranking.size();
        float alcaAltura = trilhoAltura * LINHAS_VISIVEIS / total;
        float alcaTopo = trilhoTopo - trilhoAltura * primeiraLinha / total;

        desenharBloco(barraX, trilhoTopo - trilhoAltura, 0.25f, trilhoAltura, new Color(1f, 1f, 1f, 0.15f));
        desenharBloco(barraX, alcaTopo - alcaAltura, 0.25f, alcaAltura, new Color(1f, 1f, 1f, 0.7f));
    }
}