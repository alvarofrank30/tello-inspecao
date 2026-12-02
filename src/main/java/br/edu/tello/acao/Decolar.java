package br.edu.tello.acao;

import br.edu.tello.drone.Drone;
import br.edu.tello.excecao.DroneException;

public class Decolar extends AcaoDeVoo {

    @Override
    public void executar(Drone drone) throws DroneException {
        drone.decolar();
    }

    @Override
    public String getNome() {
        return "Decolar";
    }
}
