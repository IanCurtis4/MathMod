# E9: matemagia como lógica

Adotada em 24/12/2026, com o transporte antes da lógica. Regras de origem: a E9 do `PLANO_MUNDO_MAGICO.md` e `docs/E5_CHALK_GLYPHS.md`. A rede guarda, leva, conta e fabrica itens, e quem manda nela é o giz.

## Primeira parte: ler os desenhos

`NetworkReading` lê um desenho que fala de matéria. Ele não muda nada no mundo: o que cada frase faz vem nas partes seguintes.

### Quem lê o quê

- Um desenho com um símbolo de rede é da rede, mesmo quando não dá para ler. `CircleReading` continua com todos os outros. **Uma exceção, desde a E11½, parte 2:** o Recado no meio de um desenho sem mais nenhum símbolo de rede, e sem Sinal nos cantos, é de um círculo comum e acorda outra Âncora (`docs/E5_CHALK_GLYPHS.md`).
- Uma contagem de criaturas aceita o Recado desde a E11½, parte 2. Ele não leva o número: só avisa a próxima Âncora quando há alguém. As outras medidas de criaturas continuam a virar marca ou sinal.

### Símbolos

| Pergunta | Símbolos |
|---|---|
| O quê | Matéria, Tudo, Líquido, Faísca, Resto |
| Onde | Aqui, Rede |
| Medida | Cheio, Trabalhando, Entropia |
| Vira | Recado |

**Matéria** guarda qual é o item, ou o grupo dele, com `#` na frente.

### Frases

Começam no canto de dois anéis, que diz o quê, e seguem o relógio.

| Figura | Perguntas, em ordem |
|---|---|
| Linha | o quê, para onde |
| Triângulo | o quê, para onde, quantos |
| Quadrado | o quê, onde, quantos, de quanto em quanto tempo |
| Pentágono | o quê, qual medida, onde, até quantos, vezes quanto |
| Hexágono | o que sai, quantos por vez, onde, do quê, quantos de cada, até ter quantos |

- **Canto vazio:** Rede para a linha, o triângulo e o pentágono, e Aqui para o quadrado e o hexágono. Uma quantidade vale 4 pontos. No hexágono, "do quê" vazio é a receita que o jogo conhece.
- **Quantidades:** só os pontos são oitavos de pilha. Quantos são pilhas. Cheio são oitavos do que cabe no lugar.
- **Depósito:** o quadrado de Tudo é o lugar que a rede guarda. Ele não tem número nem prazo.
- **Trabalhando** só mede Tudo, e só Aqui.
- **Um valor no lugar de uma quantidade:** um Sinete, ou um pentágono menor, nos cantos "quantos", "quantos por vez" e "até ter quantos".
- **Hexágono com dois itens:** eles ficam em cantos opostos, e a leitura poderia começar em qualquer um. O símbolo Aqui, dois cantos depois do que sai, resolve. Sem ele, o desenho é recusado.
- **Juntar:** até 3 frases. Pentágonos dividem o símbolo do meio, então só se juntam a outros pentágonos.
- **Figuras vazias** não dizem nada, porque matéria não tem direção para girar.

### Sinete

Uma estrela com um símbolo no meio é um nome. Dois iguais são o mesmo valor. Contam a estrela e o símbolo, e não o tamanho, o giro nem os pontos.

### Juízo

Até três círculos fora do meio, sem nenhuma linha reta além das estrelas dos sinetes. Cada círculo é uma condição. O lugar do resultado diz a operação.

- **O resultado** é um Sinal, um Recado ou um Sinete.
- **Valor:** de 0 a 8. Dentro de um círculo conta o valor dele, e fora conta o que falta para 8. Vale o menor. O mesmo resultado em vários lugares vale o maior.
- **De onde vem o valor de um círculo**, pelo que está no centro dele: nada é o fio que termina nele; um Sinete é o valor com aquele nome; uma matéria é o que a rede tem dela.
- **Pontos em volta da matéria** são pilhas, e a meta é essa. Sem pontos, basta uma unidade.
- **Arredondamento:** para baixo. O valor só chega a 8 com a meta cumprida, então o que falta nunca some.
- **Fora de todos os círculos**, o resultado precisa estar dentro de um círculo em volta da Âncora, que diz onde o desenho acaba.
- **Em cima da linha**, a menos de um quarto de bloco, não vale: ninguém saberia o lado.
- **Onde pôr:** em um Juízo, um símbolo pode ficar em qualquer ponto do desenho, mesmo sem giz.
- **Memória:** um Recado que volta para um dos círculos traz o valor da batida anterior.

