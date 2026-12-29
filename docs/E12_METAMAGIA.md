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

- **Parte:** Rumo, Alcance ou Força.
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
