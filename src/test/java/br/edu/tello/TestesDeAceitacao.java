package br.edu.tello;

import br.edu.tello.drone.DroneSimulado;
import br.edu.tello.drone.TipoFalha;
import br.edu.tello.missao.Missao;
import br.edu.tello.missao.Registro;
import br.edu.tello.missao.RelatorioMissao;
import br.edu.tello.missao.ResultadoMissao;
import br.edu.tello.missao.StatusRegistro;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Executa os quatro cenários de aceitação no simulador e grava um relatório de
 * cada um em relatorios-exemplo/. Execute a partir da pasta do projeto.
 */
public class TestesDeAceitacao {

    private static final Path SAIDA = Path.of("relatorios-exemplo");
    private static int falhas = 0;

    public static void main(String[] args) throws IOException {
        missaoValida();
        distanciaInvalida();
        limiteDeBateria();
        falhaDuranteOVoo();

        System.out.println();
        System.out.println(falhas == 0 ? "TODOS OS CENÁRIOS PASSARAM"
                : falhas + " verificação(ões) falharam");
        System.exit(falhas == 0 ? 0 : 1);
    }

    private static void missaoValida() throws IOException {
        System.out.println("Cenário 1: missão válida (80%, 100 x 60)");
        DroneSimulado drone = new DroneSimulado(80);
        Missao missao = new Missao(100, 60);
        RelatorioMissao relatorio = new RelatorioMissao();

        ResultadoMissao resultado = missao.executar(drone, relatorio);

        verificar("percurso de 320 cm planejado", missao.getDistanciaPlanejadaCm() == 320);
        verificar("missão concluída", resultado == ResultadoMissao.CONCLUIDA);
        verificar("voltou à posição inicial", drone.getX() == 0 && drone.getY() == 0);
        verificar("voltou à orientação inicial", drone.getOrientacao() == 0);
        verificar("terminou no solo", !drone.isEmVoo());
        guardar(relatorio, "cenario1-missao-valida.csv");
    }

    private static void distanciaInvalida() {
        System.out.println("Cenário 2: distância inválida (lado de 10 cm)");
        verificar("comprimento de 10 cm é recusado e identificado",
                recusaCom(10, 60, "comprimento"));
        verificar("largura de 10 cm é recusada e identificada",
                recusaCom(100, 10, "largura"));
    }

    private static void limiteDeBateria() throws IOException {
        System.out.println("Cenário 3: limite de bateria");
        DroneSimulado drone29 = new DroneSimulado(29);
        RelatorioMissao rel29 = new RelatorioMissao();
        ResultadoMissao r29 = new Missao(100, 60).executar(drone29, rel29);

        verificar("29%: missão recusada", r29 == ResultadoMissao.RECUSADA);
        verificar("29%: motivo no relatório", rel29.getRegistros().stream().anyMatch(
                r -> r.status() == StatusRegistro.RECUSADA && r.detalhe().contains("29%")));
        verificar("29%: o drone não decolou", rel29.getRegistros().stream()
                .noneMatch(r -> r.acao().equals("Decolar")) && !drone29.isEmVoo());
        guardar(rel29, "cenario3a-bateria-29.csv");

        DroneSimulado drone30 = new DroneSimulado(30);
        RelatorioMissao rel30 = new RelatorioMissao();
        ResultadoMissao r30 = new Missao(100, 60).executar(drone30, rel30);

        verificar("30%: missão concluída", r30 == ResultadoMissao.CONCLUIDA);
        guardar(rel30, "cenario3b-bateria-30.csv");
    }

    private static void falhaDuranteOVoo() throws IOException {
        System.out.println("Cenário 4: segundo avanço sem resposta");
        DroneSimulado drone = new DroneSimulado(80);
        drone.programarFalhaNoAvanco(2, TipoFalha.SEM_RESPOSTA);
        RelatorioMissao relatorio = new RelatorioMissao();

        ResultadoMissao resultado = new Missao(100, 60).executar(drone, relatorio);

        long avancosRegistrados = relatorio.getRegistros().stream()
                .filter(r -> r.acao().equals("Avancar")).count();
        verificar("missão interrompida", resultado == ResultadoMissao.INTERROMPIDA);
        verificar("avanço registrado como não confirmado", relatorio.getRegistros().stream()
                .anyMatch(r -> r.acao().equals("Avancar")
                        && r.status() == StatusRegistro.NAO_CONFIRMADA));
        verificar("o avanço não foi repetido (2 registros de avanço)", avancosRegistrados == 2);
        verificar("pouso de segurança confirmado", relatorio.getRegistros().stream()
                .anyMatch(r -> r.acao().equals("PousoDeSeguranca")
                        && r.status() == StatusRegistro.SUCESSO));
        verificar("terminou no solo", !drone.isEmVoo());
        guardar(relatorio, "cenario4-falha-no-voo.csv");
    }

    private static boolean recusaCom(int comprimento, int largura, String medida) {
        try {
            new Missao(comprimento, largura);
            return false;
        } catch (IllegalArgumentException e) {
            return e.getMessage().contains("'" + medida + "'");
        }
    }

    private static void guardar(RelatorioMissao relatorio, String nome) throws IOException {
        Path gerado = relatorio.salvar(SAIDA);
        Files.move(gerado, SAIDA.resolve(nome), StandardCopyOption.REPLACE_EXISTING);
    }

    private static void verificar(String descricao, boolean ok) {
        System.out.println("  [" + (ok ? "OK" : "FALHOU") + "] " + descricao);
        if (!ok) {
            falhas++;
        }
    }
}
