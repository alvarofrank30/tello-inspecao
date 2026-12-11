package br.edu.tello.drone;

import br.edu.tello.excecao.DroneException;

public interface Drone {

    void conectar() throws DroneException;

    int consultarBateria() throws DroneException;

    void decolar() throws DroneException;

    void avancar(int cm) throws DroneException;

    void girarDireita(int graus) throws DroneException;

    void pousar() throws DroneException;

    default void desconectar() {
    }
}
