package br.edu.tello.drone;

import br.edu.tello.excecao.ComandoRejeitadoException;
import br.edu.tello.excecao.DroneException;
import br.edu.tello.excecao.FalhaComunicacaoException;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;

/** Tello real: traduz as operações em comandos de texto do SDK enviados por UDP. */
public class DroneTello implements Drone {

    public static final String IP_PADRAO = "192.168.10.1";
    public static final int PORTA_PADRAO = 8889;
    public static final int TIMEOUT_CURTO_MS = 5_000;
    public static final int TIMEOUT_MOVIMENTO_MS = 15_000;

    private final InetAddress endereco;
    private final int porta;
    private final int timeoutCurtoMs;
    private final int timeoutMovimentoMs;
    private DatagramSocket socket;

    public DroneTello(String ip) {
        this(ip, PORTA_PADRAO, TIMEOUT_CURTO_MS, TIMEOUT_MOVIMENTO_MS);
    }

    public DroneTello(String ip, int porta, int timeoutCurtoMs, int timeoutMovimentoMs) {
        try {
            this.endereco = InetAddress.getByName(ip);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("Endereço do drone inválido: " + ip);
        }
        this.porta = porta;
        this.timeoutCurtoMs = timeoutCurtoMs;
        this.timeoutMovimentoMs = timeoutMovimentoMs;
    }

    @Override
    public void conectar() throws DroneException {
        if (socket == null) {
            try {
                socket = new DatagramSocket();
            } catch (SocketException e) {
                throw new FalhaComunicacaoException("command", e);
            }
        }
        confirmarOk("command", timeoutCurtoMs);
    }

    @Override
    public int consultarBateria() throws DroneException {
        String resposta = enviar("battery?", timeoutCurtoMs);
        try {
            int bateria = Integer.parseInt(resposta);
            if (bateria < 0 || bateria > 100) {
                throw new NumberFormatException();
            }
            return bateria;
        } catch (NumberFormatException e) {
            throw new ComandoRejeitadoException("battery?", resposta);
        }
    }

    @Override
    public void decolar() throws DroneException {
        confirmarOk("takeoff", timeoutMovimentoMs);
    }

    @Override
    public void avancar(int cm) throws DroneException {
        confirmarOk("forward " + cm, timeoutMovimentoMs);
    }

    @Override
    public void girarDireita(int graus) throws DroneException {
        confirmarOk("cw " + graus, timeoutMovimentoMs);
    }

    @Override
    public void pousar() throws DroneException {
        confirmarOk("land", timeoutMovimentoMs);
    }

    @Override
    public void desconectar() {
        if (socket != null) {
            socket.close();
            socket = null;
        }
    }

    private void confirmarOk(String comando, int timeoutMs) throws DroneException {
        String resposta = enviar(comando, timeoutMs);
        if (!resposta.equalsIgnoreCase("ok")) {
            throw new ComandoRejeitadoException(comando, resposta);
        }
    }

    /** Envia o comando e espera a resposta; nunca reenvia por conta própria. */
    private String enviar(String comando, int timeoutMs) throws DroneException {
        if (socket == null) {
            throw new ComandoRejeitadoException(comando, "drone não conectado");
        }
        try {
            descartarRespostasAntigas();
            byte[] dados = comando.getBytes(StandardCharsets.UTF_8);
            socket.send(new DatagramPacket(dados, dados.length, endereco, porta));
            return aguardarResposta(timeoutMs);
        } catch (SocketTimeoutException e) {
            throw new FalhaComunicacaoException(comando);
        } catch (IOException e) {
            throw new FalhaComunicacaoException(comando, e);
        }
    }

    private String aguardarResposta(int timeoutMs) throws IOException {
        byte[] buffer = new byte[1024];
        long limite = System.currentTimeMillis() + timeoutMs;
        while (true) {
            long restante = limite - System.currentTimeMillis();
            if (restante <= 0) {
                throw new SocketTimeoutException();
            }
            socket.setSoTimeout((int) restante);
            DatagramPacket pacote = new DatagramPacket(buffer, buffer.length);
            socket.receive(pacote);
            if (pacote.getAddress().equals(endereco)) {
                return new String(pacote.getData(), 0, pacote.getLength(),
                        StandardCharsets.UTF_8).trim();
            }
        }
    }

    /** Evita confundir uma resposta atrasada de um comando anterior com a do próximo. */
    private void descartarRespostasAntigas() throws IOException {
        byte[] buffer = new byte[1024];
        socket.setSoTimeout(1);
        try {
            while (true) {
                socket.receive(new DatagramPacket(buffer, buffer.length));
            }
        } catch (SocketTimeoutException e) {
            // buffer vazio
        }
    }
}
