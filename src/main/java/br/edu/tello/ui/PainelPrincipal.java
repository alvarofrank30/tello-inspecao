package br.edu.tello.ui;

import br.edu.tello.acao.AcaoDeVoo;
import br.edu.tello.drone.Drone;
import br.edu.tello.drone.DroneSimulado;
import br.edu.tello.drone.DroneTello;
import br.edu.tello.drone.TipoFalha;
import br.edu.tello.missao.Missao;
import br.edu.tello.missao.Registro;
import br.edu.tello.missao.RelatorioMissao;
import br.edu.tello.missao.ResultadoMissao;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Tela da missão. Usa as mesmas classes do modo console: a janela só coleta os dados,
 * mostra o plano e dispara Missao.executar em segundo plano.
 */
public class PainelPrincipal extends JPanel {

    static final int ATRASO_SIMULADOR_MS = 400;
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private static final String CARTAO_SIMULADO = "simulado";
    private static final String CARTAO_REAL = "real";

    final JRadioButton rbSimulado = new JRadioButton("Simulado", true);
    final JRadioButton rbReal = new JRadioButton("Tello real");
    final JSpinner spBateria = new JSpinner(new SpinnerNumberModel(80, 0, 100, 1));
    final JComboBox<String> cbFalha = new JComboBox<>(new String[]{
            "Nenhuma", "2º avanço sem resposta", "2º avanço com erro"});
    final JTextField tfIp = new JTextField(DroneTello.IP_PADRAO);
    final JSpinner spLimite = new JSpinner(new SpinnerNumberModel(200, 20, 500, 10));
    final JCheckBox ckArea = new JCheckBox("Área livre e sob supervisão");
    final JSpinner spComprimento = new JSpinner(new SpinnerNumberModel(100, 0, 10_000, 10));
    final JSpinner spLargura = new JSpinner(new SpinnerNumberModel(60, 0, 10_000, 10));
    final JButton btPlanejar = new JButton("Planejar missão");
    final JButton btIniciar = new JButton("Iniciar missão");
    final DefaultTableModel modeloPlano = modelo("#", "Ação", "Parâmetro");
    final DefaultTableModel modeloExecucao =
            modelo("Horário", "Ação", "Parâmetro", "Resultado", "Detalhe");
    final PainelPercurso percurso = new PainelPercurso();
    final JTextArea status = new JTextArea(2, 40);
    volatile boolean executando;

    private final CardLayout cartoes = new CardLayout();
    private final JPanel opcoesModo = new JPanel(cartoes);
    private final List<JComponent> controles = new ArrayList<>();
    private Missao missao;
    private DroneSimulado simulado;
    private Timer temporizador;

    public PainelPrincipal() {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(montarControles(), BorderLayout.WEST);
        add(montarAreaCentral(), BorderLayout.CENTER);

        status.setEditable(false);
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        status.setOpaque(false);
        status.setFont(status.getFont().deriveFont(Font.BOLD));
        status.setBorder(BorderFactory.createEmptyBorder(4, 2, 0, 2));
        status.setText("Informe os dados e clique em \"Planejar missão\".");
        add(status, BorderLayout.SOUTH);

        btIniciar.setEnabled(false);
        btPlanejar.addActionListener(e -> planejar());
        btIniciar.addActionListener(e -> iniciar());
        rbSimulado.addActionListener(e -> trocarModo());
        rbReal.addActionListener(e -> trocarModo());
        spComprimento.addChangeListener(e -> invalidarPlano());
        spLargura.addChangeListener(e -> invalidarPlano());
        spLimite.addChangeListener(e -> invalidarPlano());
    }

    // ---------------------------------------------------------------- montagem

