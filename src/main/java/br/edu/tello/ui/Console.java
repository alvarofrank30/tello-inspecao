package br.edu.tello.ui;

import java.util.Scanner;

/** Leitura validada do teclado. */
public class Console {

    private final Scanner scanner = new Scanner(System.in);

    public int lerInteiro(String pergunta, int minimo, int maximo) {
        while (true) {
            String texto = ler(pergunta);
            try {
                int valor = Integer.parseInt(texto);
                if (valor >= minimo && valor <= maximo) {
                    return valor;
                }
            } catch (NumberFormatException e) {
                // cai na mensagem abaixo
            }
            System.out.println("Digite um número inteiro de " + minimo + " a " + maximo + ".");
        }
    }

    /** Lê um número inteiro sem restringir a faixa; quem valida é a regra de negócio. */
    public int lerMedida(String pergunta) {
        return lerInteiro(pergunta, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    /** @return o texto digitado, ou o valor padrão se o usuário só apertar Enter */
    public String lerTexto(String pergunta, String padrao) {
        String texto = ler(pergunta + " [" + padrao + "]: ");
        return texto.isEmpty() ? padrao : texto;
    }

    public boolean confirmar(String pergunta) {
        while (true) {
            String texto = ler(pergunta + " (s/n): ");
            if (texto.equalsIgnoreCase("s")) {
                return true;
            }
            if (texto.equalsIgnoreCase("n")) {
                return false;
            }
            System.out.println("Responda com s ou n.");
        }
    }

    private String ler(String pergunta) {
        System.out.print(pergunta);
        return scanner.nextLine().trim();
    }
}
