package br.edu.tello.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/** Desenha o retângulo planejado e, no simulador, o trajeto do drone. */
public class PainelPercurso extends JPanel {

    private static final int MARGEM = 46;

    private int comprimento;
    private int largura;
    private boolean acompanhando;
    private long posX;
    private long posY;
    private final List<Point2D.Double> trilha = new ArrayList<>();

    public PainelPercurso() {
        setPreferredSize(new Dimension(480, 300));
        setBackground(new Color(250, 250, 250));
    }

    public void definirRetangulo(int comprimentoCm, int larguraCm) {
        this.comprimento = comprimentoCm;
        this.largura = larguraCm;
        this.acompanhando = false;
        trilha.clear();
        repaint();
    }

    public void limpar() {
        definirRetangulo(0, 0);
    }

    /** Começa a acompanhar a posição do drone a partir da origem. */
    public void iniciarAcompanhamento(boolean posicaoConhecida) {
        trilha.clear();
        acompanhando = posicaoConhecida;
        posX = 0;
        posY = 0;
        if (posicaoConhecida) {
            trilha.add(new Point2D.Double(0, 0));
        }
        repaint();
    }

    public void atualizarPosicao(long x, long y) {
        if (!acompanhando || (x == posX && y == posY)) {
            return;
        }
        posX = x;
        posY = y;
        trilha.add(new Point2D.Double(x, y));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (comprimento <= 0 || largura <= 0) {
            g2.setColor(Color.GRAY);
            g2.drawString("Clique em \"Planejar missão\" para ver o percurso.", MARGEM, getHeight() / 2);
            g2.dispose();
            return;
        }

        double escala = Math.min((getWidth() - 2.0 * MARGEM) / largura,
                (getHeight() - 2.0 * MARGEM) / comprimento);
        double largTela = largura * escala;
        double altTela = comprimento * escala;
        double x0 = (getWidth() - largTela) / 2;
        double y0 = (getHeight() + altTela) / 2;

        // Retângulo planejado. Origem embaixo à esquerda; o drone sobe e depois vai para a direita.
        g2.setColor(new Color(150, 150, 150));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                new float[]{6f, 6f}, 0f));
        g2.drawRect((int) x0, (int) (y0 - altTela), (int) largTela, (int) altTela);

        g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(90, 90, 90));
        g2.drawString(largura + " cm", (int) (x0 + largTela / 2 - 18), (int) (y0 + 18));
        g2.drawString(comprimento + " cm", (int) (x0 - MARGEM + 4), (int) (y0 - altTela / 2));
        g2.setColor(new Color(46, 125, 50));
        g2.fillOval((int) x0 - 5, (int) y0 - 5, 10, 10);
        g2.drawString("origem", (int) x0 + 8, (int) y0 + 16);

        if (trilha.size() > 1) {
            g2.setColor(new Color(25, 118, 210));
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 1; i < trilha.size(); i++) {
                Point2D.Double a = trilha.get(i - 1);
                Point2D.Double b = trilha.get(i);
                g2.drawLine((int) (x0 + a.x * escala), (int) (y0 - a.y * escala),
                        (int) (x0 + b.x * escala), (int) (y0 - b.y * escala));
            }
        }

        if (acompanhando) {
            int px = (int) (x0 + posX * escala);
            int py = (int) (y0 - posY * escala);
            g2.setColor(new Color(239, 108, 0));
            g2.fillOval(px - 8, py - 8, 16, 16);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(px - 8, py - 8, 16, 16);
        }
        g2.dispose();
    }
}