    private JComponent montarControles() {
        JPanel coluna = new JPanel();
        coluna.setLayout(new BoxLayout(coluna, BoxLayout.Y_AXIS));

        ButtonGroup grupo = new ButtonGroup();
        grupo.add(rbSimulado);
        grupo.add(rbReal);
        JPanel modo = caixa("1. Modo");
        JPanel radios = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        radios.add(rbSimulado);
        radios.add(rbReal);
        modo.add(radios);
        coluna.add(modo);

        JPanel sim = new JPanel();
        sim.setLayout(new BoxLayout(sim, BoxLayout.Y_AXIS));
        sim.add(linha("Bateria simulada (%)", spBateria));
        sim.add(linha("Falha", cbFalha));
        JPanel real = new JPanel();
        real.setLayout(new BoxLayout(real, BoxLayout.Y_AXIS));
        real.add(linha("Endereço do drone", tfIp));
        real.add(linha("Maior lado (cm)", spLimite));
        real.add(ckArea);
        opcoesModo.add(sim, CARTAO_SIMULADO);
        opcoesModo.add(real, CARTAO_REAL);
        JPanel opcoes = caixa("2. Drone");
        opcoes.add(opcoesModo);
        coluna.add(opcoes);

        JPanel medidas = caixa("3. Percurso retangular");
        medidas.add(linha("Comprimento (cm)", spComprimento));
        medidas.add(linha("Largura (cm)", spLargura));
        coluna.add(medidas);

        JPanel botoes = new JPanel(new java.awt.GridLayout(2, 1, 0, 6));
        botoes.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        botoes.add(btPlanejar);
        botoes.add(btIniciar);
        coluna.add(botoes);
        for (Component c : coluna.getComponents()) {
            ((JComponent) c).setMaximumSize(
                    new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        }
        coluna.add(Box.createVerticalGlue());

        controles.add(rbSimulado);
        controles.add(rbReal);
        controles.add(spBateria);
        controles.add(cbFalha);
        controles.add(tfIp);
        controles.add(spLimite);
        controles.add(ckArea);
        controles.add(spComprimento);
        controles.add(spLargura);
        controles.add(btPlanejar);

        coluna.setPreferredSize(new Dimension(290, 480));
        return coluna;
    }

    private JComponent montarAreaCentral() {
        JTable tabelaPlano = new JTable(modeloPlano);
        tabelaPlano.getColumnModel().getColumn(0).setMaxWidth(40);
        JTable tabelaExecucao = new JTable(modeloExecucao);
        tabelaExecucao.getColumnModel().getColumn(0).setPreferredWidth(90);
        tabelaExecucao.getColumnModel().getColumn(4).setPreferredWidth(320);
        tabelaExecucao.setDefaultRenderer(Object.class, new RenderizadorStatus());

        JTabbedPane abas = new JTabbedPane();
        abas.addTab("Plano de voo", new JScrollPane(tabelaPlano));
        abas.addTab("Execução e relatório", new JScrollPane(tabelaExecucao));

        JSplitPane divisao = new JSplitPane(JSplitPane.VERTICAL_SPLIT, percurso, abas);
        divisao.setResizeWeight(0.55);
        divisao.setBorder(null);
        return divisao;
    }

    private static JPanel caixa(String titulo) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createTitledBorder(titulo));
        return p;
    }

    private static JPanel linha(String rotulo, JComponent campo) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));
        p.add(new JLabel(rotulo), BorderLayout.WEST);
        p.add(campo, BorderLayout.CENTER);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height + 4));
        return p;
    }

    private static DefaultTableModel modelo(String... colunas) {
        return new DefaultTableModel(colunas, 0) {
            @Override
            public boolean isCellEditable(int linha, int coluna) {
                return false;
            }
        };
    }

    // ------------------------------------------------------------------ ações

    private void trocarModo() {
        cartoes.show(opcoesModo, rbReal.isSelected() ? CARTAO_REAL : CARTAO_SIMULADO);
        invalidarPlano();
    }

    /** Qualquer mudança nos dados exige planejar de novo. */
    private void invalidarPlano() {
        if (executando) {
            return;
        }
        missao = null;
        btIniciar.setEnabled(false);
        modeloPlano.setRowCount(0);
        percurso.limpar();
    }

    void planejar() {
        int limite = rbReal.isSelected() ? valor(spLimite) : 500;
        try {
            missao = new Missao(valor(spComprimento), valor(spLargura), limite);
        } catch (IllegalArgumentException e) {
            invalidarPlano();
            status.setText(e.getMessage());
            mostrarErro(e.getMessage());
            return;
        }

        modeloPlano.setRowCount(0);
        List<AcaoDeVoo> acoes = missao.getAcoes();
        for (int i = 0; i < acoes.size(); i++) {
            AcaoDeVoo acao = acoes.get(i);
            modeloPlano.addRow(new Object[]{i + 1, acao.getNome(), acao.getParametro()});
        }
        percurso.definirRetangulo(valor(spComprimento), valor(spLargura));
        btIniciar.setEnabled(true);
        status.setText("Plano válido: " + acoes.size() + " ações, "
                + missao.getDistanciaPlanejadaCm() + " cm. Confira e clique em \"Iniciar missão\".");
    }

    void iniciar() {
        if (missao == null || executando) {
            return;
        }

        // A escolha entre drone simulado e real acontece uma única vez, aqui.
        Drone drone;
        simulado = null;
        if (rbReal.isSelected()) {
            if (!ckArea.isSelected()) {
                mostrarErro("Confirme que a área está livre e sob supervisão.");
                return;
            }
            try {
                drone = new DroneTello(tfIp.getText().trim());
            } catch (IllegalArgumentException e) {
                mostrarErro(e.getMessage());
                return;
            }
        } else {
            simulado = new DroneSimulado(valor(spBateria));
            int falha = cbFalha.getSelectedIndex();
            if (falha == 1) {
                simulado.programarFalhaNoAvanco(2, TipoFalha.SEM_RESPOSTA);
            } else if (falha == 2) {
                simulado.programarFalhaNoAvanco(2, TipoFalha.ERRO);
            }
            simulado.setAtrasoMs(ATRASO_SIMULADOR_MS);
            drone = simulado;
        }

        if (!confirmarDecolagem()) {
            status.setText("Missão cancelada. O drone não decolou.");
            return;
        }
        executar(drone);
    }

    private void executar(Drone drone) {
        final Missao alvo = missao;
        final RelatorioMissao relatorio = new RelatorioMissao();

        executando = true;
        definirControlesAtivos(false);
        btIniciar.setEnabled(false);
        modeloExecucao.setRowCount(0);
        percurso.iniciarAcompanhamento(simulado != null);
        status.setText("Missão em andamento...");

        temporizador = new Timer(60, e -> {
            if (simulado != null) {
                percurso.atualizarPosicao(simulado.getX(), simulado.getY());
            }
        });
        temporizador.start();

        new SwingWorker<ResultadoMissao, Registro>() {
            @Override
            protected ResultadoMissao doInBackground() {
                relatorio.setOuvinte(this::publish);
                try {
                    return alvo.executar(drone, relatorio);
                } finally {
                    drone.desconectar();
                }
            }

            @Override
            protected void process(List<Registro> registros) {
                registros.forEach(PainelPrincipal.this::adicionarLinha);
            }

            @Override
            protected void done() {
                finalizar(this, relatorio);
            }
        }.execute();
    }

    private void finalizar(SwingWorker<ResultadoMissao, Registro> trabalho,
                           RelatorioMissao relatorio) {
        temporizador.stop();
        StringBuilder texto = new StringBuilder();
        try {
            texto.append("Resultado: ").append(trabalho.get());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            texto.append("Execução interrompida.");
        } catch (ExecutionException e) {
            texto.append("Erro inesperado: ").append(e.getCause());
        }

        if (simulado != null) {
            percurso.atualizarPosicao(simulado.getX(), simulado.getY());
            texto.append(" | Posição final: x=").append(simulado.getX())
                    .append(", y=").append(simulado.getY())
                    .append(", orientação=").append(simulado.getOrientacao()).append("°")
                    .append(" | Em voo: ").append(simulado.isEmVoo() ? "sim" : "não");
        }
        try {
            texto.append(" | Relatório: ")
                    .append(relatorio.salvar(Path.of("relatorios")).toAbsolutePath());
        } catch (IOException e) {
            texto.append(" | Não foi possível salvar o relatório: ").append(e.getMessage());
        }

        status.setText(texto.toString());
        executando = false;
        definirControlesAtivos(true);
        btIniciar.setEnabled(missao != null);
    }

    private void adicionarLinha(Registro r) {
        modeloExecucao.addRow(new Object[]{r.horario().format(HORA), r.acao(), r.parametro(),
                r.status().name(), r.detalhe()});
    }

    private void definirControlesAtivos(boolean ativos) {
        controles.forEach(c -> c.setEnabled(ativos));
    }

    /** Lê o spinner mesmo que o usuário tenha digitado e ainda não saído do campo. */
    private static int valor(JSpinner spinner) {
        try {
            spinner.commitEdit();
        } catch (ParseException e) {
            // mantém o último valor válido
        }
        return ((Number) spinner.getValue()).intValue();
    }

    // Separados para que os testes possam substituir as caixas de diálogo.

    protected boolean confirmarDecolagem() {
        int resposta = JOptionPane.showConfirmDialog(this,
                "O drone vai decolar e percorrer " + missao.getDistanciaPlanejadaCm()
                        + " cm. Confirmar a decolagem?",
                "Confirmar decolagem", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return resposta == JOptionPane.YES_OPTION;
    }

    protected void mostrarErro(String mensagem) {
        JOptionPane.showMessageDialog(this, mensagem, "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    /** Pinta a coluna de resultado e a linha conforme o status do registro. */
    private static class RenderizadorStatus extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tabela, Object valor,
                boolean selecionada, boolean foco, int linha, int coluna) {
            Component c = super.getTableCellRendererComponent(
                    tabela, valor, selecionada, foco, linha, coluna);
            if (!selecionada) {
                String resultado = String.valueOf(tabela.getValueAt(linha, 3));
                c.setForeground(switch (resultado) {
                    case "SUCESSO" -> new Color(46, 125, 50);
                    case "RECUSADA", "REJEITADA" -> new Color(198, 40, 40);
                    default -> new Color(230, 81, 0);
                });
            }
            return c;
        }
    }
}
