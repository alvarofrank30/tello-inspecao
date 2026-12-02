package br.edu.tello.drone;

/** Falhas que o simulador consegue reproduzir. */
public enum TipoFalha {
    /** O drone não responde: não se sabe se o movimento aconteceu. */
    SEM_RESPOSTA,
    /** O drone responde "error": o movimento não é executado. */
    ERRO
}
