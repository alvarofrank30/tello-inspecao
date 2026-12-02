package br.edu.tello.missao;

import br.edu.tello.acao.AcaoDeVoo;
import br.edu.tello.acao.Avancar;
import br.edu.tello.acao.Decolar;
import br.edu.tello.acao.GirarDireita;
import br.edu.tello.acao.Pousar;
import br.edu.tello.drone.Drone;
import br.edu.tello.excecao.DroneException;
import br.edu.tello.excecao.FalhaComunicacaoException;

import java.util.ArrayList;
import java.util.List;

/** Conhece o percurso retangular e controla a sua execução. */
public class Missao {

    public static final int BATERIA_MINIMA = 30;

    private final List<AcaoDeVoo> acoes = new ArrayList<>();

    public Missao(int comprimentoCm, int larguraCm) {
        this(comprimentoCm, larguraCm, Avancar.MAXIMO);
    }

    /**
     * @param limiteCm maior lado permitido no espaço de voo
     * @throws IllegalArgumentException se alguma medida for inválida
     */
    public Missao(int comprimentoCm, int larguraCm, int limiteCm) {
        if (limiteCm < Avancar.MINIMO || limiteCm > Avancar.MAXIMO) {
            throw new IllegalArgumentException("O limite do espaço deve estar entre "
                    + Avancar.MINIMO + " e " + Avancar.MAXIMO + " cm.");
        }
        validarLado("comprimento", comprimentoCm, limiteCm);
        validarLado("largura", larguraCm, limiteCm);

        acoes.add(new Decolar());
        for (int metade = 0; metade < 2; metade++) {
            acoes.add(new Avancar(comprimentoCm));
            acoes.add(new GirarDireita(90));
            acoes.add(new Avancar(larguraCm));
            acoes.add(new GirarDireita(90));
        }
        acoes.add(new Pousar());
    }

    /** @return as ações na ordem de execução, somente para leitura */
    public List<AcaoDeVoo> getAcoes() {
        return List.copyOf(acoes);
    }

    public int getDistanciaPlanejadaCm() {
        return acoes.stream().mapToInt(AcaoDeVoo::getDistanciaCm).sum();
    }

    public ResultadoMissao executar(Drone drone, RelatorioMissao relatorio) {
        if (!preparar(drone, relatorio)) {
            return ResultadoMissao.RECUSADA;
        }

        int distanciaConfirmada = 0;
        for (AcaoDeVoo acao : acoes) {
            try {
                acao.executar(drone);
                distanciaConfirmada += acao.getDistanciaCm();
                relatorio.registrar(acao.getNome(), acao.getParametro(),
                        StatusRegistro.SUCESSO, "Confirmada");
            } catch (FalhaComunicacaoException e) {
                return interromper(drone, relatorio, acao, StatusRegistro.NAO_CONFIRMADA,
                        e, distanciaConfirmada);
            } catch (DroneException e) {
                return interromper(drone, relatorio, acao, StatusRegistro.REJEITADA,
                        e, distanciaConfirmada);
            }
        }
        encerrar(relatorio, ResultadoMissao.CONCLUIDA, distanciaConfirmada);
        return ResultadoMissao.CONCLUIDA;
    }

    private boolean preparar(Drone drone, RelatorioMissao relatorio) {
        String etapa = "Conectar";
        try {
            drone.conectar();
            relatorio.registrar(etapa, "-", StatusRegistro.SUCESSO, "Confirmada");

            etapa = "ConsultarBateria";
            int bateria = drone.consultarBateria();
            relatorio.registrar(etapa, "-", StatusRegistro.SUCESSO, "Bateria: " + bateria + "%");

            if (bateria < BATERIA_MINIMA) {
                relatorio.registrar("Missao", "-", StatusRegistro.RECUSADA,
                        "Bateria de " + bateria + "% abaixo do mínimo de " + BATERIA_MINIMA + "%");
                return false;
            }
            return true;
        } catch (FalhaComunicacaoException e) {
            return recusar(relatorio, etapa, StatusRegistro.NAO_CONFIRMADA, e);
        } catch (DroneException e) {
            return recusar(relatorio, etapa, StatusRegistro.REJEITADA, e);
        }
    }

    private boolean recusar(RelatorioMissao relatorio, String etapa,
                            StatusRegistro status, DroneException e) {
        relatorio.registrar(etapa, "-", status, e.getMessage());
        relatorio.registrar("Missao", "-", StatusRegistro.RECUSADA,
                "Falha na preparação; o drone não decolou");
        return false;
    }

    /** Registra a falha e tenta pousar, sem repetir a ação que falhou. */
    private ResultadoMissao interromper(Drone drone, RelatorioMissao relatorio, AcaoDeVoo acao,
                                        StatusRegistro status, DroneException e, int distancia) {
        relatorio.registrar(acao.getNome(), acao.getParametro(), status, e.getMessage());
        pousarPorSeguranca(drone, relatorio);
        encerrar(relatorio, ResultadoMissao.INTERROMPIDA, distancia);
        return ResultadoMissao.INTERROMPIDA;
    }

    private void pousarPorSeguranca(Drone drone, RelatorioMissao relatorio) {
        try {
            drone.pousar();
            relatorio.registrar("PousoDeSeguranca", "-", StatusRegistro.SUCESSO, "Pouso confirmado");
        } catch (FalhaComunicacaoException e) {
            relatorio.registrar("PousoDeSeguranca", "-",
                    StatusRegistro.NAO_CONFIRMADA, e.getMessage());
        } catch (DroneException e) {
            relatorio.registrar("PousoDeSeguranca", "-",
                    StatusRegistro.REJEITADA, e.getMessage());
        }
    }

    private void encerrar(RelatorioMissao relatorio, ResultadoMissao resultado, int distancia) {
        StatusRegistro status = resultado == ResultadoMissao.CONCLUIDA
                ? StatusRegistro.SUCESSO : StatusRegistro.INTERROMPIDA;
        relatorio.registrar("Missao", "-", status,
                "Distância confirmada: " + distancia + " de "
                        + getDistanciaPlanejadaCm() + " cm");
    }

    private static void validarLado(String nome, int valor, int limite) {
        if (valor < Avancar.MINIMO || valor > limite) {
            throw new IllegalArgumentException("Corrija a medida '" + nome + "': " + valor
                    + " cm está fora do intervalo de " + Avancar.MINIMO + " a " + limite + " cm.");
        }
    }
}
