# Roteiro do vídeo (5 a 8 minutos)

Cada integrante fala uma parte. Deixem a IDE aberta e o projeto já compilado.

## 1. Abertura (30 s)
- Nomes, disciplina e o objetivo: conduzir um Tello em um retângulo, simulado ou real.

## 2. Modelagem (1 min 30 s)
Mostrem a estrutura de pastas e respondam as três perguntas do enunciado:
- **Quem conhece o percurso?** `Missao`, com a `List<AcaoDeVoo>`.
- **Quem sabe executar cada movimento?** `Decolar`, `Avancar`, `GirarDireita`, `Pousar`.
- **Quem conversa com o drone?** `DroneSimulado` e `DroneTello`, via interface `Drone`.

## 3. Conceitos de POO no código (1 min 30 s)
- Encapsulamento: atributos `private final` e validação no construtor (`Avancar`).
- Herança e polimorfismo: `AcaoDeVoo`; abra `Missao.executar` e mostre `acao.executar(drone)`.
- Interface: `Drone`.
- Composição e coleções: `Missao` tem uma lista de ações; `RelatorioMissao` tem uma lista de registros.
- Exceções: as duas classes, e a diferença entre "recusou" e "não respondeu".

## 4. Demonstração no simulador (2 min)
Rodem o `Main` no modo `1`:
1. Medida de 10 cm: mostra qual medida corrigir e que não decola.
2. Bateria 29: recusada, com o motivo.
3. Bateria 30 e 100 x 60: concluída, 320 cm, posição final `0, 0, 0°`.
4. Falha no 2º avanço: interrompe, não repete, pouso confirmado. Abram o CSV.

Opcional: rodem `TestesDeAceitacao` e mostrem os `[OK]`.

## 4b. Interface gráfica (1 min)
Rodem a `MainGui`: planejem 100 x 60, mostrem o plano, iniciem e deixem o desenho acompanhar o
voo. Repitam com a falha no 2º avanço e mostrem a aba de execução com as cores. Expliquem que a
janela reutiliza `Missao` e que a execução roda em `SwingWorker`.

## 5. Integração com o SDK (1 min)
Abram `DroneTello` e mostrem a tabela de comandos (`command`, `battery?`, `takeoff`,
`forward`, `cw`, `land`), o `DatagramSocket`, a espera pela resposta e o tratamento de
`ok`/`error`/silêncio. Mostrem o **Tello Virtual** (`tello_virtual`) recebendo os comandos e se movendo, ou o voo real.
No Tello Virtual, programem "Executa, mas não responde" no 2º forward e mostrem o cenário de falha pelo UDP.

## 6. Limitações e encerramento (30 s)
- Resposta UDP atrasada; Wi-Fi caindo; simulador assume que o movimento ocorreu.
- Agradecimento.
