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

## Parte 4: baixios temporais

Uma peça no ar muda o relógio do que está perto. A proposta é `entrega/propostas/BAIXIOS-temporais.md`. Prontas aqui: as quatro partes, para criaturas, flechas, itens e máquinas. O código é `solid/Shoal` (a leitura e a conta), `ritual/SlowPlace` (o baixio) e `pace/Paces` (os relógios).

- **A forma:** fechada, em pé sobre um só quadrado, com triângulos em todos os outros lados e uma ponta em cima. O quadrado mantém, e os triângulos levam. A pirâmide é a menor, e não há lista. Todos os nós são preciosos.
- **Os nós:** em cima, *Fora*. Na base, em qualquer canto: quem viaja (*Criaturas* ou *Hostis*), a velocidade (1 a 7 pontos, 4 sem nada, ou um prumo ou uma Cifra que conta) e o tempo (cada ponto é um minuto).
- **A conta:** ritmo² + (pontos ÷ 8)² = 1. Com 7 pontos, 48% do ritmo. Dois baixios no mesmo lugar somam como a relatividade soma, e o ritmo nunca passa de ¼.
- **O relógio:** cada coisa junta uma parte de cada tique. Quando junta um inteiro, vive esse tique. Por isso andar, cair, queimar e envelhecer ficam lentos juntos, sem uma regra para cada um.
- **Preço:** 3,66 × (γ − 1) de Resto por coisa a cada 20 minutos, de uma Cisterna perto. O primeiro Resto é pago ao ligar. Sem ninguém dentro, nada se gasta. Sem Resto, ele espera.
- **Não mudam de ritmo:** pessoas, o que leva uma pessoa, chefes e a etiqueta `mathmod:keeps_its_time`.
- **Servidor cansado:** com um tique médio acima de 45 ms, o baixio para e não cobra.
- **Na tela:** flechas e itens lentos são desenhados no caminho entre dois tiques deles. Criaturas seguem as posições que o servidor manda.

É uma exceção à regra de não alterar o ritmo do jogo: o baixio é local, tem preço e tem teto.

### Máquinas

- **O nó:** *Trabalhando*, na base. Leva as 8 máquinas mais perto que mostram que trabalham agora, a mesma leitura que a rede usa. A lista é refeita a cada segundo.
- **O que atrasa:** o tique inteiro do bloco. Progresso e combustível ficam lentos juntos, e cada item gasta o mesmo de sempre.
- **Não mudam de ritmo:** blocos do MathMod, os que não têm tique e a etiqueta de bloco `mathmod:keeps_its_time`.
- **O remendo:** `mixin/BoundTickingBlockEntityMixin`, o primeiro do mod. Não há evento para o tique de um bloco. Ele só envolve a chamada do tique, para conviver com outros mods que fazem o mesmo.
- **Ordem:** um empurrão vale a partir do tique seguinte. Sem isso, uma máquina entre dois baixios sentiria só um deles.
- **Fora do alcance:** máquinas que olham o relógio do mundo em vez de contar os próprios tiques.

### O par de gêmeos

- **A forma:** um segundo quadrado em cima, com triângulos entre os dois. O antiprisma é a menor. São dois lugares que mantêm: o de baixo viaja, o de cima fica.
- **Os nós:** embaixo, *Fora*, quem viaja e quantos pontos. Em cima, quem fica, quantos ficam (1 sem nada) e um ponto do lugar, se o meio não for a Âncora.
- **Quem fica:** os mais perto do meio, porque o meio de um giro não anda. Máquina cede só a máquina, e criatura a criatura.
- **A conta:** cada tique que um viajante não vive entra em uma soma, e quem fica vive esses tiques, um de cada vez. A soma dos ritmos não muda.
- **Tetos:** 4 vezes o ritmo para cada um, e 64 tiques a mais por tique no servidor inteiro. O que ninguém pode receber espera, até 64, e o resto se perde. Sem ninguém para receber, tudo se perde.
- **Só trabalha quem trabalha:** uma máquina parada não cede nem recebe.

