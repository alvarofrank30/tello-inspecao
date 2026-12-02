package br.edu.tello.missao;

import java.time.LocalDateTime;

/** Uma linha imutável do histórico da missão. */
public record Registro(LocalDateTime horario, String acao, String parametro,
                       StatusRegistro status, String detalhe) {
}
