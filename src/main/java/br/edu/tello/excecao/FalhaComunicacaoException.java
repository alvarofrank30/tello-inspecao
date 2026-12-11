package br.edu.tello.excecao;

public class FalhaComunicacaoException extends DroneException {

    public FalhaComunicacaoException(String comando) {
        super("Comando '" + comando + "' não confirmado pelo drone.");
    }

    public FalhaComunicacaoException(String comando, Throwable causa) {
        super("Comando '" + comando + "' não confirmado pelo drone.", causa);
    }
}
