# Metamagia (E12)

## Parte 1: a peça no ar

Barras de giz e nós, no ar sobre uma Âncora, viram uma peça só com o prumo. Nesta parte a peça ainda não faz magia: ela é lida, fica de pé e devolve os blocos.

### Como se lê

O leitor (`solid.SolidReading`) não tem lista de formas.

| | Regra |
| --- | --- |
| Nó | um Nó de giz, ou um bloco de gemas: todo `c:storage_blocks/X` com `c:gems/X`, e a etiqueta `mathmod:precious_nodes` |
| Aresta | uma fileira reta e inteira de Barras de giz entre dois nós, de 5 blocos ou mais |
| Face | um contorno plano de arestas, de até 12 cantos, sem outra aresta no meio. Um nó pode sair 0,9 bloco do plano, por causa da grade |
| Parede de dentro | um contorno em que cada aresta já tem as suas duas faces não é face |
| Fechada | cada aresta tem duas faces. Só ela tem dentro, fora e buracos |

De uma peça fechada, `solid.Solid` já diz a dobra de cada aresta, o lugar de cada face, a ordem de leitura, em que ela se apoia, a força de cada nó (o que falta para uma volta inteira, 45° por ponto) e os buracos. A soma das forças é 16 em toda peça sem buraco, e 0 no anel.

### Limites

60 nós, 32 faces, 24 blocos para cada lado da Âncora, 48 para cima e 2048 blocos. Estão em `SolidReading` e `SolidPieces`. São limites de segurança, fechados ao KubeJS.

### Escolhas, que podem mudar

- O jogo lê a forma dos blocos. A proposta da E14 dizia que ele não adivinharia; com nós de um bloco próprio não há o que adivinhar.
- Formar a peça é grátis: o giz já foi gasto nas barras.
- O prumo pega a peça de giz mais perto da Âncora. Um bloco de gemas sozinho não conta.

### As perguntas

1. **Onde se vê primeiro:** no manual, *Peças no ar*. A lição vem com a magia nos nós.
2. **Que tradição:** proposta, a dos Construtores.
3. **Quando quebra:** quebrar uma parte ou a Âncora devolve todos os blocos.
4. **O lugar:** a parte do mundo precisa estar carregada para formar a peça.
5. **O que acorda, quem paga, o que diz para fora:** nada ainda.
6. **O que limita:** os números acima.
7. **KubeJS:** as três receitas e a etiqueta dos nós preciosos.

## Parte 2: símbolos nos nós, e animar

Giz em um nó da peça abre uma janela pequena, e o nó leva um símbolo. A peça então muda uma parte do círculo da Âncora de baixo. O leitor é `solid.Overhead`, sem Minecraft.

### Como se escreve

A ordem não importa: cada nó responde pelo tipo do seu símbolo.

| Peça | Nós | O que diz |
| --- | --- | --- |
| Linha | 2 | a parte e um valor que fica |
| Triângulo | 3 | a parte, um movimento e um tempo |

- **Parte:** Rumo, Alcance, Força ou Quem.
- **Valor:** para o rumo, uma volta de 1/8 a 4/8; para as outras, Quantidade, em oitavos do que está escrito.
- **Movimento:** Onda vai e volta devagar, com os pontos dizendo até onde. Passo pula. Uma volta gira o rumo a cada ciclo. Sem movimento, o rumo dá a volta inteira, e as outras partes fazem a onda.
- **Tempo:** cada ponto é um segundo; sem pontos ou sem o nó, 8.

### O que acontece embaixo

A conta entra no valor que a Âncora lê a cada momento, então qualquer círculo a segue.

| Círculo | Sob uma peça que se move |
| --- | --- |
| Só empurrões, em uma direção e com força fixa | fica aceso até outro toque, e empurra a cada 5 ticks |
| Altar da Correspondência | a área e a força respiram a cada batida |
| Outros | agem uma vez, com os valores do momento do toque |

O empurrão que continua não se soma: leva a criatura até a velocidade escrita. Ele não empurra jogadores nem veículos com jogadores, como a Proteção.

### O preço

