package br.edu.tello;

import br.edu.tello.acao.AcaoDeVoo;
import br.edu.tello.drone.Drone;
import br.edu.tello.drone.DroneSimulado;
import br.edu.tello.drone.DroneTello;
import br.edu.tello.drone.TipoFalha;
import br.edu.tello.missao.Missao;
import br.edu.tello.missao.Registro;
import br.edu.tello.missao.RelatorioMissao;
import br.edu.tello.missao.ResultadoMissao;
import br.edu.tello.ui.Console;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Ponto de entrada: coleta os dados, confirma o plano e dispara a missão. */
public class Main {

    public static void main(String[] args) {
        Console console = new Console();
        System.out.println("=== Missão de inspeção - Drone Tello ===");
        System.out.println("1 - Simulado");
        System.out.println("2 - Tello real");
        boolean real = console.lerInteiro("Modo: ", 1, 2) == 2;

        // Todas as entradas acontecem antes da decolagem.
        // A escolha do tipo de drone acontece uma única vez, aqui.
        DroneSimulado simulado = null;
        Drone drone;
        int limiteCm = 500;
        if (real) {
            if (!console.confirmar("O voo será em área livre e sob supervisão?")) {
                System.out.println("Valide o percurso no simulador e prepare a área antes.");
                return;
            }
            drone = criarReal(console);
            limiteCm = console.lerInteiro("Maior lado permitido no espaço (20 a 500 cm): ", 20, 500);
        } else {
            simulado = criarSimulado(console);
            drone = simulado;
        }

        Missao missao = criarMissao(console, limiteCm);
        mostrarPlano(missao);

        if (!console.confirmar("Confirmar a decolagem?")) {
            System.out.println("Missão cancelada. O drone não decolou.");
            return;
        }

        RelatorioMissao relatorio = new RelatorioMissao();
        ResultadoMissao resultado;
        try {
            resultado = missao.executar(drone, relatorio);
        } finally {
            drone.desconectar();
        }

        mostrarRelatorio(relatorio);
        System.out.println("Resultado: " + resultado);
        if (simulado != null) {
            System.out.println("Posição final: x=" + simulado.getX() + ", y=" + simulado.getY()
                    + ", orientação=" + simulado.getOrientacao() + " graus");
            System.out.println("Em voo: " + (simulado.isEmVoo() ? "sim" : "não"));
        }
        salvar(relatorio);
    }

    private static Drone criarReal(Console console) {
        System.out.println("Conecte o computador ao Wi-Fi do Tello antes de continuar.");
        while (true) {
            String ip = console.lerTexto("Endereço do drone", DroneTello.IP_PADRAO);
            try {
                return new DroneTello(ip);
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private static DroneSimulado criarSimulado(Console console) {
        DroneSimulado drone = new DroneSimulado(
                console.lerInteiro("Bateria simulada (0 a 100): ", 0, 100));

        System.out.println("Falha no 2º avanço: 0 - Nenhuma | 1 - Sem resposta | 2 - Erro");
        int opcao = console.lerInteiro("Falha: ", 0, 2);
        if (opcao == 1) {
            drone.programarFalhaNoAvanco(2, TipoFalha.SEM_RESPOSTA);
        } else if (opcao == 2) {
            drone.programarFalhaNoAvanco(2, TipoFalha.ERRO);
        }
        return drone;
    }

    private static Missao criarMissao(Console console, int limiteCm) {
        while (true) {
            int comprimento = console.lerMedida("Comprimento (cm): ");
            int largura = console.lerMedida("Largura (cm): ");
            try {
                return new Missao(comprimento, largura, limiteCm);
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private static void mostrarPlano(Missao missao) {
        System.out.println("\n--- Plano de voo ---");
        List<AcaoDeVoo> acoes = missao.getAcoes();
        for (int i = 0; i < acoes.size(); i++) {
            System.out.println((i + 1) + ". " + acoes.get(i));
        }
        System.out.println("Distância total: " + missao.getDistanciaPlanejadaCm() + " cm\n");
    }

    private static void mostrarRelatorio(RelatorioMissao relatorio) {
        System.out.println("\n--- Execução ---");
        for (Registro r : relatorio.getRegistros()) {
            System.out.println(r.status() + " | " + r.acao() + " | " + r.parametro()
                    + " | " + r.detalhe());
        }
    }

    private static void salvar(RelatorioMissao relatorio) {
        try {
            System.out.println("Relatório salvo em: "
                    + relatorio.salvar(Path.of("relatorios")).toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Não foi possível salvar o relatório: " + e.getMessage());
        }
    }
}
