package br.edu.tello;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.text.BadLocationException;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.DoubleConsumer;

public class TelloVirtual extends JFrame {

    static final int PORTA_PADRAO = 8889;
    static final long POUSO_AUTOMATICO_MS = 15_000;
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    enum Falha {
        NENHUMA("Nenhuma"),
        PERDE_COMANDO("Perde o comando (não executa, não responde)"),
        SEM_CONFIRMACAO("Executa, mas não responde"),
        ERRO("Responde error (não executa)");

        private final String rotulo;

        Falha(String rotulo) {
            this.rotulo = rotulo;
        }

        @Override
        public String toString() {
            return rotulo;
        }
    }

    private volatile boolean sdkAtivo;
    private volatile boolean emVoo;
    private volatile double x;
    private volatile double y;
    private volatile double altura;
    private volatile double rumo;
    private volatile double percorrido;
    private volatile int bateria;
    private volatile long ultimoComandoMs = System.currentTimeMillis();
    private volatile Falha falha = Falha.NENHUMA;
    private volatile int falhaNoForward = 2;
    private int forwardsDaDecolagem;
    private final List<Point2D.Double> trilha = new CopyOnWriteArrayList<>();

    private final Object trava = new Object();

    private final DatagramSocket socket;
    private final JLabel lbEstado = new JLabel("NO SOLO");
    private final JLabel lbDados = new JLabel(" ");
    private final JTextArea log = new JTextArea();
    private final JSpinner spBateria;
    private final JComboBox<Falha> cbFalha = new JComboBox<>(Falha.values());
    private final JSpinner spForward;
    private final Cena cena = new Cena();

