package br.edu.tello.missao;

/** Resultado de cada linha do relatório. */
public enum StatusRegistro {
    SUCESSO,
    /** A missão não pôde começar. */
    RECUSADA,
    /** O drone respondeu com erro ou resposta inesperada. */
    REJEITADA,
    /** O drone não confirmou o comando. */
    NAO_CONFIRMADA,
    /** A missão começou, mas não chegou ao fim. */
    INTERROMPIDA
}
