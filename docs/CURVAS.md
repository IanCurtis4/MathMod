# Curvas com o barbante (01/01/2027)

Uma curva é um traço de verdade, guardado pela regra que a faz, e não por pedaços retos. Lados retos continuam a ser lidos como lados retos.

## Parte 1: a elipse

**O barbante** é um instrumento novo, e não se gasta. São três usos no chão:

1. um prego;
2. o outro prego;
3. um ponto por onde o giz passa. Ele diz o tamanho do barbante.

- **A regra:** do giz aos dois pregos, a soma é sempre o barbante inteiro.
- **Os pregos** são pontos do desenho, como o centro do compasso. Usar de novo no primeiro prego levanta o instrumento.
- **Cor, guia e preço** são os do compasso: giz colorido na outra mão, agachar para uma guia, e 1 giz a cada 8 blocos.
- **Cruzamentos** da curva com qualquer traço viram pontos.

### Até onde

Uma curva em volta da Âncora vale onde um círculo vale. Em cada direção, a magia vai até ela. A curva de fora diz o fim, e a de dentro, o começo. Círculos e curvas podem se misturar.

- Para cima e para baixo, o alcance é o mesmo da direção no chão. Com um círculo, isso daria a esfera de sempre.
- **Só serve a curva que cada reta da Âncora cruza uma vez.** As outras são só caminho. A regra está em um lugar só: `CurveTrace.angles()`.
- Um círculo fora do meio e um polígono continuam sem dizer até onde, como antes.

### Por onde

A *Corda* aceita uma curva, em qualquer lugar do desenho. Com *Vão* e *Refinar*, cada um segue a curva a partir do ponto dela mais perto de si.

- Cada um mira 1 bloco adiante na curva (`Chord.AHEAD`), e por isso volta a ela quando sai.
- Se a curva do caminho é também a borda, a magia vai 1 bloco além dela (`Outline.BESIDE`). Sem isso, quem andasse nela sairia do alcance no primeiro desvio.

### O que ainda não sabe de curvas

- **A janela do giz e as Cifras** não abrem um desenho que depende de uma curva. Elas só guardam tamanhos, e a curva se perderia.
- **A rede de itens, a fatia de uma Matriz e o julgamento** leem só círculos.

## Parte 2: a parábola e a hipérbole

O mesmo barbante faz as duas. Nada se escolhe em uma lista: muda onde ele está preso.

- **Parábola:** um prego, uma linha reta no lugar do segundo prego, e até onde ir. Cada lugar dela está tão longe do prego quanto da linha.
- **Hipérbole:** a régua na outra mão, dois pregos e um ponto por onde o giz passa. Vale a diferença entre os dois caminhos. O lado traçado é o do prego mais perto do ponto.
- **Até onde ir:** as duas vão até o ponto escolhido, e o mesmo tanto do outro lado. Um ponto bem em frente ao prego não diz isso, e a curva vai até o fim do desenho.
- **A linha reta** se escolhe longe de um ponto do desenho, porque um ponto seria o segundo prego. Ela acende quando a mira está nela.
- **Cor:** a régua ocupa a mão do giz colorido, e por isso a hipérbole sai branca.
- **Curvas abertas** nunca dizem até onde. Servem de caminho, e quem chega ao fim para ali.

A lição *Parábola* acha cinco lugares com anéis e linhas, à mesma distância da Âncora e da parede, e só depois passa o barbante por eles.

## Parte 3: o rebote

O símbolo *Rebote*, em um lugar de qualquer traço de giz, faz o traço inteiro devolver os itens que chegam nele. Eles saem com o mesmo ângulo e a mesma velocidade. Uma guia não devolve nada.

**Nenhuma regra conhece o nome de uma curva.** O código só sabe o ângulo do traço onde o item chega (`drawing/Rebound`). O resto sai da geometria:

- **Parábola:** o que vem reto, de frente para a parede, vai ao prego.
- **Elipse:** o que sai de um prego vai ao outro.
- **Hipérbole:** o que vai a um prego volta ao outro. Em frente à parábola, e com um prego no mesmo lugar, ela manda tudo para trás da parábola.

### Como age (`ritual/Rebounds`)

- **Sozinho, sem toque.** O que o acorda é o item que chega. Ele vale ao lado de um círculo ou de uma rede, sem mudar o que eles dizem.
- **Só itens.** Criaturas e jogadores passam. Uma cerca de giz custaria menos que a Proteção.
- **Cada traço desvia um item uma vez por viagem.** Assim, uma curva fechada não prende nada para sempre, e o segundo traço pode mandar o item para fora pelo primeiro.
- **Depois do rebote, o item mantém a velocidade.** O chão não o freia até ele bater em algo, sair do alcance ou passar por um funil no chão, que o segura. Antes do rebote, ele freia como qualquer item.
- **Altura:** de meio bloco abaixo até 2 blocos acima do chão da Âncora. Até 64 itens por vez.
- **Preço:** 4 de Resto, ou a ametista que os vale, a cada 16 rebotes. Sem pagamento, os itens passam por cima, e a Âncora diz isso. O que já foi pago fica salvo com o mundo.
- **Fica quieto** com um teorema, uma Cifra ou uma figura grande na Âncora.

