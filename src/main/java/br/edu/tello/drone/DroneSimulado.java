package br.edu.tello.drone;

import br.edu.tello.excecao.ComandoRejeitadoException;
import br.edu.tello.excecao.DroneException;
import br.edu.tello.excecao.FalhaComunicacaoException;

/** Drone de mentira: guarda o próprio estado e não usa a rede. */
public class DroneSimulado implements Drone {

    private final int bateria;
    private boolean conectado;
    private volatile boolean emVoo;
    private volatile double x;
    private volatile double y;
    private volatile int orientacao;
    private int atrasoMs;
    private int avancosSolicitados;
    private int avancoComFalha;
    private TipoFalha tipoFalha;

    public DroneSimulado(int bateria) {
        if (bateria < 0 || bateria > 100) {
            throw new IllegalArgumentException("A bateria deve estar entre 0 e 100.");
        }
        this.bateria = bateria;
    }

    /** Tempo simulado de cada comando; útil para acompanhar o voo na interface gráfica. */
    public void setAtrasoMs(int atrasoMs) {
        this.atrasoMs = Math.max(0, atrasoMs);
    }

    /** Faz o n-ésimo avanço (começando em 1) falhar. */
    public void programarFalhaNoAvanco(int numero, TipoFalha tipo) {
        if (numero < 1 || tipo == null) {
            throw new IllegalArgumentException("Informe um avanço a partir de 1 e o tipo de falha.");
        }
        this.avancoComFalha = numero;
        this.tipoFalha = tipo;
    }

    @Override
    public void conectar() {
        conectado = true;
    }

    @Override
    public int consultarBateria() throws DroneException {
        exigirConexao("battery?");
        return bateria;
    }

    @Override
    public void decolar() throws DroneException {
        exigirConexao("takeoff");
        if (emVoo) {
            throw new ComandoRejeitadoException("takeoff", "error (drone já está em voo)");
        }
        simularTempoDeVoo();
        emVoo = true;
    }

    @Override
    public void avancar(int cm) throws DroneException {
        String comando = "forward " + cm;
        exigirVoo(comando);
        avancosSolicitados++;
        boolean falhar = avancosSolicitados == avancoComFalha;

        if (falhar && tipoFalha == TipoFalha.ERRO) {
            throw new ComandoRejeitadoException(comando, "error");
        }

        simularTempoDeVoo();
        double radianos = Math.toRadians(orientacao);
        x += cm * Math.sin(radianos);
        y += cm * Math.cos(radianos);

        // Pior caso: o drone se moveu, mas a confirmação se perdeu.
        if (falhar) {
            throw new FalhaComunicacaoException(comando);
        }
    }

    @Override
    public void girarDireita(int graus) throws DroneException {
        exigirVoo("cw " + graus);
        simularTempoDeVoo();
        orientacao = (orientacao + graus) % 360;
    }

    @Override
    public void pousar() throws DroneException {
        exigirVoo("land");
        simularTempoDeVoo();
        emVoo = false;
    }

    public boolean isEmVoo() {
        return emVoo;
    }

    /** Deslocamento lateral em relação à partida, em cm. */
    public long getX() {
        return Math.round(x);
    }

    /** Deslocamento frontal em relação à partida, em cm. */
    public long getY() {
        return Math.round(y);
    }

    /** Graus no sentido horário em relação à orientação inicial. */
    public int getOrientacao() {
        return orientacao;
    }

    private void simularTempoDeVoo() {
        if (atrasoMs > 0) {
            try {
                Thread.sleep(atrasoMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void exigirConexao(String comando) throws ComandoRejeitadoException {
        if (!conectado) {
            throw new ComandoRejeitadoException(comando, "error (drone não conectado)");
        }
    }

    private void exigirVoo(String comando) throws ComandoRejeitadoException {
        exigirConexao(comando);
        if (!emVoo) {
            throw new ComandoRejeitadoException(comando, "error (drone está no solo)");
        }
    }
}
