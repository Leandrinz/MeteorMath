package com.badlogic.drop.service;

import com.badlogic.drop.banco.CriadorTabelas;
import com.badlogic.drop.usuario.Usuario;
import com.badlogic.drop.usuario.UsuarioDAO;

import java.util.List;

public class RankingService {

    /** Os 20 melhores jogadores. Lança BancoException se o banco estiver fora do ar. */
    public static List<Usuario> buscarTop20() {
        CriadorTabelas.garantirTabelas();
        return new UsuarioDAO().listarTop(20);
    }
}