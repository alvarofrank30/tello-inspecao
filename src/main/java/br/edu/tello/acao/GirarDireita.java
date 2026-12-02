package br.edu.tello.acao;

import br.edu.tello.drone.Drone;
import br.edu.tello.excecao.DroneException;

public class GirarDireita extends AcaoDeVoo {

    /** Limites aceitos pelo SDK do Tello. */
    public static final int MINIMO = 1;
    public static final int MAXIMO = 360;

    private final int angulo;

    public GirarDireita(int angulo) {
        if (angulo < MINIMO || angulo > MAXIMO) {
            throw new IllegalArgumentException(
                    "GirarDireita: valor " + angulo + " fora do intervalo de "
                            + MINIMO + " a " + MAXIMO + " graus.");
        }
        this.angulo = angulo;
    }

    @Override
    public void executar(Drone drone) throws DroneException {
        drone.girarDireita(angulo);
    }

    @Override
    public String getNome() {
        return "GirarDireita";
    }

    @Override
    public String getParametro() {
        return angulo + " graus";
    }
}