### Classes

`Errand` (a frase), `Judgement` (os círculos e a conta), `Seal` (o nome) e `NetworkReading` (a leitura e os motivos de recusa). São Java puro, sem o jogo. Testes: `NetworkReadingTest`.

## Segunda parte: levar itens

### O Centro

- **Forma:** a do Altar de Correspondência (`structures/network.json`), com quatro pedestais iguais, de qualquer Tier. A Âncora não tem teorema, e o quadrado dela diz Tudo e Rede.
- **Tocar** acende ou apaga. Um gatilho de giz só acende. Acender é grátis.
- **Apaga sozinho** quando a estrutura, as testemunhas ou o desenho mudam. O que já foi pago fica.
- **Área:** 4 blocos por bloco do círculo de fora, vezes `range_scale`, até 64. Sem círculo, 32.
- **Mais de um Centro:** cada Folha e cada desenho é do Centro aceso mais perto que o alcança.

### O depósito

Os inventários que encostam na Âncora do Centro, e os que têm uma Folha com a cópia do quadrado dele. São no máximo 128, os mais próximos primeiro. As duas metades de um baú grande são um só. As Câmaras abertas na área também entram, até 8, e recebem antes dos baús. Um Nexus é um Centro maior, sem altar (as duas coisas na quinta parte de `E11_GREAT_RITUALS.md`).

### As frases

Só trabalham na área de um Centro aceso. O Centro faz todas elas uma vez por segundo, espalhadas nos 20 ticks, e no máximo 64.

| Figura | O que faz |
|---|---|
| Linha | leva até 64 itens por segundo |
| Triângulo | leva a quantidade escrita por segundo, até 64 |
| Quadrado | completa até a quantidade escrita e nunca tira o que sobra. Os pontos do último canto são os segundos entre duas conferências |

- **Aqui:** em uma Âncora, todo inventário que encosta nela. Em uma Folha, só a face em que está colada.
- **Destino:** é perguntado antes de o item sair, então nada fica no caminho. Um lugar cheio espera.
- **Primeiro** completa as pilhas que já existem.

### A Folha ritual

- Copia uma frase de uma Âncora, e pode copiar de novo por cima.
- Escrita, ela se cola antes de o bloco abrir a tela dele. Agachado, o uso é do bloco.
- Cai quando o bloco dela some, e guarda a cópia.
- Receita: 2 papéis, 1 giz e 1 fragmento de ametista dão 2 Folhas.

### O preço

1 Resto leva 512 itens dos desenhos no chão, ou 256 das Folhas (`network_items_per_unit` em `remainder.json`). Sai de uma Cisterna a até 4 blocos do Centro. Quem acende no modo criativo não paga.

### Classes

`NetworkCenter` (o que a Âncora lembra, a batida e o pagamento), `NetworkCenters` (os Centros acesos), `ErrandPost` (uma frase no mundo), `ItemPlace`, `ItemStore`, `Carrier` (o movimento), `ErrandReport` e `NetworkWords` (o que se diz ao jogador), `RitualSheetBlock` e `RitualSheetItem`. Testes: `NetworkGameTests`.

## Terceira parte: o Quadro

Um bloco de parede com uma tela (`network_board`). Serve para ver a rede e usar o depósito. Frase nova continua sendo trabalho de giz.

