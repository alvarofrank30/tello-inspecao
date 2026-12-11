package br.edu.tello.excecao;

public class ComandoRejeitadoException extends DroneException {

    public ComandoRejeitadoException(String comando, String resposta) {
        super("Comando '" + comando + "' rejeitado. Resposta: " + resposta);
    }
}
