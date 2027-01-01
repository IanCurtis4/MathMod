# Mão do construtor

Um item que preenche a guia dourada para onde a pessoa olha, um trecho por uso, com o que ela carrega. Ela poupa o andaime e a contagem. Quem faz a guia, escolhe o bloco e termina a obra continua sendo a pessoa.

## O que é um trecho

| Guia | Um uso preenche | Com o quê |
| --- | --- | --- |
| A régua, de nó a nó | a fileira inteira | *Barra de giz* |
| Uma Planta de peça no ar | uma aresta e os nós das pontas | *Barra de giz* e *Nó de giz*, ou a gema da outra mão |
| O arco ou perfil em pé de uma Âncora, também o que uma Planta deixa | até 16 blocos, os que faltam mais perto do lugar que se olha | o bloco da outra mão |
| A da janela do giz, no chão | uma linha ou um círculo | giz, como o giz faz (`ChalkGuide.trace`) |
| O lado de uma figura grande | o lado | giz branco, como o giz faz (`GreatDrawing.trace`) |

- A régua ou a Folha pode estar na mochila. Nesse caso vale a primeira que mostra algo.
- O trecho que sairia agora brilha em turquesa. Vale o mais perto do olhar; onde dois se encontram, o que tem o meio mais perto dele. Um bloco de pé esconde o que está atrás.
- No chão, a guia sob o ponteiro vem antes do que está no ar.

**Ficam de fora, com aviso no jogo:**

- **Símbolos:** quem escreve é a pessoa.
- **A linha leve** da régua, do compasso e do cordel: ela só marca cruzamentos, e uma reta dessas não tem fim.
- Uma guia vermelha, que não fecharia.

## Como ela preenche

- Só o vazio, como o Torno e o Plotter: mato baixo conta como vazio, água não. Nunca quebra, troca nem apaga. Não põe um bloco sobre o giz de um desenho.
- Até 16 blocos por segundo, a até 32 blocos dos olhos (`builders_hand.*` em `ranges.json`). O ritmo vale por pessoa, e uma pessoa só tem um trecho por vez.
- Cada bloco sai da mochila no momento em que é posto, e a outra mão é a última a gastar.
- **Ela não gasta uma matéria preciosa sem que a pessoa a mostre.** Sem gema na outra mão, só usa *Nó de giz*. Um arco pede o bloco na outra mão.
- Faltou: põe o que dá, e a conversa diz quantos faltam, quantos lugares têm outra coisa, quantos têm alguém dentro e quantos ficaram longe.
- Para quando a pessoa troca de item, quando a guia muda ou some, ou onde ela não pode construir. Nada fica guardado: ao reabrir o mundo, use de novo.
- Em criativo, não gasta nada, e um arco sem bloco escolhido sai de pedra.

O servidor faz toda a conta: o olhar, a guia, o alcance, a permissão, os eventos de proteção e o espaço livre. Não carrega terreno.

Ela nunca funde o arco, usa o prumo, escreve símbolos nem acende.

## Quem pode usar

Quem ergueu **uma obra inteira com um Plotter**: ele pôs pelo menos metade dos blocos desde que leu a Planta, e terminou. Isso dá a epifania *A obra inteira* (`place/plotter`). Parar e recomeçar não atrapalha. Nas mãos de outra pessoa, ela diz o que falta.

Um mundo antigo não guarda quem já terminou uma obra, e por isso basta mais uma. Uma obra que estava no meio conta os blocos do último começo.

A opção do servidor é a de todos os facilitadores, `helpers.helpersWork`: `EARNED`, `NEVER` ou `FREE` (`docs/PLOTTER.md`).

Classes: `item.BuilderHandItem` (o gesto e o chão), `item.BuilderAim` (qual trecho), `item.BuilderJobs` (pôr os blocos), `client.BuilderView` e `knowledge.Helpers`. Testes: `BuilderHandGameTests` e `PlotterGameTests.aWholeWorkTeachesTheHand`. Capturas: grupo `builder`.

## Escolhas nossas

- O nome, provisório. No código, `builders_hand`.
- Um arco vai de 16 em 16 blocos, e não inteiro, para o olhar continuar dizendo onde.
- Metade dos blocos, para que o último bloco de uma obra feita à mão não conte como obra do Plotter.
- A receita: 2 *Barras de giz*, 1 *Nó de giz*, 1 *Prumo* e 1 couro.
- Giz mineral e *Barra mineral* ela não põe: o pó de dentro é escolha da pessoa.

## As perguntas

1. **Onde se vê primeiro:** ao terminar a primeira obra com um Plotter, na lição e no manual.
2. **Que tradição:** proposta, os Construtores, como o Plotter.
3. **Quando quebra:** não quebra nem gasta. Sem a guia, para, e o que foi posto fica.
4. **O lugar:** só o que está carregado, e só onde a pessoa poderia construir.
5. **O que acorda, quem paga:** a mão da pessoa. Cada bloco e cada giz é dela, sem outro preço.
6. **O que diz para fora:** nada. Não é uma máquina, e não funciona em uma.
7. **O que limita:** a guia, 16 blocos por segundo, 32 blocos de distância e a mochila.
8. **Explicado no jogo, número legível, peça que serve a outro ritual:** ela diz cada conta no fim do trecho, e serve a toda guia dourada.
9. **KubeJS:** a receita, `ranges.json` (`builders_hand.blocks_per_second`, `reach` e `arc_blocks`) e a opção do servidor.