- **De quem é:** do Centro aceso mais perto que o alcança. Sem um, ele só diz isso.
- **Fora do altar:** perto da Âncora ele conta na simetria, como qualquer bloco, e o Centro apaga.
- **Itens:** em ordem de nome, para nada mudar de lugar enquanto a rede trabalha. Itens com outros dados, como um nome, são outro tipo. A procura olha o nome, o id e o mod, sem acentos.
- **Pegar e guardar:** clique pega uma pilha, o botão direito pega metade, e Shift manda para o inventário. Com um item no cursor, o clique guarda tudo e o botão direito guarda um. Shift no inventário também guarda.
- **À mão é grátis**, como em um baú aberto. O preço em Resto é só do que a rede leva sozinha.
- **Frases:** todas as da área, até 128, as mais próximas primeiro. Cada uma diz em poucas palavras o que faz (a frase inteira aparece com o cursor em cima), como foi a última batida e por que parou.
- **Desligar:** o Centro lembra, também depois de o mundo fechar. Esquece quando a frase some.
- **Mudar os pontos:** só da quantidade ("quantos"), ou do símbolo do meio em uma linha, de 1 a 8. Muda o desenho no chão ou na Folha.
- **Partes não carregadas:** as frases de lá não aparecem até o lugar carregar.
- **Permissões:** quem alcança o bloco usa, como um baú. Limitar ao dono do Centro fica para depois.
- **Receita:** 5 pedregulhos de ardósia, 2 fragmentos de ametista, 1 painel de vidro e 1 giz.

### Classes

`NetworkBoardBlock`, `NetworkBoardMenu` (o que o servidor conta e faz; o cliente só pede), `NetworkBoardPayload` e `NetworkBoardRequestPayload`, `ItemStock` (a contagem), `NetworkBoardScreen` e `StockList`. O servidor olha o depósito 4 vezes por segundo enquanto a tela está aberta, e manda só o que mudou. Testes: `NetworkGameTests.aBoardOpensTheStore` e `NetworkBoardTest`.

## Quarta parte: a Lógica

O pentágono e o Juízo não movem nada: uma vez por segundo, cada um diz um valor de 0 a 8. É grátis, e só vale na área de um Centro aceso. A lista faz o mesmo e está na quarta parte de `E11_GREAT_RITUALS.md`. São até 64 por Centro, além das 64 frases.

### A batida

- **Primeiro os valores, depois as frases.** Toda conta lê o que a batida anterior escreveu, e as frases leem os valores novos. Por isso um laço é memória, e nunca uma volta sem fim.
- **O que fica guardado:** o Centro salva os valores com o mundo. O de um desenho em um lugar não carregado fica como estava. Apagar o Centro esquece todos.

### Contar

- **Quantos:** o que há, vezes o último canto, dividido pela meta. O 8 só aparece com a meta cumprida.
- **Cheio:** cada espaço conta pelo que cabe nele daquele item, então 16 pérolas enchem um espaço.
- **Entropia**, desde 28/12/2026: o quanto as coisas estão misturadas, de 0 a 8. Só de itens, e sem meta. Veja a terceira parte de `docs/E15_MATERIA_ENERGIA_TEMPO.md`.
- **Trabalhando:** 8 quando um bloco encostado está aceso, como uma fornalha. A sexta parte diz como a rede olha os outros blocos.
- **Aqui** é o mesmo das frases: o que encosta na Âncora, ou a face da Folha.

### O que o valor vira

- **Sinal:** redstone na Âncora, de 0 a 15 (1 vira 2, 4 vira 8, 8 vira 15). Some até 2,5 segundos depois de o Centro parar.
- **Recado:** o fio que encosta na Âncora, quando o símbolo está nela, ou o que termina a até 1 bloco do símbolo.
- **O Sinal também segue pelo fio** que encosta na Âncora. Assim um Juízo se lembra do próprio Sinal sem um segundo símbolo.
- **Sinete:** todo Sinete igual da rede, e vale o maior.

### O fio

- É uma linha de blocos de giz, com até 128 de comprimento, na altura da Âncora.
- **Entra no círculo em cuja linha ele termina.** O que ele só atravessa não conta, porque um fio que sai do meio sempre cruza alguma linha. Um bloco sozinho é começo e fim.
- Vários valores no mesmo fio: vale o maior.
- Com a mão vazia, a linha diz o valor que traz.

### Mandar em uma frase

