package br.edu.tello.acao;

import br.edu.tello.drone.Drone;
import br.edu.tello.excecao.DroneException;

public class Pousar extends AcaoDeVoo {

    @Override
    public void executar(Drone drone) throws DroneException {
        drone.pousar();
    }

    @Override
    public String getNome() {
        return "Pousar";
    }
}
