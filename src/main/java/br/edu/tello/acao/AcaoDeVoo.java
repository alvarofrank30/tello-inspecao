package br.edu.tello.acao;

import br.edu.tello.drone.Drone;
import br.edu.tello.excecao.DroneException;

public abstract class AcaoDeVoo {

    public abstract void executar(Drone drone) throws DroneException;

    public abstract String getNome();

    public String getParametro() {
        return "-";
    }

    public int getDistanciaCm() {
        return 0;
    }

    @Override
    public String toString() {
        return "-".equals(getParametro()) ? getNome() : getNome() + " " + getParametro();
    }
}