Um Sinete no canto "quantos" do triângulo ou do quadrado vale oitavos de uma pilha. Com 0 a frase espera. Um nome a que ninguém dá valor deixa a frase parada, e ela diz isso. Um pentágono menor no canto é contado na hora, sem esperar uma batida. A linha não tem quantidade, então o nome dela fica no meio do desenho (sexta parte).

### O que mudou nas telas

- A paleta oferece Cheio, Trabalhando e Recado. No centro de um círculo de Juízo, a Matéria pergunta quantas pilhas.
- O Quadro lista contagens e Juízos antes das frases, com o valor de agora, e também os desliga. Desligado, não dá valor nenhum.
- Agachado na Âncora: cada círculo, de onde vem o valor dele, e cada resultado.

### Classes

`LogicPost` (uma conta no mundo), `NetworkValues` (os valores, os fios e a memória), `ChalkLine` (a linha de blocos, que os gatilhos também usam) e `PostId`. Testes: `NetworkGameTests.aFarmStopsWhenTheStoreIsFull`, `aWireThatComesBackRemembers`, `aWireBringsAValue` e `aNameRulesAnErrand`.

## Quinta parte: as Receitas

O hexágono fabrica um item até a rede ter a quantidade do último canto. Trabalha uma vez por segundo, como as outras frases.

### Onde

- **Bancada** (a tag `c:player_workstations/crafting_tables`) e **Cortador de pedras**: do depósito para o depósito, na hora. O bloco só precisa estar ali.
- **Fornalha, Alto-forno e Defumador:** a rede põe por cima o que assar e tira por baixo o que ficou pronto. O que está dentro já conta para a meta. O combustível não é escolha dela: sem ele, a frase diz isso.
- **Outra máquina com inventário:** só com "do quê". A rede mantém ali dentro a quantidade de "quantos de cada", pela face da Folha, e tira o item por qualquer face.
- **Folha:** vale o bloco inteiro, seja qual for a face. Âncora: o primeiro bloco encostado que fabrica.

### A receita

- **Qual:** a primeira, em ordem de id, para a qual há tudo. Se nenhuma dá, a frase diz o que falta na que está mais perto. Com "do quê", só valem as receitas que usam aquilo.
- **Ingredientes:** entre os que servem, o que a rede tem mais. Itens com nome, encantamento ou desgaste nunca são gastos.
- **Receitas especiais**, como fogos e tinturas de armadura, ficam fora: elas não têm um resultado fixo.
- **O que sobra**, como baldes, volta ao depósito. O lugar para tudo é conferido antes de tirar qualquer coisa.
- **Encadear** não tem regra própria: cada item com a sua meta puxa os outros.

### Quantidades e preço

- **Quantos por vez:** o máximo por segundo na bancada, ou dentro da fornalha. Vazio é meia pilha. No máximo 64. O que uma receita dá não se divide, então pode passar um pouco da meta.
- **Meta por valor:** um Sinete ou um pentágono menor em "quantos por vez" ou em "até ter quantos". Com 0, espera.
- **Preço:** cada item que entra e cada um que sai conta, com os mesmos 512 e 256 por Resto.

### Pedidos

No Quadro, os pontos mudam a meta. "Pedir" soma um oitavo de pilha (Shift, uma pilha; Ctrl esquece), até 999. O Centro lembra com o mundo, faz mesmo com a meta cumprida, e desconta o que fica pronto.

### Classes

`Maker` (a fabricação), `Purse` (o pagamento) e `ErrandReport` (os motivos, com o nome do que falta). Testes: `NetworkGameTests.aTableMakesWhatIsMissing`, `whatIsMadeIsNeverLost` e `aMachineGetsWhatItNeeds`.

## Sexta parte: líquidos, energia, blocos e vazão

As mesmas figuras levam o que não tem pedaços, mudam blocos e controlam a própria velocidade.

### Líquido, Faísca e Resto

| Símbolo | Uma "pilha" | Um ponto | Equivale a 1 item |
|---|---|---|---|
| Líquido | 8000 mB | 1 balde | 125 mB |
| Faísca | 64 000 FE | 8000 FE | 1000 FE |
| Resto | 64 | 8 | 1 |

