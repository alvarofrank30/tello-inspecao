package br.edu.tello.missao;

import java.time.LocalDateTime;

public record Registro(LocalDateTime horario, String acao, String parametro,
                       StatusRegistro status, String detalhe) {
}
