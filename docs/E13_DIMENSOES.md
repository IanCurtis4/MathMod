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

## Parte 3: quarto eixo

Uma peça fechada no ar, só de triângulos, em pé sobre uma aresta, leva uma estrutura inteira. O tetraedro apoiado em uma aresta é a menor. Não há lista de formas: a conta é `solid/Carrying`.

- **O que ela pega:** cada nó da aresta de baixo guarda um ponto do lugar. Os dois pontos são cantos opostos de uma caixa, com até 32 blocos de lado e 4096 blocos dentro.
- **O que ela faz** está nos outros nós, em qualquer ordem:
  - **um ponto:** o meio do chão da estrutura vai para lá, a até 64 blocos da Âncora;
  - **voltas:** ela gira em torno do meio, em oitavos, no sentido do relógio;
  - ***Lugar*** junto de uma volta: ela torce, nada no chão e tudo no topo;
  - ***Fora*** junto de uma volta: a volta passa pelo quarto eixo.
- **Dois toques:** o primeiro é um ensaio de graça. Mostra onde cada bloco ficaria, o preço e o que está no caminho. O segundo, entre 1,5 segundo e 1 minuto depois, faz. É tudo ou nada: uma recusa não muda nem cobra. Só uma pessoa a acorda.
- **Preço:** 1 de Resto a cada 32 blocos, de uma Cisterna perto. Com *Fora*, o dobro.

### Por que nada se perde

Uma volta são três deslizes, e em cada um a fileira inteira anda ao longo dela mesma, um número inteiro de blocos (`solid/Shears`). Uma fileira que desliza não junta dois blocos, e três deslizes também não. Em quartos de volta, o resultado é exato.

### Fora do mundo

A volta troca o rumo da aresta de baixo pelo rumo *fora*. Um quarto leva tudo para fora: a estrutura some e fica guardada na dimensão, ligada à caixa. Dois quartos a trazem de volta espelhada. Quatro a deixam como era. É o mesmo que virar uma luva plana: dentro da mesa ela nunca vira a outra mão, e por cima da mesa vira. Só valem quartos inteiros, e todos os nós precisam ser preciosos.

O mundo é salvo logo depois de cada saída e volta, para que uma queda de luz não perca nem dobre a estrutura.

### O que não vai

- **Recusam o trabalho todo:** peças do MathMod, o que tem dureza infinita, o que o Selo recusa, `mathmod:structure_refused`, um bloco ou uma criatura no caminho, e uma porta, uma cama ou um baú duplo que se partiria na volta.
- **Ficam onde estão:** ar, líquidos e os pontos do lugar.
- **Baús e máquinas** vão com o conteúdo, pelas regras do Selo.
- **Quadros e molduras** não são blocos. Eles caem quando a parede sai.

### As perguntas

1. **Onde se vê primeiro:** na lição *Peça no ar: estrutura* e no manual, *Peças no ar*.
2. **Que tradição:** proposta, os Compositores, pelos grupos de voltas.
3. **Quando quebra:** o que está fora continua guardado. Uma peça igual, com os mesmos dois pontos, o traz de volta.
4. **O lugar:** os pontos são os do lugar. Nada mais muda.
5. **O que acorda:** só a mão, duas vezes.
6. **Quem paga:** a Cisterna.
7. **O que diz para fora:** a Âncora conta os blocos, a caixa, o que fará e o preço.
8. **O que limita:** 32 de lado, 4096 blocos, 64 de distância e uma dimensão só.
9. **KubeJS:** dois preços, duas faixas, `structure` em `rituals/` e as etiquetas `moves_with_structures` e `structure_refused`.

### Diferente da proposta

- **Transfigurar** ficou de fora: *Transformar* já troca blocos no lugar.
- **Outra dimensão** ficou de fora: um ponto só vale na dimensão dele.
