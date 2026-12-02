package br.edu.tello.acao;

import br.edu.tello.drone.Drone;
import br.edu.tello.excecao.DroneException;

/** Uma etapa do percurso. Cada subclasse sabe como se executar. */
public abstract class AcaoDeVoo {

    public abstract void executar(Drone drone) throws DroneException;

    /** Nome da ação, usado no plano e no relatório. */
    public abstract String getNome();

    /** Parâmetro da ação; "-" quando não houver. */
    public String getParametro() {
        return "-";
    }

    /** Distância horizontal planejada, em cm; zero para ações sem deslocamento. */
    public int getDistanciaCm() {
        return 0;
    }

    @Override
    public String toString() {
        return "-".equals(getParametro()) ? getNome() : getNome() + " " + getParametro();
    }
}