- **Uma pilha** é também o máximo de uma frase por batida.
- **Qual líquido:** o símbolo sozinho vale para qualquer um. Desenhado com um balde cheio na outra mão, guarda aquele.
- **Faísca nunca vira Resto**, ou qualquer gerador substituiria um Gnômon.
- **Depósito:** o quadrado de Tudo guarda itens, tanques, baterias e Cisternas. "Tudo" em uma frase continua a ser só itens.
- **Prensa e Âncora** encostadas no Centro não viram depósito sozinhas, só com uma Folha.
- **Caldeirões** só dão e recebem tudo de uma vez, então uma parte menor espera.
- **No Quadro** aparecem antes dos itens, e não saem com o cursor.

### A vazão

Um símbolo no meio do desenho vale para todas as frases dele.

- **Tempo:** uma vez a cada tantos segundos.
- **Impulso:** tantas vezes por batida, até 8 x 64, pelo dobro do preço.
- **Sinete:** oitavos da vazão. Com 0, espera. Manda também em uma linha.
- **Sem pontos** são 4. O canto "de quanto em quanto tempo" do quadrado vence o Tempo do meio.
- O quadrado do depósito não aceita nenhum. O Impulso não vale para mudar blocos.

### Mudar um bloco

"O quê" é Sinal ou Trabalhando, em uma linha (8 de 8) ou em um triângulo, sempre com Aqui. É grátis.

- **Sinal:** redstone na Âncora ou na Folha, que alimenta o bloco dela como um botão. Dura 50 ticks depois da última batida.
- **Trabalhando:** abre, acende ou afina os blocos da tag `mathmod:network_obeys`: portas, alçapões, portões, velas, fogueiras, lâmpadas de cobre e blocos musicais (3 tons por ponto).
- **Âncoras Rúnicas** também obedecem: começam quando o valor passa a ser sim, e apagam com 0. O Centro de uma rede não escuta, porque não poderia acordar sozinho.

### Ler um bloco

- **Sinal, Quantos, Aqui:** o que um comparador diria, ou a redstone que passa ali. De uma Âncora, lê o sinal que ela manda, e não o estado que o comparador mostra (E11½). De 0 a 15 vira de 0 a 8, e qualquer sinal vale ao menos 1.
- **Tudo, Trabalhando, Aqui:** também o suporte de poções, o fabricador, a Prensa, e os blocos de outros mods com uma propriedade como `active` ou `running`.
- **Uma propriedade em arquivo vem antes** (`docs/VERBOS.md`): as plantações da tag `minecraft:crops` dizem o quanto cresceram, e um pacote pode acrescentar outros blocos, para ler ou para mudar.
- **Recado em uma placa:** a Folha de uma contagem colada em uma placa sem cera escreve o nome, a quantidade e o valor.

### Blocos com inventário

- **Prensa:** entra por qualquer lado, sai do mesmo jeito, e prensa um item por segundo. À mão continua na hora.
- **Âncora:** 5 pilhas de oferendas. O pagamento sai do chão, depois dela, e por fim da Cisterna.
- **Pedestal:** só uma Folha o alcança. Um funil não tira a testemunha de um ritual.
- Todos soltam o que têm quando quebram.

### Classes

`Substance`, `Vessel` e `Pourer` (o que não tem pedaços), `BlockWork` (ler e mudar blocos), `RedstoneSpeaker` e `WitnessPressBlockEntity`. Testes: `NetworkGameTests` e `WitnessPressGameTests.aPressWorksByItself`.

## Sétima parte: a rede grande

Três Centros em triângulo viram uma rede só.

### O triângulo

- **A linha:** ao lado do quadrado do Centro, uma linha com Tudo em uma ponta e Olhar na outra. É a da Triangulação, com Tudo no lugar de Eu.
- **O alcance:** cada ponto do Olhar vale 16 blocos na Superfície, vezes a escala da dimensão, até 256. Sem pontos são 4. Vale o menor dos dois lados.
- **A forma:** nenhum ângulo com menos de 30°, visto de cima, como em `Survey`.
- **O catalisador** dos pedestais separa redes vizinhas.
- **Crescer:** entra quem fecha um triângulo com dois que já estão na rede. Dois Centros sozinhos não se unem.
- **Só o que está aceso e carregado conta.** Nada é salvo, e nenhum chunk é mantido. Quando um Centro dorme, os triângulos dele se abrem em até 2 segundos.

