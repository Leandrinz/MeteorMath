package com.badlogic.drop.usuario;

public class Usuario {
    private String username;
    private int pontos;


    public Usuario (String username, int pontos){
        this.username=username;
        this.pontos=pontos;
    }

    public void atualizaPontos(int pontosAtualizado){
        setPontos(pontosAtualizado);
    }

    public String getNome(){
        return username;
    }

    public int getPontos(){
        return pontos;
    }

    private void setPontos(int pontosAtualizado){
        this.pontos = pontosAtualizado;
    }

    public void verUsuario(){
        System.out.println("Usuario: "+ username + "\nPontos: " + pontos);
    }
}
