package br.edu.tello.excecao;

/**
 * Não houve confirmação do drone. O comando pode ter sido perdido ou
 * executado sem que a resposta chegasse, por isso não deve ser repetido
 * automaticamente.
 */
public class FalhaComunicacaoException extends DroneException {

    public FalhaComunicacaoException(String comando) {
        super("Comando '" + comando + "' não confirmado pelo drone.");
    }

    public FalhaComunicacaoException(String comando, Throwable causa) {
        super("Comando '" + comando + "' não confirmado pelo drone.", causa);
    }
}
