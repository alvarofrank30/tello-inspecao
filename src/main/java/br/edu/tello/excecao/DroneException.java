package br.edu.tello.excecao;

public abstract class DroneException extends Exception {

    protected DroneException(String mensagem) {
        super(mensagem);
    }

    protected DroneException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
