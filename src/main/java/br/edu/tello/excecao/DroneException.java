package br.edu.tello.excecao;

/** Base de todas as falhas que podem ocorrer ao operar um drone. */
public abstract class DroneException extends Exception {

    protected DroneException(String mensagem) {
        super(mensagem);
    }

    protected DroneException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