Paga-se o círculo escrito, e nunca mais que ele, porque a peça só tira ou gira. Um preço rende 30 s com alguém dentro (`rituals.moved_seconds`, em `prices.json`). Enquanto a peça deixa o círculo menor, o mesmo preço dura mais: gasta-se a parte usada em cada momento, que é a área sob a curva do movimento. É isso que torna uma onda mais barata que um círculo cheio, e quem joga pode usar a conta em qualquer círculo.

### Escolhas, que podem mudar

- O empurrão contínuo só existe sob uma peça que se move. Uma linha, que não se move, não o acende.
- 30 s por preço, 8 s por ciclo e um empurrão a cada 5 ticks são palpites.
- Por enquanto só a linha e o triângulo dizem algo. Peças maiores são lidas, e a Âncora diz que ainda não mudam nada.

### As perguntas

1. **Onde se vê primeiro:** na lição *Peça no ar: o farol*, que também abre pelo prumo, pelo nó e pela barra, e no manual, *Peças no ar*.
2. **Que tradição:** proposta, a dos Construtores, com os Compositores na conta do tempo.
3. **Quando quebra:** o círculo para com a peça. O que já foi pago fica na Âncora.
4. **O lugar:** o tempo é o do mundo, então duas peças iguais giram juntas.
5. **O que acorda:** o toque, a redstone e as outras formas de acordar uma Âncora.
6. **Quem paga:** quem paga o círculo: itens perto, o Resto e a Cisterna.
7. **O que diz para fora:** a Âncora acesa e o comparador, como em um altar.
8. **O que limita:** nunca passa do escrito, não força o terreno a carregar e não guarda histórico.
9. **KubeJS:** o tempo que um preço rende. As outras contas saem do desenho.

## Parte 3: uma magia inteira em um nó, e reagir

Em uma peça plana, um nó responde uma pergunta. Por isso, uma magia inteira ali vale um número, de 0 a 8. Uma magia que age é assunto dos nós de um sólido, na E13. O leitor é `solid.Overhead`; quem mede é `ritual.NodeSense`.

### Os dois jeitos de pôr uma magia no nó

- **Fio de prumo:** o prumo usado no nó, ou o símbolo da janela do giz. O nó diz o número do primeiro desenho que conta bem abaixo dele, a até 16 blocos. A distância não é guardada: ele procura a cada segundo. A Âncora do meio nunca conta para a própria peça.
- **Cifra:** uma Folha com uma Cifra que conta, usada no nó. Ela mede em volta do nó, e a Folha é gasta.

### O que o número responde

| Peça | Escrito | O número diz |
| --- | --- | --- |
| Linha | a parte | o valor, em oitavos |
| Triângulo | a parte e um Tempo | até onde a onda vai |
| Triângulo | a parte, com ou sem um movimento | quantos segundos dura o ciclo; 0 para |
| Quadrado | a parte, uma Quantidade e um Tempo | quanto do escrito vale agora |

O quadrado é o *reagir*. Vale a conta dividida pela Quantidade, no máximo 1, e ele leva o Tempo para ir de nada a tudo. Sem elas, valem 8.

Se o nó não acha um número, a peça não muda nada. O alcance e a força nunca ficam abaixo de 1/8 do escrito.

### A conta precisa alcançar a Âncora

Um desenho que conta com um círculo menor do que a distância até a Âncora da peça não vê quem chega só nela, e a magia fica em 1/8. A tela, a janela do giz e o toque na Âncora avisam. A lição *reagir* conta sem círculo em volta: ela alcança 8 blocos e cobre as duas Âncoras. O ritual inteiro aparece na maquete e na janela: veja o fim de `docs/E10_RITUAL_SCREEN.md`.

### A Proteção sob uma peça

A casca segue o alcance, e o empurrão segue a força. O rumo não diz nada ali. A casca anda no máximo meio bloco por tick, para levar quem está no caminho em vez de pular por cima. O jogo de cada pessoa faz a mesma conta, então a linha no chão anda junto.

Paga-se a casca escrita. Uma menor gasta o tempo pago conforme a sua área: com metade do raio, um quarto.

### Escolhas, que podem mudar

