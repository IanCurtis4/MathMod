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