### Aprimorar

*Refinar* em um nó de baixo corta pela metade o que falta para a luz. Um dá 7½ e dois dão 7¾, que é ¼ do ritmo. Dois baixios no mesmo lugar também somam, sem nunca chegar à luz.

### As perguntas

1. **Onde se vê primeiro:** na lição *Peça no ar: baixio* e no manual, *Peças no ar*. A ruína da flecha que não caiu ficou para depois.
2. **Que tradição:** proposta, os Medidores de horizonte.
3. **Quando quebra:** o baixio acaba, e os relógios voltam a andar juntos.
4. **O lugar:** nada muda.
5. **O que acorda:** a mão, um gatilho de giz, redstone ou outra magia. Só a mão o desliga antes da hora.
6. **Quem paga:** a Cisterna.
7. **O que diz para fora:** a Âncora conta o ritmo, o preço e quantas coisas leva. O comparador lê o estado.
8. **O que limita:** 8 blocos, 8 coisas, 7 pontos e ¼ do ritmo.
9. **KubeJS:** `shoal.remainder_per_thing`, as faixas `shoal`, `shoal` em `rituals/` e as duas etiquetas.

## Parte 5: mundos próprios

Um cubo no ar guarda um mundo inteiro. O código é `solid/WorldCube` (a leitura), `solid/WorldFormula` (a conta), `world/FormulaGenerator` (o terreno) e `world/OwnWorlds` (criar, entrar, sair e guardar).

- **A forma:** fechada, sem furo, apoiada em uma face e só com quadrados. O quadrado mantém, e este mantém para todos os lados. O cubo é o menor, e não há lista. Com *Fora* em um nó de cima, o que ele mantém fica fora deste mundo. Para fazer um mundo novo, todos os nós são preciosos.
- **Nós de baixo, a fórmula:** cada *Onda* corre do meio da peça para o seu nó. 1 ponto são 8 blocos, e cada outro dobra. *Degrau* pula em vez de subir. Todas se somam. *Quanto* sobe ou baixa tudo. *Eu mesma* repete cada onda, menor e mais fraca, até 4 blocos.
- **Lugar:** com ele, a soma é a altura do chão. Sem ele, há bloco onde a soma passa de zero, e nascem túneis e ilhas.
- **Nós de cima, as leis:** o sol (uma volta para uma hora parada, ou *Noite*); quem vive lá (*Criaturas* ou *Hostis*, ou ninguém); do que é feito (*Bloco*, com o bloco da outra mão, e *Minério*); até onde a magia vai (*Quanto*, em quartos); e como acaba (uma parede, ou *Eu mesma*: quem sai de um lado volta pelo outro). Cada pergunta cabe em qualquer nó de cima.
- **As duas pontas:** cada onda cabe um número inteiro de vezes no mundo. Por isso o lado leste emenda com o oeste.
- **Preço:** 32 de Resto, ou 64 com minérios, uma vez, de uma só Cisterna. Entrar de novo é de graça.
- **O mesmo cubo:** o que os nós dizem e os blocos dos nós são o nome do mundo. Outro cubo igual, em qualquer lugar, leva ao mesmo mundo. Quebrar o cubo fecha a porta, e não apaga nada.
- **Voltar:** uma Âncora já está lá e leva cada um aonde estava. Quem cai para fora também volta. Se ela for quebrada, a queda ou a morte ainda trazem de volta.
- **Limites:** 2 mundos por pessoa e 512 blocos do meio até a parede. O raio usado é a maior potência de dois que cabe na faixa. Um mundo guarda o raio com que nasceu.
- **Sem ninguém dentro,** nada carrega, como em qualquer dimensão.

### O que ficou de fora

A chuva segue a do mundo comum. Aspectos bloqueados, que a proposta punha entre as leis, não têm símbolo. A proposta usava as seis faces; usamos os oito nós, porque só nós recebem giz.