- 16 blocos de fio, uma medida por segundo, meio bloco por tick e o mínimo de 1/8.
- Medir não custa nada, como nos cantos da Proteção.
- Só conta quem está dentro do círculo que conta. Um círculo de contagem fora da casca pequena não é erro, mas ela pode empurrar os hostis dali.
- Um círculo sem moldura não tem alcance escrito, e a Âncora diz isso.

### As perguntas

1. **Onde se vê primeiro:** na lição *Peça no ar: reagir* e no manual, *Peças no ar*.
2. **Que tradição:** proposta, os Compositores, porque uma magia é o valor de outra.
3. **Quando quebra:** sem a peça, vale o que está no chão. A casca volta ao tamanho escrito no mesmo passo.
4. **O lugar:** o que muda é o que está perto do nó ou do desenho abaixo dele.
5. **O que acorda:** nada novo. A peça segue o número enquanto o ritual está aceso.
6. **Quem paga:** quem paga o ritual de baixo.
7. **O que diz para fora:** a Âncora conta o número do nó e a parte que vale agora.
8. **O que limita:** nunca passa do escrito, não mede em cadeia (o desenho de baixo é lido sem a peça dele) e não força o terreno a carregar.
9. **KubeJS:** preços e faixas são os do ritual e da Proteção. O resto sai do desenho.

## Parte 4: reescrever, e os três andares

Um hexágono no ar não muda a magia de baixo. Ele a copia com respostas novas. O leitor é `solid.Rewriting`, sem Minecraft; quem escreve a Folha é `item.CipherSheets.rewrite`.

### Como se escreve

Um nó diz o que muda, e o **nó oposto** diz a resposta. São três diagonais, então cabem três trocas.

| O que muda | Resposta |
| --- | --- |
| Quem | Criaturas ou Hostis |
| Rumo | cima, longe ou norte |
| Alcance | uma Quantidade, em blocos, ou um fio de prumo |
| Força (ou nível) | uma Quantidade, um fio de prumo ou uma Cifra que conta, que entra inteira |
| Tempo | uma Quantidade ou um fio de prumo |

O fio de prumo dá o número daquele momento, que fica escrito. Uma Cifra continua contando depois.

Uma Folha em branco usada na Âncora sai com uma Cifra nova, com nome próprio ("Erguer 2") e o nome de quem a fez. Ela se lê, se ensina e se escreve como qualquer outra. O chão não muda. Se a troca não muda nada, ou se ninguém poderia escrever o resultado, a Folha não é gasta e a mensagem diz por quê.

### Três andares

O fio de prumo lê o desenho de baixo como ele está agora, já com a peça que houver sobre ele. Uma magia, uma sobre ela, e uma sobre essa: no terceiro andar a leitura para. Por isso duas peças que perguntam uma à outra também terminam.

### Escolhas, que podem mudar

- Só estes três rumos, que não precisam de mais nada para valer.
- A troca vale para todas as frases do círculo que fazem aquela pergunta.
- O preço é a Folha.
- A cópia sai em giz branco, sem os Vãos da primeira.
- Quem não conhece a Cifra de uma Âncora também não a copia por aqui.

### As perguntas

1. **Onde se vê primeiro:** na lição *Peça no ar: reescrever* e no manual, *Peças no ar*.
2. **Que tradição:** proposta, os Compositores.
3. **Quando quebra:** nada se perde. A Folha escrita não depende da peça.
4. **O lugar:** só pelo fio de prumo, que lê o que está embaixo.
5. **O que acorda:** a Folha na mão de alguém. Nada acontece sozinho.
6. **Quem paga:** quem traz a Folha.
7. **O que diz para fora:** a Âncora conta as trocas em palavras antes de escrever.
8. **O que limita:** o que cabe em uma Folha, e o que o giz consegue escrever.
9. **KubeJS:** a receita da Folha e os limites das Cifras, que já são dados.

## Parte 5: *Eu mesma*

Com *Eu mesma* em um nó, a magia de baixo não age no espaço todo. Ela age outra vez, menor, na parte que aquele nó mostra, e de novo dentro dela, até sobrar um bloco. O leitor é `solid.Itself`, sem Minecraft.

### A regra

