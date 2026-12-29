# E13: dimensões

## Parte 1: passagens

Uma peça fechada no ar (veja `E12_METAMAGIA.md`) serve de passagem quando se apoia em uma só ponta, acaba em uma só ponta, não tem furo e fica igual depois de meia volta. Cada nó tem outro do lado oposto, e é essa a explicação: o que entra por um lado sai pelo lado oposto. O octaedro é a menor delas, e não há lista de formas. A conta é `solid/Doorway`.

- **Endereço:** a forma, o bloco de cada nó e o símbolo do nó de cima. Não é o lugar. Duas peças de mesmo endereço são uma passagem só, também entre dimensões. Uma terceira não abre.
- **Abrir:** mão vazia na Âncora. Cada lado gasta 16 de Resto da Cisterna mais perto, ou do Nexus. Fechar é outro toque. Trocar um bloco ou o símbolo, ou quebrar a peça, também fecha.
- **Atravessar:** pessoas, criaturas, itens, projéteis, experiência, barcos e carrinhos. Chegam à mesma altura, do lado oposto, e seguem na mesma direção. 1 de Resto do lado da entrada vale 8 travessias, e ir a outra dimensão conta como 4.
- **Voltar:** quem chegou só entra de novo depois de sair da peça. Quem já estava dentro quando ela abriu também.
- **Quem e quando:** o prumo em um nó do lado, sobre um Rol, só deixa entrar quem assinou. Sobre um desenho que conta, ou com uma Cifra que conta, a passagem espera enquanto a conta for zero. Cada lado tem os nós dele, então uma passagem pode ser de mão única.
- **O outro lado** só é carregado quando alguém passa. A lista das passagens abertas fica em `DoorwayNet`.
- **Não atravessam:** chefes e o que outro mod marcar com `c:teleporting_not_supported`, blocos caindo e TNT acesa.

### As perguntas

1. **Onde se vê primeiro:** no véu entre as barras, na lição *Peça no ar: passagem* e no manual, *Peças no ar*.
2. **Que tradição:** proposta, os Compositores, pelas correspondências.
3. **O que acontece quando quebra:** aquele lado fecha, e o outro diz que falta o par. Ninguém é mandado para o vazio.
4. **O lugar muda algo:** só se a outra ponta está em outra dimensão.
5. **O que a acorda:** só a mão abre. Depois, o que conta embaixo de um nó a deixa passar ou esperar.
6. **Quem paga:** a Cisterna do lado por onde se entra.
7. **O que diz para fora:** o comparador da Âncora, como nas outras magias.
8. **O que limita:** duas pontas por endereço, e o alcance de uma peça.
9. **KubeJS:** os três preços em `prices.json`, `doorway` em `rituals/`, e a etiqueta de quem não atravessa.

### Diferente da proposta

- A forma não precisa ser um octaedro.
- O pagamento vem da Cisterna, e não do nó de baixo.
- *O que acontece ao passar* e *como se sai* ficaram de fora: a pessoa sai em frente, e um gatilho de giz no chão do outro lado faz o resto.

## Parte 2: fractais no Torno

Com uma peça no ar sobre um Torno de Cavalieri e *Eu mesma* nos nós, o Torno ergue só as partes do sólido que se repetem. É a mesma conta da parte 5 da E12, `solid/Itself`, e nenhuma forma está escrita no código.

- **O sólido continua sendo o do molde e da fatia.** *Eu mesma* só tira blocos dele. Um molde cheio com um quadrado enche o cubo, e uma esfera dá uma esfera furada.
- **O cubo** se apoia no chão, no meio da Âncora. O lado é o maior que cabe no sólido e se corta sem sobra: 27 com cortes em 3, 32 ou 64 com cortes ao meio. O que o sólido tem fora dele não sobe.
- **Uma peça plana** não diz nada da altura, e a fatia se repete em toda ela.
- **Uma Quantidade** em um nó para antes.
- **Contas provadas:** 20 nós com 3 pontos dão 8.000 blocos em 27 de lado. Cinco nós sem pontos dão 3.125 em 32.
- **O vão central da esponja** tem 9 blocos, e é o lugar que a estrutura do Torno já reserva.
- **Folha dobrada:** a Folha leva a forma repetida, com o mesmo limite de blocos.
- **Cuidado:** a peça do ar fica no caminho se estiver baixa. A Âncora avisa e diz a altura.
- **Preço:** o do Torno, por bloco posto. Uma forma furada custa menos que a cheia.

### As perguntas

1. **Onde se vê primeiro:** no manual, *Torno de Cavalieri*. A lição *Eu mesma* já ensina os nós.
2. **Que tradição:** proposta, os Construtores.
3. **Quando quebra:** o Torno passa a erguer o sólido inteiro no próximo toque. No meio do trabalho, ele segue com o que a peça diz agora.
4. **O lugar:** nada muda.
5. **O que acorda:** a mão, como no Torno.
6. **Quem paga:** o Torno.
7. **O que diz para fora:** a Âncora conta o lado do cubo e os blocos que faltam.
8. **O que limita:** 32 blocos de raio e 64 de altura.
9. **KubeJS:** os preços e o ritmo do Torno.
