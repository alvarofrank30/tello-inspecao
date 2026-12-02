package br.edu.tello;

import br.edu.tello.ui.PainelPrincipal;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Ponto de entrada da interface gráfica. O modo console continua em Main. */
public class MainGui {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // segue com o visual padrão do Swing
            }
            JFrame janela = new JFrame("Missão de inspeção - Drone Tello");
            janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            janela.setContentPane(new PainelPrincipal());
            janela.setSize(1120, 720);
            janela.setMinimumSize(new java.awt.Dimension(900, 600));
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }
}