- **A peça inteira vale o alcance da magia.** O que está na ponta esquerda da peça está na ponta esquerda desse espaço. Serve qualquer peça que o prumo leia.
- **Os pontos dizem em quantas partes cortar o lado,** de 2 a 8. Sem pontos são 2. Uma parte nunca passa da metade, e por isso a conta sempre acaba.
- **Uma peça plana não diz nada da terceira direção:** toda altura conta. Um cubo diz as três.
- **Uma Quantidade em um nó livre** para antes, depois de tantas voltas. Outros símbolos não entram na mesma peça.
- **O lado é a maior potência que cabe.** Com cortes iguais em 3 e alcance 16, são 27 blocos. Com cortes diferentes, é o alcance todo, arredondado.
- **O espaço é um cubo,** e não uma bola, ou os cantos sumiriam.

Não existe lista de formas. Quatro cantos e quatro meios com 3 pontos dão o tapete, com 512 blocos em 27 × 27. As 20 pontas e meios de um cubo dão a esponja, com 8.000 em 27 × 27 × 27. Três cantos de um quadrado, sem pontos, dão outra, com 243 em 32 × 32. Nenhuma está escrita no código.

### Onde vale

- **Blocos:** transformar e levar. O primeiro toque já mostra só os blocos da forma.
- **Criaturas:** em um círculo com altar. Só recebe quem está em uma das partes. Um círculo sem altar ignora a peça, e a Âncora avisa.
- Trocar a peça no meio do trabalho faz o trabalho parar, como trocar o desenho.

### A exceção

A regra "uma figura nunca alcança a si mesma" continua valendo, menos aqui, porque a parte encolhe sempre. A proposta punha *Eu mesma* dentro de uma Cifra. Aqui ela fica nos nós da peça, e o círculo de baixo pode ser um desenho comum ou uma Cifra escrita. As voltas de *Eu mesma* não contam como andares.

### O que custa

Uma pergunta por volta para cada bloco, no máximo 7. O preço da magia não muda: transformar e levar já cobram por bloco, e o altar cobra pelo círculo.

### As perguntas

1. **Onde se vê primeiro:** na lição *Peça no ar: Eu mesma* e no manual, *Peças no ar*.
2. **Que tradição:** proposta, os Construtores.
3. **Quando quebra:** sem a peça, a magia volta a valer no espaço todo; um trabalho em andamento para.
4. **O lugar:** nada muda com o lugar.
5. **O que acorda:** a mesma coisa que acorda o círculo.
6. **Quem paga:** quem paga o círculo.
7. **O que diz para fora:** a Âncora conta quantas partes e de que tamanho.
8. **O que limita:** o alcance da magia de baixo e o bloco.
9. **KubeJS:** os alcances e preços de transformar e levar, em `ranges.json` e `prices.json`.

## Parte 6: a curvatura

Em volta de um ponto do chão cabe uma volta inteira. Em volta da ponta de um sólido cabe menos, e o que falta é a força do nó: 1 ponto para cada oitavo de volta. A conta é `Solid.strength`.

- **O prumo em um nó** de uma peça fechada diz os pontos dele. Um nó plano tem zero, e uma sela tem força negativa. Se houver um desenho que conta embaixo, o fio também fica pendurado, como antes.
- **O prumo na Âncora** diz a soma: 16 em uma peça sem furo, e 16 a menos para cada furo que a atravessa.
- **Os furos saem dessa soma,** dividida por 8, e não de contar faces, arestas e nós. É a soma da curvatura do tier 5.
- **Por enquanto é leitura.** Quem gasta esses pontos são as magias que agem nos nós de um sólido, da E13 e do resto da E14.

### As perguntas

1. **Onde se vê primeiro:** no próprio prumo e no manual, *Peças no ar*.
2. **Que tradição:** proposta, os Medidores.
3. **Quando quebra, o lugar, o que acorda, quem paga:** é só leitura, e grátis.
7. **O que diz para fora:** os pontos de cada nó, e a soma.
8. **O que limita:** só peças fechadas.
9. **KubeJS:** nada a abrir: a conta sai da forma.

## Parte 7: quem recebe (30/12/2026)

