# E14: simetria e topologia dos sólidos

## Parte 1: o coro da peça

Uma peça fechada no ar (veja `E12_METAMAGIA.md`) com uma Cifra que age em seus nós faz cada uma agir a partir do próprio nó, todas no mesmo toque da Âncora. As contas são `solid/Symmetry` e `solid/Singing`, sem Minecraft; quem age é `program/ChoirCast`.

- **A força do nó:** uma magia não passa dos pontos do seu nó, os que o prumo diz. É a mesma curvatura da E12. Nó plano ou em sela fica mudo.
- **O coro:** um giro que deixa a peça igual, com as magias junto, troca nós de lugar. Os que ele troca cantam juntos. Não há lista de formas: levar uma face até outra igual já diz para onde vão todas, e as distâncias entre os nós precisam continuar as mesmas, com a folga da grade.
- **O reforço:** 1 mais 0,5 a cada dobra das vozes, até 4 vezes. No cubo, 8 vozes de 2 pontos agem com 5. Uma diferente entre elas deixa coros de 1, 3, 3 e 1.
- **O preço:** o de cada voz sozinha, somado e pago de uma vez na Âncora. O reforço é de graça. Uma voz sem ninguém por perto fica em silêncio e não paga.
- **O que canta:** Cifras de empurrar ou dar um estado a criaturas, sem Vãos. As de defesa ficam para o altar e a Proteção.
- **Só Cifras nos nós.** Um símbolo comum faz dela outra peça. O círculo do chão não age enquanto a peça canta.

### Escolhas, que podem mudar

- O coro só vale em peças fechadas, porque é delas que o nó tira a força.
- O reforço muda a força, e não o tempo nem o alcance.
- Um espelho não conta: só giros.

### As perguntas

1. **Onde se vê primeiro:** no manual, *Coro da peça no ar*, e na mensagem de uma Folha recusada.
2. **Que tradição:** proposta, os Compositores.
3. **Quando quebra:** as Cifras se vão com a peça, como todo símbolo de nó.
4. **O lugar:** cada voz age de onde o nó está.
5. **O que acorda:** o toque, a redstone e a nota de outra Âncora.
6. **Quem paga:** o que houver em volta da Âncora, ou a Cisterna.
7. **O que diz para fora:** a Âncora conta cada coro, o reforço e o preço antes de agir.
8. **O que limita:** 60 nós, 8 pontos por magia e os limites de cada runa.
9. **KubeJS:** `solid_choir` em `ranges.json` e em `rituals/`.

## Parte 2: o furo que segura

Quebrar um pedaço de uma peça a desfaz. Uma peça fechada com furo continua, enquanto o furo ainda a atravessar. A conta é `solid/Wound`.

- **A regra:** as faces junto do que falta se abrem. Do que sobra, com cada abertura pensada como fechada, contam-se os furos: vértices, arestas e faces, como em `Solid.euler`. Se ainda há um, a peça fica. Se a viga foi cortada em toda a volta, não há mais furo, e tudo volta a ser bloco. Não há lista de formas.
- **Mais fraca:** os nós das faces abertas ficam mudos, e só valem os giros que deixam a ferida no lugar. Na moldura de quatro vigas, um pedaço a menos em uma quina deixa 2 vozes das 8, em um coro de 2.
- **Só o coro continua.** Passagem, baixio, mundo e o que muda o círculo de baixo pedem a peça inteira.
- **O que estava em um nó perdido se vai** com ele.
- **Conserto:** giz no lugar vazio e o prumo na Âncora. O prumo também mostra onde falta. Conta como pôr blocos, para as proteções de terreno.

### Escolhas, que podem mudar

- Uma peça ferida não se desfaz com o tempo.
- O conserto custa só o giz.

### As perguntas

As respostas são as da parte 1. **Quando quebra** muda: a peça com furo avisa quantos blocos faltam e segue. Não há número novo para o KubeJS, porque a regra não tem número.

## O que ficou de fora

Da proposta: espelhos e nós opostos, tocar a peça com blocos de nota, força negativa em sela, colar peças, o dual, a planificação, a ronda pelas arestas e o atraso pela superfície.
