# Refinar: a corda, a soma e o limite (28/12/2026)

Parte 1 de Refinar. Uma corda diz uma direção. Encolhida de metade em metade, ela diz para onde o caminho vai em um ponto. Não existe uma peça chamada derivada: quem joga a monta com as duas.

## Escrever

1. **O caminho** é um círculo em volta da Âncora, ou um polígono sem símbolos em volta dela. O tamanho não importa.
2. **A corda** é uma linha com as duas pontas nesse caminho.
3. **O símbolo *Corda*** vai no canto *para onde* de um triângulo que empurra.
4. **As pontas da linha** levam *Vão*, *Refinar* ou os dois.

| Pontas | O que diz |
| --- | --- |
| *Refinar* em uma | Uma direção para todos: a do caminho na outra ponta |
| *Vão* em uma | Cada um parte do seu lugar no caminho e segue uma corda daquele tamanho. Em um círculo, todos vão um pouco para dentro |
| *Vão* em uma e *Refinar* na outra | Cada um segue o caminho a partir do seu lugar: todos giram |
| Nenhuma | Nada se lê: a Âncora pede um dos dois símbolos |

- **O lugar de cada um** é onde a linha da Âncora até ele encontra o caminho. Não é preciso estar em cima dele.
- **O sentido** é o mais curto, do começo ao fim. Em meia volta exata, é o do relógio.
- **O polígono da corda não é moldura.** As outras figuras vazias continuam a girar a direção.
- **Se um círculo e um polígono servem,** vale o círculo.
- **Um lado do polígono também é uma corda** dele, com os dois símbolos nas pontas.
- **Uma corda por desenho.**

## O limite

- O fim da corda vai até o começo de metade em metade, até 8 vezes (`Refining.MOST_CUTS`).
- A direção tem de mudar menos de 1 grau em dois cortes seguidos.
- A conta é feita dos dois lados do ponto. Se eles discordam, não há limite: ali o caminho tem um canto.
- É uma estimativa, e não uma prova.

**Em um canto,** a corda do desenho é recusada, e a Âncora diz por quê. Com *Vão*, só quem está no canto, ou bem no meio, fica sem direção. Se for assim com todos, a magia falha e nada se paga.

## Somar fatias (parte 2)

A mesma peça serve para outra conta. Uma linha com uma leitura do lugar vira fatias, e *Refinar* as deixa finas. Não existe uma peça chamada integral.

1. **O símbolo *Soma*** vai no canto de um número: *quanto*, *nível* ou *por quanto tempo*.
2. **Uma linha** em volta da Âncora diz quais blocos contam. Ela não precisa tocar em nada.
3. **As pontas dela** levam uma leitura do lugar (*Calor*, *Ordem*, *Claridade*, *Noite* ou *Chuva*) e *Refinar*.

- **Cada fatia** vale a leitura do meio dela vezes a sua largura. As primeiras têm no máximo 1 bloco. Elas se dividem ao meio até a soma mudar no máximo 2 em dois cortes seguidos.
- **Cada 8 da soma valem 1 ponto,** com arredondamento, até 8 pontos. Assim, uma linha de 8 blocos em um lugar todo igual diz o mesmo que uma leitura sozinha. Uma linha maior soma mais.
- **O bloco debaixo do giz conta.** Um chão de magma tem calor 6; o ar comum, 4.
- **Soma 0:** nada acontece e nada se paga.
- **O preço segue a soma do momento,** como em uma leitura sozinha. A Âncora mostra o comprimento, a soma e os pontos.
- **Uma linha destas por desenho.** A janela do giz oferece uma, de um quarto ao outro, e não muda o lugar de uma que já existe.
- **O símbolo é o mesmo das listas.** Lá se chamava *Os dois juntos*; agora é *Soma* nos dois lugares.

## Preço e limites

A corda custa o mesmo que qualquer empurrão da mesma força, refinada ou não. Ela soma com os outros empurrões nas mesmas criaturas, e o limite é um só.

## Onde funciona

No círculo, na janela do giz (que oferece um quarto de volta no círculo de fora, nos dois sentidos), em uma Cifra, na Folha dobrada e no talismã, quando a figura cabe neles. Uma corda não se abre como Vão de uma Cifra: só se troca por outra direção.

## As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na paleta do giz, na lição *Corda e limite* e em duas páginas do manual |
| 2. Tradição, e para quê | Construtores, pelo limite, e Medidores, pela corda. Juntar criaturas em volta, fazer uma esteira no chão, girar monstros longe de uma casa |
| 3. Como quebra | Um traço ou um símbolo apagado. A Âncora diz qual falta |
| 4. O que o lugar muda | Nada além do que muda em qualquer círculo |
| 5. O que a acorda | O mesmo de um círculo: mão, passo, redstone, rede ou outra magia |
| 6. Quem paga sem ninguém | A oferta no chão ou a Cisterna |
| 7. O que diz para fora | O comparador e a tela do ritual, como qualquer círculo |
| 8. O que a limita | 8 cortes, 8 pontos por soma, 8 criaturas e o limite do empurrão |
| 9. O que se edita por KubeJS ou datapack | O preço da runa `push_entities_along_plan` e o limite `push_creatures`, em `ranges.json`. Os 8 cortes ficam fechados: são custo do servidor |

## Para onde uma leitura cresce (29/12/2026)

A corda também mede o lugar. Com *Corda* em *para onde* e uma linha com *Ordem* no começo e *Refinar* no fim, a resposta é a direção em que a Ordem mais cresce ali.

- O olhar compara os dois lados, norte e sul, leste e oeste, à distância que a linha diz. Depois encolhe de metade em metade, até 8 vezes, até a direção mudar menos de 1 grau.
- Em um nó, em um fundo e onde tudo é igual, a resposta é nada: o círculo não age, nada é gasto, e a Âncora diz isso.
- Só *Ordem* cresce aos poucos. *Calor* e as outras mudam em saltos, e a Âncora recusa.
- A mesma linha pode responder também uma *Soma*.
- Um olhar largo demais para o que está carregado não diz nada, e o próximo é a metade dele.
- Classes: `PlaceRead.climb`, `Phrase.climb` e `Chord.toward`, sem Minecraft; `errand/Senses.climb`. Testes: `ClimbTest` e `FallGameTests.aPushFindsANode`. Capturas: grupo `order`.

## O que ficou de fora

- Somar ao longo de um círculo, de uma área ou de um caminho com altura: só uma linha reta no chão.
- Somar algo que não seja uma leitura do lugar.
- Caminho com altura, e caminho desenhado à mão livre.
- A corda em um Estado ou em uma Linha: só o triângulo pergunta *para onde*.

## Classes

- `drawing/Refining`: o limite de qualquer função de um passo. `drawing/Chord`: a corda e o caminho. Os dois sem Minecraft.
- `drawing/CircleReading`: acha a corda. `Phrase.Answer.Along`: a resposta do canto.
- `program/CircleProgram` e `ProgramExecutor.pushEntitiesAlongPlan`: a magia.
- `drawing/PlaceRead`: a linha e a soma, sem Minecraft. `errand/Senses.sum`: o que cada fatia lê. `program/CipherValues`: a soma vira pontos quando a magia age.
- Testes: `ChordTest`, `ChordGameTests`, `PlaceReadTest` e `PlaceReadingGameTests`. Capturas: grupos `chords`, `sums` e `manual/circles`.