### O que a forma não faz

A Âncora é um bloco, e ocupa lugar. Com a hipérbole das lições (diferença de 3 blocos), chega ao baú o que entra a mais de uns 2,6 blocos do meio, de cada lado. Mais perto, o item esbarra na Âncora ou nas costas da hipérbole.

## Parte 4: rodas dentadas

A **roda dentada** é um instrumento, e não se gasta. Ela corre em um anel, com o giz em um furo. São três usos no chão:

1. **um ponto do anel**, que é um círculo já traçado, de giz ou guia;
2. **o meio da roda**, na linha que sai do meio do anel e passa por aquele ponto. Ele diz o tamanho da roda, e se ela corre por dentro ou por fora;
3. **o furo**, entre o meio e a borda da roda.

Nenhuma curva tem nome em uma lista. Enquanto se escolhe o furo, a roda gira no chão, e a curva que sairia dela já aparece.

- **Dentes inteiros.** O anel e a roda dividem o mesmo tamanho, em até 16 partes cada um (`Rolling.MOST_PARTS`). Um anel de 8 com uma roda de 3 fecha em 3 voltas, com 8 pontas. Um tamanho que não divide não encaixa, e o jogo diz o motivo.
- **Vale a forma, e não a roda.** Meia roda faz a elipse do barbante, com furo na borda faz uma linha reta, e com o furo no meio, um círculo. São os mesmos traços dos outros instrumentos, e o jogo diz isso só depois do traço. A lição avisa que uma das rodas faz uma curva conhecida, e não diz qual.
- **Até onde:** a regra da parte 1. Duas rodas iguais, com o furo na borda, fazem uma borda com um recuo, e quem está no recuo fica de fora.
- **Por onde:** quem anda em uma curva que se cruza segue em frente no cruzamento. Conta para onde ele já vai (`CurveTrace.share` com a direção). Em uma ponta aguda, ele olha até 2 blocos adiante.
- **Como se guarda:** uma soma de braços que giram, cada um com um número inteiro de voltas (`Curve.Wheels`). A roda em um anel são dois braços.

## Parte 5: o Traçador

Uma **Manivela** gira, e as peças ao lado dela levam o giz. Nenhuma lista de curvas: o que sai é só o que as peças fazem (`drawing/Machine`, `ritual/Tracer`).

- **Fileiras.** Cada lado da Manivela move o giz para aquele lado. A primeira peça de uma fileira move o giz, e cada outra empurra a anterior. Uma fileira em cima da Manivela gira o braço inteiro. Contam até 4 peças por fileira (`tracer.longest_row`).
- **A Manivela** vai meia volta para cada lado (de −1 a 1), ou só para a frente (de 0 a 1). Ela procura a Âncora mais próxima no mesmo chão, a até 16 blocos (`tracer.crank_to_anchor`).
- **Roda com furo** (furo de 0 a 8, virado para um dos quatro lados): vai e volta. Sozinha, dá uma volta inteira enquanto a Manivela vai de ponta a ponta.
- **Prato e rolete** (rolete de −8 a 8): o rolete anda tão depressa quanto está longe do meio. Empurrado por outra peça, muda de passo no caminho. Com **fio**, o próprio caminho o empurra, e ele cresce cada vez mais.
- **Prato cortado:** uma Folha com uma Cifra que recebe um número e devolve outro corta a borda. São 9 alturas, a resposta dela para 0 a 8, lidas uma vez, naquele lugar e naquela hora. A Folha fica com quem a usou.
- **Ver antes de traçar.** Quem olha para uma peça vê a curva no chão, e um anel que mostra o giz no caminho. A mão vazia na Manivela diz as peças em palavras, só para ler.
- **Traçar** é passar giz na Manivela: um giz por bloco. Agachando, sai só a guia, de graça.
- **O giz para na beira** do desenho, a 8 blocos da Âncora, e um caminho repetido é traçado uma vez só. Com mais de 24 voltas, ele recusa. Não traça por cima do próprio Traçador.
- **Vale a forma:** uma reta e um círculo viram os traços da régua e do compasso. Uma curva fechada, em volta da Âncora e sem cruzamento, diz até onde. As outras são caminho.
- **A Âncora lembra as peças** (`traced both n=w3e,p2 e=p8`). Quem recebe a curva lê as peças na Âncora, e pode abri-las com o Traçador de bolso.

### O Traçador de bolso

É o facilitador, e vem depois da estrutura. Ele guarda as peças de um Traçador de blocos, ou de uma curva já traçada, e traça igual em outra Âncora. No ar, gira um quarto de volta.

