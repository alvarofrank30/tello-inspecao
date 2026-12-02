package br.edu.tello.missao;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Acumula o histórico da missão e o grava em CSV. */
public class RelatorioMissao {

    private static final DateTimeFormatter HORARIO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss.SSS");
    private static final DateTimeFormatter NOME_ARQUIVO =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private final List<Registro> registros = new ArrayList<>();
    private Consumer<Registro> ouvinte = r -> { };

    public void registrar(String acao, String parametro, StatusRegistro status, String detalhe) {
        Registro registro = new Registro(LocalDateTime.now(), acao, parametro, status, detalhe);
        registros.add(registro);
        ouvinte.accept(registro);
    }

    /** Recebe cada registro assim que ele é criado (usado pela interface gráfica). */
    public void setOuvinte(Consumer<Registro> ouvinte) {
        this.ouvinte = ouvinte == null ? r -> { } : ouvinte;
    }

    /** @return cópia somente para leitura do histórico */
    public List<Registro> getRegistros() {
        return List.copyOf(registros);
    }

    /** @return caminho do arquivo criado dentro do diretório informado */
    public Path salvar(Path diretorio) throws IOException {
        Files.createDirectories(diretorio);
        Path arquivo = diretorio.resolve(
                "missao-" + LocalDateTime.now().format(NOME_ARQUIVO) + ".csv");

        try (BufferedWriter saida = Files.newBufferedWriter(arquivo, StandardCharsets.UTF_8)) {
            saida.write('﻿'); // faz o Excel reconhecer os acentos
            saida.write("horario;acao;parametro;resultado;detalhe");
            saida.newLine();
            for (Registro r : registros) {
                saida.write(String.join(";",
                        campo(r.horario().format(HORARIO)),
                        campo(r.acao()),
                        campo(r.parametro()),
                        campo(r.status().name()),
                        campo(r.detalhe())));
                saida.newLine();
            }
        }
        return arquivo;
    }

    private static String campo(String valor) {
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }
}
