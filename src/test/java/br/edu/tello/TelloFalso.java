package br.edu.tello;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.nio.charset.StandardCharsets;

/**
 * Servidor UDP que imita o Tello, para testar o DroneTello sem o drone.
 * Uso: TelloFalso [bateria] [numero do avanço sem resposta, 0 = nenhum] [porta]
 */
public class TelloFalso {

    public static void main(String[] args) throws Exception {
        int bateria = args.length > 0 ? Integer.parseInt(args[0]) : 80;
        int avancoMudo = args.length > 1 ? Integer.parseInt(args[1]) : 0;
        int porta = args.length > 2 ? Integer.parseInt(args[2]) : 8889;

        int avancos = 0;
        try (DatagramSocket socket = new DatagramSocket(porta)) {
            System.out.println("Tello falso na porta " + porta + " (bateria " + bateria
                    + "%, avanço mudo: " + avancoMudo + "). Ctrl+C para encerrar.");
            byte[] buffer = new byte[1024];
            while (true) {
                DatagramPacket pacote = new DatagramPacket(buffer, buffer.length);
                socket.receive(pacote);
                String comando = new String(pacote.getData(), 0, pacote.getLength(),
                        StandardCharsets.UTF_8).trim();
                String resposta;
                if (comando.equals("battery?")) {
                    resposta = String.valueOf(bateria);
                } else if (comando.startsWith("forward")) {
                    avancos++;
                    if (avancos == avancoMudo) {
                        System.out.println("<- " + comando + "   (sem resposta)");
                        continue;
                    }
                    Thread.sleep(300);
                    resposta = "ok";
                } else {
                    resposta = "ok";
                }
                System.out.println("<- " + comando + "   -> " + resposta);
                byte[] dados = resposta.getBytes(StandardCharsets.UTF_8);
                socket.send(new DatagramPacket(dados, dados.length,
                        pacote.getAddress(), pacote.getPort()));
            }
        }
    }
}