### O que é de todos

- **O depósito**, até 512 inventários: primeiro os da própria área, depois os dos Centros mais próximos.
- **Os Sinetes.** Vale o maior valor entre as áreas. O de outra área pode chegar uma batida depois.
- **O Quadro:** mostra os itens e as frases de todas as áreas, até 128 frases, primeiro as da área dele.
- **O Resto:** um Centro usa a própria Cisterna, e depois as dos outros.

### O que é de cada Centro

As frases (64), as contagens (64), o crédito já pago e os fios de giz. Cada lugar pertence ao Centro aceso mais próximo que o alcança. Unir é grátis, e a distância não muda o preço.

### Classes

`NetworkReading.sight` (a linha), `NetworkCenters.joined` (quem está na rede) e `NetworkCenter.join` (o depósito e os nomes). Testes: `NetworkReadingTest.aLineBesideTheStoreJoinsCenters` e `NetworkGameTests.aTriangleOfCentersIsOneNetwork`.

## Oitava parte: sentir e recolher

É a terceira parte da E11½. A rede percebe quem está perto e o céu, e apanha o que está solto no chão. Com isso, uma porta e uma luz funcionam sem redstone.

### Sentir quem está perto

- **O desenho:** um pentágono com Rol, Criaturas ou Criaturas hostis no canto de *o quê*. Dois cantos depois, *onde*: **Aqui** são 4 blocos, e **Rede** é a área inteira do próprio Centro.
- **O valor** vai de 0 a 8. Um só ser já vale 8. Os pontos de Quantos no canto de *até quantos* dizem com quantos o valor é 8.
- **Criaturas** nunca contam jogadores.
- **Um pentágono sozinho precisa dizer Aqui ou Rede.** Sem essa palavra, ele continua sendo o círculo de sempre, e os desenhos antigos não mudam. Dentro de outra figura não precisa.

### Quem é visto, e por quem

- Uma pessoa só é sentida se **assinou um Rol dentro da área**. Quem apaga o nome deixa de ser sentido.
- Quem está invisível ou é espectador nunca é sentido.
- A rede diz só um número de 0 a 8. Nunca diz quem é, nem onde está. Quem lê o número é quem olha o desenho, e o que a rede manda abrir ou acender. Com um Rol de uma pessoa só, o número diz que ela está ali: por isso vale a assinatura.
- A opção do servidor sobre magia automática em pessoas não muda isto: sentir não age em ninguém. Se o número começar um círculo que age em pessoas, a opção vale para esse círculo.
- Assinar um Rol já feito passa a permitir as duas coisas: ser sentido e ter apanhado o que joga. A tela do Rol diz isso.

### Sentir o céu

Grupo novo na paleta, **Céu**. Só vale no canto de *o quê* de um pentágono, e sempre fala do lugar do desenho.

| Símbolo | Valor |
|---|---|
| Claridade | A luz do céu ali: 8 ao meio-dia ao ar livre, 0 à noite ou sob um teto. Tochas não contam, para uma luz não se apagar sozinha |
| Noite | 0 de dia, cresce depois do pôr do sol, 8 à meia-noite, 0 ao nascer do sol |
| Chuva | 4 com chuva ou neve, 8 com trovoada, 0 onde nunca chove |

No Nether e no End não há céu, e o desenho diz isso.

Desde 28/12/2026, *Calor* e *Ordem* entram do mesmo jeito, em qualquer dimensão ("Leituras do lugar", em `docs/E5_CHALK_GLYPHS.md`).

### Abrir e acender

Um triângulo com Trabalhando no canto direito, Aqui no esquerdo, e o pentágono no canto de *quantos*. Manda em portas, alçapões, portões, velas, fogueiras e lâmpadas de cobre encostados na Âncora. A lâmpada de redstone fica de fora, porque só obedece a redstone.

### Apanhar do chão