    public TelloVirtual(DatagramSocket socket, int bateriaInicial, Falha falhaInicial, int forwardInicial) {
        super("Tello Virtual - UDP porta " + socket.getLocalPort());
        this.socket = socket;
        this.bateria = bateriaInicial;
        this.falha = falhaInicial;
        this.falhaNoForward = forwardInicial;
        spBateria = new JSpinner(new SpinnerNumberModel(bateriaInicial, 0, 100, 1));
        spForward = new JSpinner(new SpinnerNumberModel(forwardInicial, 1, 50, 1));
        cbFalha.setSelectedItem(falhaInicial);
        reiniciarEstado();

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));
        add(montarCentro(), BorderLayout.CENTER);
        add(montarControles(), BorderLayout.EAST);
        add(montarLog(), BorderLayout.SOUTH);
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setSize(1100, 760);
        setLocation(20, 20);

        cbFalha.addActionListener(e -> falha = (Falha) cbFalha.getSelectedItem());
        spForward.addChangeListener(e -> falhaNoForward = ((Number) spForward.getValue()).intValue());

        new Timer(33, e -> atualizarTela()).start();
    }

    private JPanel montarCentro() {
        lbEstado.setFont(lbEstado.getFont().deriveFont(Font.BOLD, 20f));
        JPanel cabecalho = new JPanel(new GridLayout(2, 1));
        cabecalho.add(lbEstado);
        cabecalho.add(lbDados);
        JPanel centro = new JPanel(new BorderLayout(0, 6));
        centro.add(cabecalho, BorderLayout.NORTH);
        centro.add(cena, BorderLayout.CENTER);
        return centro;
    }

    private JPanel montarControles() {
        JPanel p = new JPanel();
        p.setLayout(new javax.swing.BoxLayout(p, javax.swing.BoxLayout.Y_AXIS));
        p.setPreferredSize(new Dimension(270, 500));
        p.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));

        JLabel titulo = new JLabel("Tello Virtual");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 18f));
        p.add(titulo);
        p.add(javax.swing.Box.createVerticalStrut(8));
        p.add(new JLabel("Bateria ao reiniciar (%)"));
        p.add(spBateria);
        JButton reiniciar = new JButton("Reiniciar drone na origem");
        reiniciar.addActionListener(e -> new Thread(() -> {
            synchronized (trava) {
                reiniciarEstado();
            }
            registrar("--- drone reiniciado na origem ---");
        }).start());
        p.add(javax.swing.Box.createVerticalStrut(6));
        p.add(reiniciar);
        p.add(javax.swing.Box.createVerticalStrut(16));
        p.add(new JLabel("Falha programada"));
        p.add(cbFalha);
        p.add(javax.swing.Box.createVerticalStrut(6));
        p.add(new JLabel("No forward nº (desde a decolagem)"));
        p.add(spForward);
        p.add(javax.swing.Box.createVerticalStrut(16));

        JTextArea ajuda = new JTextArea(
                "Escuta os comandos do SDK por UDP na porta " + socket.getLocalPort() + ".\n\n"
                + "No programa, escolha Tello real e use o endereço 127.0.0.1.\n\n"
                + "Como o Tello real, só responde \"ok\" ao terminar cada movimento e "
                + "pousa sozinho após 15 s sem comandos.\n\n"
                + "A contagem de forward recomeça a cada decolagem.");
        ajuda.setEditable(false);
        ajuda.setOpaque(false);
        ajuda.setLineWrap(true);
        ajuda.setWrapStyleWord(true);
        p.add(ajuda);
        p.add(javax.swing.Box.createVerticalGlue());
        for (java.awt.Component c : p.getComponents()) {
            ((javax.swing.JComponent) c).setAlignmentX(LEFT_ALIGNMENT);
            if (c instanceof JSpinner || c instanceof JComboBox || c instanceof JButton) {
                ((javax.swing.JComponent) c).setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
            }
        }
        return p;
    }

    private JScrollPane montarLog() {
        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane rolagem = new JScrollPane(log);
        rolagem.setPreferredSize(new Dimension(100, 170));
        rolagem.setBorder(BorderFactory.createTitledBorder(
                "Comandos recebidos (<-) e respostas enviadas (->)"));
        return rolagem;
    }

    private void atualizarTela() {
        boolean voando = emVoo;
        lbEstado.setText(voando ? "EM VOO" : "NO SOLO");
        lbEstado.setForeground(voando ? new Color(230, 81, 0) : new Color(90, 90, 90));
        StringBuilder s = new StringBuilder(sdkAtivo ? "SDK ativo" : "SDK inativo (envie \"command\")");
        s.append("  |  posição (").append(Math.round(x)).append(", ").append(Math.round(y)).append(") cm")
                .append("  |  altura ").append(Math.round(altura)).append(" cm")
                .append("  |  rumo ").append(Math.floorMod(Math.round(rumo), 360)).append("°")
                .append("  |  percorrido ").append(Math.round(percorrido)).append(" cm")
                .append("  |  bateria ").append(bateria).append("%");
        if (voando) {
            long restante = POUSO_AUTOMATICO_MS - (System.currentTimeMillis() - ultimoComandoMs);
            s.append("  |  pouso automático em ").append(Math.max(0, (restante + 999) / 1000)).append(" s");
        }
        lbDados.setText(s.toString());
        cena.repaint();
    }

    private void registrar(String linha) {
        String texto = LocalTime.now().format(HORA) + "  " + linha + "\n";
        SwingUtilities.invokeLater(() -> {
            log.append(texto);
            if (log.getLineCount() > 600) {
                try {
                    log.replaceRange("", 0, log.getLineEndOffset(99));
                } catch (BadLocationException e) {
                    log.setText("");
                }
            }
            log.setCaretPosition(log.getDocument().getLength());
        });
    }

    private void servir() {
        byte[] buffer = new byte[1024];
        while (!socket.isClosed()) {
            DatagramPacket pacote = new DatagramPacket(buffer, buffer.length);
            try {
                socket.receive(pacote);
            } catch (IOException e) {
                return;
            }
            String comando = new String(pacote.getData(), 0, pacote.getLength(),
                    StandardCharsets.UTF_8).trim();
            ultimoComandoMs = System.currentTimeMillis();
            registrar("<- " + comando);

            String resposta;
            synchronized (trava) {
                resposta = processar(comando);
            }
            if (resposta == null) {
                registrar("   (sem resposta)");
                continue;
            }
            byte[] dados = resposta.getBytes(StandardCharsets.UTF_8);
            try {
                socket.send(new DatagramPacket(dados, dados.length,
                        pacote.getAddress(), pacote.getPort()));
            } catch (IOException e) {
                registrar("   falha ao responder: " + e.getMessage());
                continue;
            }
            registrar("-> " + resposta);
        }
    }

    private String processar(String comando) {
        String[] partes = comando.split("\\s+");
        String nome = partes[0].toLowerCase();
        if (nome.equals("command")) {
            sdkAtivo = true;
            return "ok";
        }
        if (!sdkAtivo) {
            return "error";
        }
        switch (nome) {
            case "battery?":
                return String.valueOf(bateria);
            case "takeoff":
                if (emVoo) {
                    return "error";
                }
                forwardsDaDecolagem = 0;
                animar(1500, f -> altura = 80 * f);
                emVoo = true;
                return "ok";
            case "land":
                if (!emVoo) {
                    return "error";
                }
                pousar();
                return "ok";
            case "forward":
                return avancar(partes);
            case "cw":
                return girar(partes);
            default:
                return "error";
        }
    }

    private String avancar(String[] partes) {
        Integer cm = numero(partes, 20, 500);
        if (cm == null || !emVoo) {
            return "error";
        }
        forwardsDaDecolagem++;
        Falha programada = falha;
        if (programada != Falha.NENHUMA && forwardsDaDecolagem == falhaNoForward) {
            switch (programada) {
                case PERDE_COMANDO:
                    return null;
                case ERRO:
                    return "error";
                default:
                    mover(cm);
                    return null;
            }
        }
        mover(cm);
        return "ok";
    }

    private String girar(String[] partes) {
        Integer graus = numero(partes, 1, 360);
        if (graus == null || !emVoo) {
            return "error";
        }
        double inicial = rumo;
        animar(graus * 8L, f -> rumo = inicial + graus * f);
        rumo = Math.floorMod(Math.round(rumo), 360);
        return "ok";
    }

    private void mover(int cm) {
        double x0 = x;
        double y0 = y;
        double radianos = Math.toRadians(rumo);
        animar(Math.max(400, cm * 12L), f -> {
            x = x0 + cm * f * Math.sin(radianos);
            y = y0 + cm * f * Math.cos(radianos);
            trilha.add(new Point2D.Double(x, y));
        });
        percorrido += cm;
    }

    private void pousar() {
        double inicial = altura;
        animar(1200, f -> altura = inicial * (1 - f));
        emVoo = false;
    }

    private static Integer numero(String[] partes, int minimo, int maximo) {
        if (partes.length < 2) {
            return null;
        }
        try {
            int valor = Integer.parseInt(partes[1]);
            return valor >= minimo && valor <= maximo ? valor : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static void animar(long duracaoMs, DoubleConsumer passo) {
        long inicio = System.currentTimeMillis();
        double f;
        do {
            f = Math.min(1.0, (System.currentTimeMillis() - inicio) / (double) duracaoMs);
            passo.accept(f);
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        } while (f < 1.0);
    }

    private void vigiarPousoAutomatico() {
        while (true) {
            try {
                Thread.sleep(250);
            } catch (InterruptedException e) {
                return;
            }
            if (emVoo && System.currentTimeMillis() - ultimoComandoMs > POUSO_AUTOMATICO_MS) {
                synchronized (trava) {
                    if (emVoo && System.currentTimeMillis() - ultimoComandoMs > POUSO_AUTOMATICO_MS) {
                        registrar("!! 15 s sem comandos: pouso automático");
                        pousar();
                    }
                }
            }
        }
    }

    private void reiniciarEstado() {
        sdkAtivo = false;
        emVoo = false;
        x = 0;
        y = 0;
        altura = 0;
        rumo = 0;
        percorrido = 0;
        bateria = ((Number) spBateria.getValue()).intValue();
        forwardsDaDecolagem = 0;
        trilha.clear();
        trilha.add(new Point2D.Double(0, 0));
    }

    private class Cena extends JPanel {
        private double escala = 1;
        private double centroX;
        private double centroY;

        Cena() {
            setBackground(new Color(250, 250, 250));
            setBorder(BorderFactory.createLineBorder(new Color(210, 210, 210)));
        }

        private double px(double cmX) {
            return getWidth() / 2.0 + (cmX - centroX) * escala;
        }

        private double py(double cmY) {
            return getHeight() / 2.0 - (cmY - centroY) * escala;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            double minX = Math.min(-150, x);
            double maxX = Math.max(150, x);
            double minY = Math.min(-100, y);
            double maxY = Math.max(150, y);
            for (Point2D.Double p : trilha) {
                minX = Math.min(minX, p.x);
                maxX = Math.max(maxX, p.x);
                minY = Math.min(minY, p.y);
                maxY = Math.max(maxY, p.y);
            }
            double folga = 50;
            escala = Math.min(w / (maxX - minX + 2 * folga), h / (maxY - minY + 2 * folga));
            centroX = (minX + maxX) / 2;
            centroY = (minY + maxY) / 2;

            desenharGrade(g, w, h);
            desenharTrilha(g);
            desenharDrone(g);
            g.dispose();
        }

        private void desenharGrade(Graphics2D g, int w, int h) {
            double visivelX0 = centroX - w / (2 * escala);
            double visivelX1 = centroX + w / (2 * escala);
            double visivelY0 = centroY - h / (2 * escala);
            double visivelY1 = centroY + h / (2 * escala);
            int passo = (visivelX1 - visivelX0) > 600 ? 100 : 50;
            g.setFont(g.getFont().deriveFont(11f));
            for (int cm = (int) Math.floor(visivelX0 / passo) * passo; cm <= visivelX1; cm += passo) {
                g.setColor(cm == 0 ? new Color(170, 170, 170) : new Color(228, 228, 228));
                g.drawLine((int) px(cm), 0, (int) px(cm), h);
                g.setColor(new Color(120, 120, 120));
                g.drawString(String.valueOf(cm), (int) px(cm) + 3, h - 5);
            }
            for (int cm = (int) Math.floor(visivelY0 / passo) * passo; cm <= visivelY1; cm += passo) {
                g.setColor(cm == 0 ? new Color(170, 170, 170) : new Color(228, 228, 228));
                g.drawLine(0, (int) py(cm), w, (int) py(cm));
                g.setColor(new Color(120, 120, 120));
                g.drawString(String.valueOf(cm), 4, (int) py(cm) - 3);
            }
            g.setColor(new Color(46, 125, 50));
            g.fillOval((int) px(0) - 4, (int) py(0) - 4, 8, 8);
            g.drawString("origem", (int) px(0) + 8, (int) py(0) + 16);
            g.setColor(new Color(120, 120, 120));
            g.drawString("↑ frente inicial do drone", 8, 16);
        }

        private void desenharTrilha(Graphics2D g) {
            g.setColor(new Color(25, 118, 210));
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Point2D.Double anterior = null;
            for (Point2D.Double p : trilha) {
                if (anterior != null) {
                    g.drawLine((int) px(anterior.x), (int) py(anterior.y), (int) px(p.x), (int) py(p.y));
                }
                anterior = p;
            }
            g.setStroke(new BasicStroke(1f));
        }

        private void desenharDrone(Graphics2D g) {
            double alt = altura;
            int tam = (int) (34 + alt * 0.3);
            int cx = (int) px(x);
            int cy = (int) py(y);

            int desvio = (int) (alt * 0.12);
            g.setColor(new Color(0, 0, 0, 45));
            g.fillOval(cx - tam / 2 + desvio, cy - tam / 2 + desvio, tam, tam);

            if (emVoo) {
                g.setColor(new Color(239, 108, 0, 60));
                g.fillOval(cx - tam, cy - tam, tam * 2, tam * 2);
            }

            java.awt.geom.AffineTransform original = g.getTransform();
            g.translate(cx, cy);
            g.rotate(Math.toRadians(rumo));
            int braco = (int) (tam * 0.36);
            int raio = (int) (tam * 0.24);
            double giro = emVoo ? (System.currentTimeMillis() / 18.0) % 360 : 45;

            g.setColor(new Color(60, 63, 70));
            g.setStroke(new BasicStroke(3f));
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) {
                    g.drawLine(0, 0, sx * braco, sy * braco);
                }
            }
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) {
                    int rx = sx * braco;
                    int ry = sy * braco;
                    g.setColor(new Color(255, 255, 255, 200));
                    g.fillOval(rx - raio, ry - raio, raio * 2, raio * 2);
                    g.setColor(new Color(239, 108, 0));
                    g.setStroke(new BasicStroke(1.5f));
                    g.drawOval(rx - raio, ry - raio, raio * 2, raio * 2);
                    g.setColor(new Color(90, 90, 90));
                    double a = Math.toRadians(giro + sx * 30);
                    g.drawLine((int) (rx - raio * Math.cos(a)), (int) (ry - raio * Math.sin(a)),
                            (int) (rx + raio * Math.cos(a)), (int) (ry + raio * Math.sin(a)));
                }
            }
            g.setColor(new Color(55, 58, 64));
            g.fillRoundRect(-tam / 8, -tam / 6, tam / 4, tam / 3, 6, 6);
            g.setColor(new Color(211, 47, 47));
            Polygon seta = new Polygon(
                    new int[]{0, -tam / 12, tam / 12},
                    new int[]{-tam / 3, -tam / 6, -tam / 6}, 3);
            g.fillPolygon(seta);
            g.setTransform(original);
        }
    }

    public static void main(String[] args) {
        int porta = args.length > 0 ? Integer.parseInt(args[0]) : PORTA_PADRAO;
        int bateria = args.length > 1 ? Integer.parseInt(args[1]) : 80;
        int tipo = args.length > 2 ? Integer.parseInt(args[2]) : 0;
        int forward = args.length > 3 ? Integer.parseInt(args[3]) : 2;

        DatagramSocket socket;
        try {
            socket = new DatagramSocket(porta);
        } catch (SocketException e) {
            String msg = "Não foi possível abrir a porta UDP " + porta
                    + ".\nHá outro Tello falso ou virtual aberto?";
            System.err.println(msg);
            if (!java.awt.GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(null, msg, "Tello Virtual", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }

        SwingUtilities.invokeLater(() -> {
            try {
                javax.swing.UIManager.setLookAndFeel(
                        javax.swing.UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
            }
            TelloVirtual janela = new TelloVirtual(socket, bateria, Falha.values()[tipo], forward);
            janela.setVisible(true);
            Thread servidor = new Thread(janela::servir, "servidor-udp");
            servidor.setDaemon(true);
            servidor.start();
            Thread vigia = new Thread(janela::vigiarPousoAutomatico, "pouso-automatico");
            vigia.setDaemon(true);
            vigia.start();
        });
    }
}
