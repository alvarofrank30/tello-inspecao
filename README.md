# Missão de inspeção com drone Tello

Atividade prática final de Programação Orientada a Objetos.
Aplicação Java 17 que conduz um drone Tello em torno de uma área retangular, no modo
**simulado** ou com o **Tello real**, e grava um relatório da missão em CSV.

**Dupla:** Álvaro Frank de Lima e José Edinelson Leite de Souza

## Estrutura

```text
src/main/java/br/edu/tello
├── Main.java            versão console: escolhe o modo, coleta dados, confirma e executa
├── MainGui.java         versão com interface gráfica (Swing)
├── drone/               Drone (interface), DroneSimulado, DroneTello, TipoFalha
├── acao/                AcaoDeVoo (abstrata), Decolar, Avancar, GirarDireita, Pousar
├── missao/              Missao, RelatorioMissao, Registro, StatusRegistro, ResultadoMissao
├── excecao/             DroneException, ComandoRejeitadoException, FalhaComunicacaoException
└── ui/                  Console (teclado), PainelPrincipal (janela), PainelPercurso (desenho)
src/test/java/br/edu/tello
├── TestesDeAceitacao.java   verifica os 4 cenários do enunciado no simulador
└── TelloFalso.java          servidor UDP que imita o Tello
relatorios-exemplo/          relatório de cada cenário
```

## Requisitos

- JDK 17 ou superior
- Maven (opcional; o projeto também roda pela IDE)

## Como executar

### IntelliJ IDEA

1. `File > Open` e escolha a pasta do projeto (a que contém o `pom.xml`)
2. Abra `Main.java` e clique na seta verde ao lado de `main`
3. Responda no console, apertando Enter após cada resposta

### Linha de comando

```bash
mvn compile
java -cp target/classes br.edu.tello.Main
```

Sem Maven:

```bash
javac -encoding UTF-8 -d out $(find src/main -name '*.java')
java -cp out br.edu.tello.Main
```

## Interface gráfica

Execute a classe **`MainGui`** (na IDE, seta verde ao lado do `main`).

1. Escolha o modo (**Simulado** ou **Tello real**) e configure o drone
2. Informe comprimento e largura e clique em **Planejar missão**: o plano de voo aparece
   na aba "Plano de voo" e o retângulo é desenhado. Medida inválida mostra um aviso
   dizendo qual precisa ser corrigida
3. Clique em **Iniciar missão** e confirme a decolagem
4. A aba "Execução e relatório" mostra cada ação em tempo real (verde: sucesso, vermelho:
   recusada/rejeitada, laranja: não confirmada/interrompida) e, no simulador, o desenho
   acompanha a posição do drone. Ao final, o CSV é gravado em `relatorios/`

A janela usa as mesmas classes do modo console (`Missao`, `Drone`, `RelatorioMissao`). A missão roda
em segundo plano (`SwingWorker`) para a tela não travar, e o relatório avisa a janela de cada
registro por um ouvinte (`RelatorioMissao.setOuvinte`). No simulador, cada comando leva 0,4 s
(`DroneSimulado.setAtrasoMs`) para dar para acompanhar o voo.

> Se a janela for fechada durante um voo real, o programa termina sem pousar o drone. O Tello
> pousa sozinho após 15 s sem comandos.

![Interface em execução](docs/img/gui-falha.png)

## Modo simulado (console)


Na classe `Main` (console), escolha o modo `1` e informe a bateria simulada, a falha desejada e as medidas.
O programa mostra o plano de voo e só executa após a confirmação.

| Cenário | Bateria | Falha | Medidas | Resultado esperado |
|---|---|---|---|---|
| Missão válida | 80 | 0 | 100 e 60 | `CONCLUIDA`, 320 cm |
| Distância inválida | 80 | 0 | 10 e 60 | Aponta `comprimento` e pede novamente |
| Bateria 29% | 29 | 0 | 100 e 60 | `RECUSADA` |
| Bateria 30% | 30 | 0 | 100 e 60 | `CONCLUIDA` |
| Falha no voo | 80 | 1 | 100 e 60 | `INTERROMPIDA`, com pouso |

Para rodar os quatro cenários automaticamente (execute na pasta do projeto):

```bash
java -cp out br.edu.tello.TestesDeAceitacao
```

(compile antes com `javac -encoding UTF-8 -d out $(find src -name '*.java')`; na IDE, rode a classe
`TestesDeAceitacao`). Os relatórios são gravados em `relatorios-exemplo/`.

## Modo real (Tello)

> Faça o voo em área livre, sob supervisão, **depois de validar o percurso no simulador**.

1. Ligue o Tello e conecte o computador à rede Wi-Fi do drone (`TELLO-XXXXXX`)
2. Execute o `Main` (ou a `MainGui`) e escolha o modo real
3. Confirme que a área está livre e supervisionada
4. Aperte Enter no endereço para usar `192.168.10.1` (porta `8889`)
5. Informe o maior lado permitido no espaço, definido pelo professor
6. Informe as medidas, confira o plano e confirme a decolagem

Todas as entradas acontecem antes da decolagem, pois o Tello pousa sozinho após 15 s sem comandos.

### Testar o modo real sem o drone

1. Execute `TelloFalso` (argumentos opcionais: bateria, número do avanço sem resposta, porta)
2. Em outra execução, rode o `Main`, modo `2`, endereço `127.0.0.1`

## Decisões de projeto

- **Polimorfismo:** `Missao` guarda uma `List<AcaoDeVoo>` e chama `acao.executar(drone)`; não há
  `if`, `switch` ou `instanceof` para descobrir classes.
- **Troca de modo:** a escolha entre `DroneSimulado` e `DroneTello` acontece uma única vez, no `Main`.
- **Encapsulamento:** as ações validam seus parâmetros na construção e são imutáveis; `Missao` e
  `RelatorioMissao` devolvem cópias somente leitura das listas.
- **Falta de resposta:** `FalhaComunicacaoException` indica que o comando pode ter sido perdido ou
  executado sem confirmação. A missão **não repete** o comando: interrompe, tenta pousar e registra
  o resultado.
- **Resposta `error`:** `ComandoRejeitadoException`; o comando certamente não foi executado.

## Limitações

- O SDK usa UDP: uma resposta atrasada pode ser confundida com a do comando seguinte. O programa
  descarta respostas antigas antes de cada envio, o que reduz o risco, mas não o elimina.
- Se o Wi-Fi cair durante o voo, o programa apenas registra a falha e tenta pousar.
- O simulador assume, no caso de falta de resposta, que o movimento foi executado.
- O modo real não foi testado com o drone físico neste repositório de apoio; foi testado contra o
  `TelloFalso`. _(Atualizem esta linha após o teste com o drone.)_

## Relatório

Cada missão gera `relatorios/missao-AAAAMMDD-HHMMSS-mmm.csv` (separador `;`, UTF-8) com horário,
ação, parâmetro, resultado (`SUCESSO`, `RECUSADA`, `REJEITADA`, `NAO_CONFIRMADA`, `INTERROMPIDA`) e
detalhe.
