# Magias que seguem caminhos

Um círculo de empurrão age também ao longo de uma linha de giz que sai dele. Quem age continua sendo o círculo: a linha muda só o *onde*. O plano, com as contas e as simulações, foi aprovado em 30/12/2026.

## Como se escreve

1. Um círculo de empurrão, com o círculo de fora. O raio dele é quanto a faixa alcança para cada lado.
2. Uma linha de blocos de giz que sai do círculo de fora. Ela encosta nele, ou começa um bloco depois.
3. *Aqui* em um bloco da linha, a até 8 blocos da Âncora: a magia se repete em cada nó.
4. *Refinar* em outro bloco: a magia vale na linha inteira. O sentido vai de *Aqui* para *Refinar*.

Nenhum símbolo é novo. *Aqui* já era um símbolo da rede, então o leitor (`path/PathSigns`) só trata como caminho uma linha cujos símbolos são um *Aqui* e, se houver, um *Refinar*. Nenhum desenho da rede que funciona tem isso. O resto do desenho é lido como se os dois não estivessem ali.

## A força

- **Cada bloco de giz perde a mesma parte:** metade a cada 4 blocos (`path.blocks_until_half`). Abaixo de meio ponto acabou, então 8 pontos vão a 16 blocos.
- **Vale a maior força que chega**, em laços e em encontros. É o caminho mais leve a partir do nó (`path/PathLine`, sem Minecraft).
- **Um nó** é giz por cima de um Nó de giz ou de um bloco de gemas. Ali a força volta a ser a do círculo. O que chega por um lado sai por todos os outros.
- **Bifurcação sem nó:** os ramos levam o que chegou ali.
- O próprio círculo é a primeira cópia, com a força inteira, e vale antes da linha.
- **Empurrões não se somam**, e jogadores não são empurrados, como no empurrão contínuo da E12.

## Para onde

- *Para longe* afasta do ponto da linha mais perto. Quem está bem em cima dela vai para a direita da linha.
- *Corda* mira a linha três blocos adiante (`path.blocks_ahead`), a partir do lugar de cada um. Copiar só a direção da linha perde as criaturas na curva. No fim da linha, segue em frente. Para a Âncora, termina nela.
- **Com *Corda*, um nó com vários ramos manda uma criatura para cada saída, em rodízio.** Cada uma fica no ramo que tomou. Uma divisão sem nó é recusada, com o lugar.
- Os outros sentidos (norte, para cima, lugar de coordenada) são os do círculo.
- Os símbolos *Eu* e *Olhar* não seguem a linha, porque precisam de alguém na Âncora.

## O preço

- **Cada 16 blocos de linha com a força inteira custam um círculo** (`path.blocks_per_circle`), e onde a força cai o preço cai junto. O trecho do começo paga também o próprio círculo. Só com *Aqui*, é um círculo por nó.
- **Só paga o trecho com alguém**, e um pagamento rende `rituals.moved_seconds`, contados só com alguém nele.
- **Quem paga:** a Cisterna a até 4 blocos do nó do trecho, depois a do nó anterior, até a Âncora, que paga como sempre.

## Por que não pesa

O caminho fica em um arquivo do mundo, um por dimensão (`ritual/PathBook`), e não na Âncora. Um trecho distante trabalha com a Âncora fora do que está carregado, e o mod não carrega terreno por ele.

| Trecho | Trabalho |
|---|---|
| Com alguém | um empurrão a cada 5 tiques, até 8 criaturas por frase |
| Vazio | uma olhada por segundo, cada um em seu tique |
| Não carregado | nada |
| Com um bloco mudado | só ele é lido de novo |

Uma estrada de 3000 blocos com 94 trechos levou 0,06 ms por tique no teste, com ou sem um porco nela. Um tique tem 50 ms. O teto é de 128 nós por Âncora e 128 blocos por trecho, e um pacote só os baixa.

## O que a Âncora e a linha dizem

- **Agachar e tocar a Âncora:** o alcance, os trechos, os blocos, o preço em círculos, quem espera pagamento e por que uma linha não leva a lugar nenhum.
- **Mão vazia na linha:** quantos pontos chegam ali, a quantos blocos, e de que nó.

## Escolhas, que podem mudar

- Um altar em volta não deixa a magia seguir a linha, por enquanto.
- Um laço com *Corda* pede um nó onde ele se fecha. Os dois lados levam criaturas até o meio dele, e ali elas se encontram.
- O rodízio não é salvo: ao reabrir o mundo, quem está perto de um nó pode tomar outra saída.
- A janela do giz não desenha o caminho: ele é riscado à mão. A maquete mostra só o círculo.

## As perguntas

1. **Onde se vê primeiro:** nas dicas de *Aqui*, *Refinar* e *Corda*, e no que a Âncora diz quando a linha não encosta ou não tem sentido.
2. **Que tradição:** proposta, os Coletores, porque a faixa é a soma de cópias cada vez mais juntas.
3. **Quando quebra:** a força para no buraco, e a mão vazia mostra onde.
4. **O lugar:** o alcance muda com a dimensão, e a chuva lava o giz comum.
5. **O que acorda:** o toque, a redstone, um gatilho e a nota de outra Âncora. Depois ele fica aceso.
6. **Quem paga:** a Cisterna do nó, sem ninguém por perto.
7. **O que diz para fora:** a luz da Âncora, o comparador e as frases acima.
8. **O que limita:** só trechos com alguém trabalham, 8 criaturas por vez, 128 nós, e nunca jogadores.
9. **KubeJS:** `path` em `ranges.json` e em `prices.json`.
