package br.edu.tello.drone;

import br.edu.tello.excecao.DroneException;

/**
 * Contrato comum ao drone simulado e ao Tello real.
 * Cada operação só retorna normalmente quando o drone a confirma.
 */
public interface Drone {

    void conectar() throws DroneException;

    /** @return carga atual, de 0 a 100 */
    int consultarBateria() throws DroneException;

    void decolar() throws DroneException;

    void avancar(int cm) throws DroneException;

    void girarDireita(int graus) throws DroneException;

    void pousar() throws DroneException;

    /** Libera recursos de comunicação. Não faz nada por padrão. */
    default void desconectar() {
    }
}