### As perguntas

1. **Onde se vê primeiro:** na lição *Peça no ar: mundo próprio* e no manual, *Peças no ar*.
2. **Que tradição:** proposta, os Construtores.
3. **Quando quebra:** a porta fecha, e o mundo fica.
4. **O lugar:** nada muda. A mesma peça serve em qualquer dimensão.
5. **O que acorda:** só a mão.
6. **Quem paga:** a Cisterna, só ao criar.
7. **O que diz para fora:** a Âncora conta a fórmula, as leis e o preço.
8. **O que limita:** 2 mundos por pessoa, o raio e as etiquetas de blocos.
9. **KubeJS:** os preços `world`, as faixas `world`, `world` em `rituals/`, as etiquetas `mathmod:world_ground` e `mathmod:world_ores`, os biomas `mathmod:own_world*` e os tipos de dimensão `mathmod:own_world*`.

## Parte 6: salas não euclidianas

A curvatura se escreve contando salas em volta de um canto. A peça no ar é quem conta: cada quadrado dela vira uma sala, e cada aresta, uma porta para o quadrado vizinho. O código é `solid/Rooms` (as portas e o passo por elas), com o gerador e a lista da parte 5.

- **A forma:** a de um mundo próprio, com *Lugar* em outro nó de cima. A peça passa a ser o chão. Os nós de baixo ficam vazios. Aqui ela pode ter furos: um anel de cubos é um toro. Não há lista de espaços.
- **As salas:** quadrados comuns de 15 blocos, com teto de vidro a 8 de altura e quatro portas. Os dois lados de uma porta têm a mesma cor (são 13 cores, que se repetem em peças grandes). Atrás da porta há um véu preto.
- **Passar:** pessoas, criaturas e itens. Quem passa do meio da parede sai no meio da parede da outra sala, com a mesma velocidade e o olhar já virado para dentro. Nada mais entorta.
- **O que se conta:** com três salas em um canto, como no cubo, seguir em frente traz de volta em quatro portas. Com cinco, como no canto de dentro de um L de três cubos, cabe mais por dentro do que por fora. É a mesma força dos nós que o prumo mede.
- **Leis, preço, porta de volta e limites:** os da parte 5. Não há parede no fim nem *Eu mesma* em cima.
- **Fora de onde há alguém,** uma sala dorme, como qualquer pedaço do mundo. Uma criatura que atravessa sozinha para uma sala dormindo espera ali.

A fita de Möbius ficou de fora: ela é uma peça aberta, e o leitor de mundos só aceita as fechadas. Ver através da porta também: a proposta já previa um véu.

As nove respostas são as da parte 5, com `world.room` nas faixas e a lição *Peça no ar: salas*.

## Parte 7: distância esticada

É o baixio da parte 4, com *Lugar* como quem viaja. O que viaja é o próprio lugar. Pela mesma conta que atrasa o relógio, o caminho encurta: a 7 pontos, cada bloco conta como 0,48, e a magia alcança 2,07 vezes o usual. O código é `solid/Shoal.stretch` e `dimension/StretchedPlaces`.

- **O contrário:** no par de gêmeos, *Lugar* embaixo e em cima. Quem mede é o que fica, e cada bloco conta como 2,07.
- **Para quem vale:** a magia que começa a até 8 blocos da Âncora, de um círculo, de um talismã ou de uma Âncora com teorema. É a constante da dimensão, só naquele pedaço, e se multiplica por ela, entre 0,1 e 4 no total.
- **Não muda:** o tamanho das estruturas, das redes, das linhas de medir e da procura por uma Cisterna.
- **Dois no mesmo lugar** não se somam: vale o que muda mais.
- **Preço, tempo e *Refinar*:** os do baixio, como uma coisa só, com ou sem ninguém dentro.
- **Prévia:** o que a tela do jogador calcula sozinha ainda mostra o alcance comum. Quem decide é o servidor.
