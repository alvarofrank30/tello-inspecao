package br.edu.tello.acao;

import br.edu.tello.drone.Drone;
import br.edu.tello.excecao.DroneException;

public class Avancar extends AcaoDeVoo {

    /** Limites aceitos pelo SDK do Tello. */
    public static final int MINIMO = 20;
    public static final int MAXIMO = 500;

    private final int distanciaCm;

    public Avancar(int distanciaCm) {
        if (distanciaCm < MINIMO || distanciaCm > MAXIMO) {
            throw new IllegalArgumentException(
                    "Avancar: valor " + distanciaCm + " fora do intervalo de "
                            + MINIMO + " a " + MAXIMO + " cm.");
        }
        this.distanciaCm = distanciaCm;
    }

    @Override
    public void executar(Drone drone) throws DroneException {
        drone.avancar(distanciaCm);
    }

    @Override
    public int getDistanciaCm() {
        return distanciaCm;
    }

    @Override
    public String getNome() {
        return "Avancar";
    }

    @Override
    public String getParametro() {
        return distanciaCm + " cm";
    }
}