- Ele só traça para quem tem a epifania **Movimento**: a mesma máquina de blocos, com um furo ou rolete em outro lugar, e duas curvas traçadas com giz. A guia também pede a epifania.
- A opção do servidor é a mesma do Plotter, `helpers.helpersWork`: `EARNED`, `NEVER` ou `FREE`. Com `NEVER`, a estrutura de blocos continua traçando.
- `rituals/tracer.json` desliga os dois.

## Parte 6: rodas sobre rodas

Uma roda pode levar outra na borda. Com duas, é a curva da parte 4. Com muitas, sai quase qualquer contorno fechado (`figure/Contour`, `item/ContourWheels`).

- **O caminho contrário.** A pessoa risca à mão, com blocos de giz, um contorno fechado a até 8 blocos da Âncora, e toca nele com a Roda dentada. Cada toque põe mais uma roda, e agachar tira uma. No ar, todas saem.
- **A conta.** O contorno é andado em passo igual, em 512 lugares. Cada roda é a parte do passeio que se repete no ritmo dela, de 1 a 16 vezes por volta, para um lado ou para o outro. A maior entra primeiro. Uma roda nova não muda as outras.
- **O erro à vista.** O chão mostra as rodas girando, a curva, e em vermelho o bloco do contorno que fica mais longe dela. A mensagem diz essa distância, e a Âncora a repete enquanto o contorno estiver no chão. A maior distância cai com mais rodas, mas um passo isolado pode não baixá-la.
- **Traçar** é tocar na Âncora. Agachando, sai só a guia, de graça, e as rodas ficam. O contorno à mão não se apaga.
- **Preço:** o giz da curva, mais 2 blocos por roda (`chalk.blocks_per_wheel`). Cabem até 16 (`contour.most_wheels`).
- **A Âncora lembra as rodas,** e diz o raio e as voltas de cada uma. O formato é o da parte 4.
- **Vale a forma:** uma roda é um círculo, e duas de mesmo passo, uma para cada lado, são uma elipse. Um contorno em volta da Âncora, sem cruzamento, diz até onde.
- **O que recusa:** contorno aberto, giz que cerca mais de um lugar, e contorno com menos de 8 blocos. Pontas soltas não contam. Um contorno que muda derruba as rodas.
- **Um anel vem primeiro.** Se o ponto tocado é de um círculo traçado, a roda corre nele, como na parte 4.

## As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na receita do barbante, que abre com o primeiro giz, nas lições *Elipse*, *Andar na curva*, *Rebote*, *Dois espelhos*, *Rodas dentadas*, *Traçador* e *Roda sobre roda*, e no manual. O *Rebote* está na paleta do giz |
| 2. Tradição, e para quê | Medidores de horizonte. Cercar um lugar comprido sem gastar alcance nos lados, e fazer uma pista que volta ao começo. O rebote junta itens soltos em um lugar só. A roda faz pistas que passam muitas vezes pelo mesmo lugar. O Traçador é dos Construtores também: uma máquina que outro pode ler e mudar |
| 3. Como quebra | Como qualquer traço: apagado, lavado pela chuva ou sem chão. Um Traçador quebrado não apaga o que já traçou |
| 4. O que o lugar muda | Nada além do que muda em um círculo |
| 5. O que a acorda | O mesmo de um círculo: mão, passo, redstone, rede ou outra magia. O rebote acorda com o item que chega. O Traçador só traça com giz na mão de alguém |
| 6. Quem paga sem ninguém | A oferta no chão ou a Cisterna |
| 7. O que diz para fora | A Âncora diz a curva, e se ela é só caminho. O comparador e a tela do ritual seguem iguais. Com o rebote, a Âncora diz quantos traços devolvem, o preço e quantos rebotes restam, e fica acesa |
| 8. O que a limita | 8 blocos da Âncora, 48 traços, e os limites de alcance e de empurrão que já existem. Para o rebote, 64 itens por vez e uma volta por traço. Para o Traçador, 4 peças por fileira, 24 voltas e 16 blocos até a Âncora. Para as rodas sobre rodas, 16 rodas |
| 9. O que se edita por KubeJS ou datapack | As receitas do barbante e da roda, o preço da runa `curve_region`, e os alcances em `ranges.json`. O rebote tem `rebound.times_per_payment` e `rebound.points_per_payment` em `prices.json`, e se desliga em `rituals/rebound.json`. O Traçador tem `tracer.longest_row` e `tracer.crank_to_anchor` em `ranges.json`, as receitas, `rituals/tracer.json`, `experiences/motion.json` e a opção `helpers.helpersWork`. As rodas sobre rodas têm `chalk.blocks_per_wheel` em `prices.json`, `contour.most_wheels` em `ranges.json` e `rituals/contour.json`. Um arquivo de Cifra aceita uma curva dele em texto. A leitura da curva, o ângulo e o que cada peça faz ficam fechados |
