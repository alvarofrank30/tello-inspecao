package br.edu.tello.excecao;

/** O drone respondeu, mas com erro ou com uma resposta inesperada. */
public class ComandoRejeitadoException extends DroneException {

    public ComandoRejeitadoException(String comando, String resposta) {
        super("Comando '" + comando + "' rejeitado. Resposta: " + resposta);
    }
}