- **O desenho:** um círculo em volta da Âncora, que diz até onde; dentro dele um triângulo com *o quê* (Tudo ou um item); e **Aqui na Âncora**, no meio. O que está solto vai para o depósito. Sem o círculo, o desenho diz o que falta.
- **Com uma linha que sai do círculo** (*Aqui* e *Refinar* nela), apanhar e contar criaturas valem na linha inteira: `docs/CAMINHOS.md`.
- **Alcance:** até 2 blocos acima do chão da Âncora.
- **Preço:** 1 por item, como em outra frase. O que não coube não é pago.
- **Só no chão.** Uma Folha não guarda o círculo, e por isso recusa a cópia.

O que fica no chão, sempre:

- o que caiu há menos de 5 segundos;
- o que uma pessoa jogou, se ela não assinou um Rol da área. Quem assinou lê um aviso com o que foi levado;
- o que caiu na morte de um jogador;
- o que está perto de outra Âncora que pode gastá-lo como oferenda;
- o que outro mod marcou para não ser puxado;
- o que não cabe, e tudo quando falta Resto.

O item só sai do chão quando o depósito já confirmou que cabe. Nada fica no caminho.

### Custo e limites

- **Sentir é grátis.** A área é contada uma vez por batida para cada símbolo, mesmo com muitos desenhos. *Aqui* olha só 4 blocos.
- **De equilíbrio, com nome:** `Senses.NEAR`, `Senses.RAIN`, `LooseItems.REST_TICKS` e `LooseItems.HEIGHT`. São pontos de partida.
- **De segurança:** `LooseItems.MOST_STACKS`, 64 pilhas por batida em cada desenho, e os 64 itens por batida de toda frase.

### Escolhas

- *Aqui* no **meio** quer dizer "do chão". Nos cantos, ele já era o bloco encostado.
- A hora é a Noite, de 0 a 8, e não as horas do relógio: serve para luzes sem conta nenhuma.
- Em uma rede unida, *Rede* é só a área do próprio Centro.
- Um símbolo do céu ou de seres não entra direto no meio de um Juízo. Para inverter, usa-se o Sinete.

### As oito perguntas

1. **Onde se vê primeiro:** hoje, no guia 3D e na paleta. No mundo, nas ruínas e nas aldeias, que são as partes 4 e 5.
2. **Que tradição, que problema:** quem guardava uma casa sem ficar acordado, e quem não queria perder a colheita no chão.
3. **Como quebra:** sem o Centro ou sem um símbolo, o desenho para. A porta e a luz ficam como estavam. A forma da ruína fica para a parte 4.
4. **O que o lugar muda:** o céu, o teto, o clima e a dimensão. Ela não deixa marca nova no lugar.
5. **O que a acorda:** a rede, uma vez por segundo.
6. **Quem paga:** sentir é grátis. Apanhar gasta o Resto da Cisterna do Centro.
7. **O que ela diz:** a cor do símbolo no chão, a frase da tela com o motivo e o próximo passo, e o aviso a quem jogou o item.
8. **O que a impede:** o depósito cheio, a falta de Resto, e a assinatura, que se apaga quando a pessoa quiser.

### Limites conhecidos

- O jogo junta duas pilhas iguais no chão e só lembra quem jogou a maior. Uma pilha pequena de quem não assinou pode ir junto. O manual avisa.
- O que cai de um bloco quebrado não tem dono para o jogo. Depois de 5 segundos, vai para a rede.
- O Gnômon olhava a chuva do mundo inteiro. A parte 4 o fez olhar a do lugar (`docs/E11M_RUINS.md`).

### Classes

`Senses` (o que se sente), `LooseItems` (o que está solto, como um inventário que só dá), `ErrandPost.gather` e `NetworkReading`. Testes: `NetworkReadingTest`, `SkyGameTests` e `SenseGameTests`, que faz as três lições clique a clique e uma corrente começada por uma rede. Capturas: grupo `senses`.

**Manter a Ordem (29/12/2026):** um quadrado com *Ordem* e *Aqui* sobe a Ordem do lugar enquanto a rede paga. Regras em *Lugares em ordem*, em `docs/E5_CHALK_GLYPHS.md`.
