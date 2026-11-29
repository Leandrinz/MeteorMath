package com.badlogic.drop.service;

import com.badlogic.drop.usuario.Usuario;

import java.util.ArrayList;
import java.util.List;

public class RankingService {

    /**
     * Retorna os melhores jogadores (até 20).
     * TODO (banco): substituir por uma consulta ordenada por pontos (desc) com limite de 20.
     */
    public static List<Usuario> buscarTop20() {
        List<Usuario> lista = new ArrayList<>();

        // Para testar a tela de ranking antes do banco, descomente:
        // for (int i = 1; i <= 25; i++) lista.add(new Usuario("jogador" + i, i * 10));

        return lista;
    }
}