*Quem de baixo* é mais uma parte que um nó pode dizer. O círculo acha os mesmos de sempre, e a peça escolhe entre eles. Quem conta é `Overhead.few`, e quem escolhe é `drawing.Few`.

| Peça | Escrito | Quem recebe |
| --- | --- | --- |
| Linha | Quem e uma Quantidade | só os mais perto, tantos quantos os pontos |
| Linha | Quem e um nó que conta | os mais perto, tantos quantos o nó conta |
| Triângulo | Quem e um Tempo | um de cada vez, pelo Tempo. A Quantidade ou o nó dizem quantos juntos |
| Triângulo | Quem e um nó que conta, sem Tempo | um de cada vez, por tantos segundos |
| Quadrado | Quem, um nó, Quantidade e Tempo | os mais perto, até a Quantidade |
| Hexágono | Quem, e do outro lado Criaturas ou Hostis | a Cifra copiada vale para esses |

- **A vez não depende do lugar:** a fila tem uma ordem fixa, e ninguém a fura andando.
- **O preço** é o do círculo vezes a parte de quem recebe: um de quatro gasta um quarto do tempo pago.
- **Nunca menos de um,** como o mínimo de 1/8 das outras partes.
- **Um círculo que age uma vez** vai para os mais perto, sem fila.
- **Em um caminho,** cada trecho escolhe entre os seus.
- **Uma Proteção** é para todos dentro dela, e a Âncora diz isso.

As perguntas são as da parte 2. O que muda: o Tempo serve para dividir, e não para mover, e quem gasta menos é quem escolhe menos gente.

## Parte 8: a guia no ar (01/01/2027)

Um agilizador, pedido por João em 01/01/2027. A régua usada em um nó e depois em outro mostra o lugar de cada Barra de giz entre os dois. Ela usa a mesma conta do leitor (`solid.Node.between`), então a guia e o prumo nunca discordam. Nenhum bloco é posto: quem põe é a pessoa.

- **Nó:** o que o leitor aceita, um Nó de giz ou um bloco de gemas. Um traço de giz em cima do nó também vale.
- **O chão vem antes.** Perto de uma Âncora, na altura do desenho, um bloco de gemas no piso continua sendo piso para a régua. Uma fileira que começou no ar pode acabar nele.
- **Mirar:** com a régua em um nó, ela diz quantas barras cabem até o lugar da mira, com nó ou sem. É assim que se acha um lado igual ao outro sem contar.
- **Cores:** dourado é lugar livre, vermelho é um bloco no caminho. Água e grama não atrapalham.
- **A próxima fileira** parte do nó em que a última acabou, como as linhas no chão. O mesmo nó de novo, ou a régua no ar, tira a guia.
- **Com barras ou nós na mão,** a guia continua, se a régua estiver na mochila.
- **Aviso:** uma fileira de menos de 5 blocos não é aresta. Ela ainda serve a um caminho, e uma com giz mineral só serve a ele.

Classes: `item.RowGuide` (o que a régua lembra), `item.BarRow` (o que a fileira tem e o que falta) e `client.RowView`. Testes: `BarRowGameTests`. Capturas: grupo `rows`.

### Escolhas nossas

- Vale desde o começo, sem epifania.
- Até 128 blocos, `instruments.row_guide` em `ranges.json`.
- A guia não é salva com o mundo, como a régua pousada.

### As perguntas

1. **Onde se vê primeiro:** na lição do farol, na dica da régua e no manual, *Peças no ar*.
2. **Que tradição:** proposta, os Medidores.
3. **Quando quebra:** sem um dos nós, a guia some. Se ele volta, ela volta.
4. **O lugar:** só o que o jogo de quem olha já carregou.
5. **O que acorda, quem paga:** a mão, e é grátis.
6. **O que diz para fora:** só quem leva a régua vê.
7. **O que limita:** os 128 blocos.
8. **Explicado no jogo, número legível, peça que serve a outro ritual:** serve a toda peça e a todo caminho por barras.
9. **KubeJS:** `instruments.row_guide`.

A *Mão do construtor* preenche essa fileira: `docs/MAO.md`.

## O que ficou de fora da E12

- O pentágono, na parte de reagir.
- Magias que agem em um nó: vêm com os sólidos da E13.
