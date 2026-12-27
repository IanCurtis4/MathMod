# E7: rituais

Regras de origem: `docs/W0_WORLD_LAYER_DECISIONS.md` e a E7 do `PLANO_MUNDO_MAGICO.md`. O talismã diz o quê, o lugar diz quanto: um ritual pega uma magia que já existe e a mantém em uma escala que uma pessoa não alcança.

## Altar de Correspondência (E7.1)

O círculo de giz (`docs/E5_CHALK_GLYPHS.md`) continua sendo a fórmula. O altar não tem tela nem linguagem própria: ele lê o mesmo quadrado e aumenta a escala.

### Forma

- **No meio**, uma Âncora rúnica sem teorema e um círculo em que todas as frases são quadrados com estados que duram. Cura e purificação agem na hora, então um círculo com elas continua agindo uma vez.
- **Em volta**, uma estrutura (`docs/E6_STRUCTURES.md`) com quatro lados iguais, peso 16 e quatro Pedestais de testemunho a um quarto de volta um do outro. A regra é `data/mathmod/mathmod/structures/correspondence.json`. A área segue a dimensão, como nos altares da Mesa.
- **Nos pedestais**, o mesmo catalisador nos quatro, do Tier da magia ou maior. Dois estados no mesmo círculo já pedem Tier III. A simetria vale também para o que os pedestais seguram. Os testemunhos não se desgastam.
- **O altar existe** a partir do momento em que há quatro pedestais assim. Com menos, o círculo age uma vez, como sempre. Com quatro e algo faltando, a Âncora recusa sem gastar nada.

### Acender e apagar

- Tocar a Âncora acende, e tocar de novo apaga. Um gatilho de giz só acende.
- Tocar um altar incompleto diz no chat o que falta e marca os lugares, com as mesmas mensagens da Mesa. A linha acima da barra de itens fica livre, porque o chat a cobriria.
- Agachar e tocar mostra o limite da área no ar, o alcance e os minutos pagos.
- **A Âncora brilha** enquanto o altar trabalha, com nível de luz 12, e fica escura quando ele apaga ou espera pagamento. Assim se vê de longe em que estado ele está.
- **Apaga sozinho** se a estrutura ou os testemunhos mudarem, conferidos a cada 5 segundos. O tempo pago fica guardado.
- **Apaga e perde o tempo pago** se o que o círculo diz mudar, ou se a Âncora receber um teorema. Giz que não muda a leitura não conta.

### Área

- Um bloco de raio no desenho vale 4 no mundo, vezes o `range_scale` da dimensão, até 64 blocos. Sem círculo de fora, o desenho conta como raio 8, ou seja, 32 blocos. O círculo de dentro marca onde a área começa, na mesma escala.
- "Eu" é todo jogador na área. Criaturas e criaturas hostis são as 8 mais próximas, o limite de uma prova.
- Cada estado é renovado quando faltam 2 segundos, e a visão noturna quando faltam 11, para a tela não piscar. A absorção só volta depois do tempo escrito, mesmo que os corações acabem antes.
- Quem sai da área fica com o estado pelo tempo escrito no quadrado.

### Preço

- Acender custa o mesmo que o círculo: ametista ou materiais da cor jogados perto, ou Resto de uma Cisterna. O que as runas gastam, como o Sal vital, é pedido só ao acender.
- Um pagamento dura **20 vezes o tempo escrito** no quadrado. Com dois estados, vale o que acaba antes. Esse tempo só corre enquanto há alguém que o altar sirva na área.

| Círculo para "eu" | Preço | Um pagamento dura |
|---|---|---|
| Velocidade, nível 1, 30 s | 3 pontos | 10 min |
| Velocidade, nível 1, 60 s | 4 pontos | 20 min |
| Velocidade, nível 2, 60 s | 6 pontos | 20 min |

- Quando o tempo acaba, o altar paga de novo sozinho, só os pontos. Se não puder, espera, com a Âncora escura, e tenta a cada 5 segundos.
- A Cisterna alcança 4 blocos e conta como bloco do altar. Ela fica embaixo do piso, ou são quatro.
- Quem acende no modo criativo não paga, nem depois.

### Por dentro

- O efeito é o do círculo: cada frase vira a mesma prova de sempre, com o alvo escolhido pelo altar (`ProgramExecutor.keep`). Uma dimensão que proíbe a magia também a proíbe no altar.
- O estado do altar fica salvo na Âncora: aceso, minutos pagos, se espera pagamento e se apagou sozinho.
- Classes: `KeptCircle` (escala e duração), `Witnesses` (os pedestais), `RitualAltar` (o que está em volta) e `CorrespondenceRitual` (o que a Âncora lembra e faz a cada segundo). `Ritual` diz qual ritual o círculo pede.

### Onde se aprende

- Manual: categoria Rituais, entrada Correspondência, com um exemplo que pode ser projetado no mundo.
- Manuscrito: "Os quatro testemunhos", dos Compositores de correspondências, em baús de cartógrafo e na casa do Matemágico, ou comprado no nível 4. Ele conta a origem do altar. Não é preciso lê-lo para montar um.

## Triangulação (E7.5)

Três Âncoras em triângulo formam uma rede de viagem. A fórmula é a linha de giz que leva quem toca até onde olha: um traço com "Eu" em uma ponta e "Olhar" na outra. Sozinha ela alcança 8 blocos. Em um triângulo, ela leva de um canto ao outro.

### A estação de cada canto

- **No meio**, uma Âncora rúnica sem teorema e um círculo com essa linha e mais nada.
- **Em volta**, uma estrutura (`docs/E6_STRUCTURES.md`) que meia-volta deixa igual, com peso 8 e dois Pedestais de testemunho, um de frente para o outro. A regra é `data/mathmod/mathmod/structures/triangulation.json`. A área segue a dimensão.
- **Nos pedestais**, o mesmo catalisador nos dois. A linha é de Tier I, então qualquer catalisador serve. Ele não se desgasta.
- Com menos de dois pedestais assim, a linha leva a 8 blocos, como sempre. Com os dois e algo faltando, a Âncora recusa sem gastar nada e diz o que falta.

### O triângulo

- **Marcar** o canto é tocar a Âncora com a estação pronta. Três cantos marcados fecham um triângulo quando cada lado cabe no alcance das linhas das duas pontas e **cada ângulo tem 30° ou mais**. Em um triângulo fino, um erro pequeno de ângulo vira um erro grande de distância, e por isso agrimensores também o evitam.
- **Alcance:** cada bloco que a linha diz vale 8 no mundo, vezes o `range_scale` da dimensão, até 256.

| Pontos no Olhar | A linha diz | Lado na Superfície | Preço |
|---|---|---|---|
| nenhum, ou 4 | 8 blocos | 64 blocos | 3 pontos |
| 1 | 2 blocos | 16 blocos | 3 pontos |
| 6 | 12 blocos | 96 blocos | 4 pontos |
| 8 | 16 blocos | 128 blocos | 5 pontos |

- Só contam as distâncias no mapa. A altura é livre.
- Todos os cantos têm o mesmo catalisador. Outro catalisador faz outra rede, mesmo no mesmo lugar.
- Um quarto canto que fecha outro triângulo com dois da rede a aumenta.
- As Âncoras de um triângulo fechado **brilham**, e faíscas saem de cada uma na direção de até quatro outras. Agachar e tocar mostra o mapa da rede no ar e a distância de cada canto. Se o triângulo não fecha, a Âncora diz por quê: faltam cantos, um lado é longo demais ou um ângulo é pequeno demais.

### A viagem

- Tocar uma Âncora marcada leva ao canto **para onde o jogador olha**, o mais próximo da direção do olhar, até 45° dela. Um gatilho de giz faz o mesmo com quem pisa nele. Quem chega em cima de outro gatilho não volta na hora: precisa sair dele e pisar de novo.
- O jogador chega ao mesmo lugar em volta da outra Âncora. Se ali não houver chão, espaço ou segurança, chega ao lugar livre mais próximo, até 4 blocos dela. Sem nenhum, a viagem é recusada.
- O outro canto é conferido na hora: a Âncora, a linha, a estrutura e os testemunhos. Se algo caiu, ele sai da rede, e ninguém viaja nem paga.
- **Pedaços carregados:** o plano pedia cantos já carregados. Com lados de 64 blocos ou mais, o destino quase nunca estaria. A viagem carrega o outro canto por um momento, como um portal, e nada fica carregado depois.
- **Com *Selo* no lugar de "Eu"** (27/12/2026), a mesma linha leva os blocos selados em volta da Âncora, e a pessoa fica. As regras estão na sexta parte de `docs/VERBOS.md`.

### Preço

- **Marcar** custa o mesmo que a linha, com a Pérola de Ender, uma vez só por Âncora.
- **Cada viagem** custa só os pontos da linha, pagos no canto de onde se sai: ametista ou materiais da cor jogados perto, ou Resto de uma Cisterna.
- Toda recusa é grátis. No modo criativo nada é cobrado.

### O que desfaz

- A estrutura ou os testemunhos mudam: o canto sai da rede, conferido a cada 5 segundos. Marcar de novo não custa nada.
- O que a linha diz muda, ou a Âncora recebe um teorema: o canto se perde, e marcar volta a custar.
- A Âncora é quebrada: o canto sai na hora.

### Por dentro

- Os cantos de cada dimensão ficam salvos em `TriangulationNet`, para uma Âncora conhecer as que não estão carregadas. A Âncora só guarda se já foi paga.
- Classes: `SightLine` (o alcance), `Survey` (a geometria, sem o jogo), `TriangulationNet` (onde estão os cantos) e `TriangulationCorner` (marcar, viajar e o que a Âncora diz). `RitualAltar` e `Witnesses` são os mesmos do Altar de Correspondência.
- Uma dimensão que proíbe a magia da linha também proíbe marcar e viajar.

### Onde se aprende

- Manual: categoria Rituais, entrada Triangulação, com um exemplo que pode ser projetado no mundo.
- Manuscrito: "Três lados do caminho", dos Medidores de horizonte, em baús de cartógrafo e na casa do Matemágico, ou comprado no nível 3. Não é preciso lê-lo para montar uma rede.

## Coro Harmônico (E7.3)

Quatro Blocos musicais afinados em volta de uma Âncora reforçam os empurrões medidos por uma onda. O Altar de Correspondência aumenta a área e o tempo, a Triangulação aumenta a distância, e o Coro aumenta a **força**.

### Forma

- **No meio**, uma Âncora rúnica sem teorema e um círculo em que todas as frases são triângulos com uma Onda no canto que pergunta quanto. É o seno acumulado entre duas partes de uma volta (`docs/E5_CHALK_GLYPHS.md`).
- **Em volta**, uma estrutura (`docs/E6_STRUCTURES.md`) com quatro lados iguais, peso 16 e quatro Blocos musicais a um quarto de volta um do outro. A regra é `data/mathmod/mathmod/structures/choir.json`. A área segue a dimensão.
- **As vozes** ocupam o lugar dos testemunhos: não há pedestais nem catalisador. Cada bloco precisa de ar em cima, como no jogo, ou fica abafado. O bloco embaixo muda só o instrumento.
- Com menos de quatro blocos assim, o círculo empurra como sempre. Com quatro e algo faltando, a Âncora recusa sem gastar nada.

### O acorde

Um Bloco musical tem 25 notas, de meio em meio tom. Duas notas combinam quando a razão entre elas é de números pequenos, até o arredondamento do próprio bloco (menos de 1%):

| Toques de diferença | Razão | A voz soma |
|---|---|---|
| 12, 19, 24 | 2:1, 3:1, 4:1 | 1 |
| 7, 16 | 3:2, 5:2 | 1/2 |
| 5, 9, 17, 21 | 4:3, 5:3, 8:3, 10:3 | 1/3 |
| 4 | 5:4 | 1/4 |
| 3, 8, 15, 20 | 6:5, 8:5, 12:5, 16:5 | 1/5 |

- **Afinado:** as quatro notas são diferentes, e cada par combina.
- **Força:** uma voz na razão p:q com a mais grave encontra a crista dela a cada q ondas, e por isso soma 1/q. A mais grave soma 1. A força é a soma das quatro.
- São 480 acordes, de 1,6 até **4 vezes**. O máximo é a série harmônica 1:2:3:4, nos toques 0, 12, 19 e 24. O acorde maior (0, 4, 7, 12) dá 2,75, e o menor (0, 3, 7, 12), 2,7.
- **Afinar:** a Âncora procura o acorde que muda menos blocos e, depois, com menos toques. O chat diz quantos toques faltam em cada voz.

### Cantar

- Tocar a Âncora, ou pisar em um gatilho de giz, faz os quatro blocos soarem e o círculo agir uma vez.
- A força multiplica o que a onda diz. O limite de um empurrão sobe de 1,5 (jogador) e 1 (criaturas) para **3,75**. O jogo não informa a um jogador velocidades acima de 3,9.

| Para cima, com meia onda e 4 pontos | Força | Altura |
|---|---|---|
| Sem Coro | 1,05 | 6 blocos |
| Acorde maior | 2,88 | 37 blocos |
| Série harmônica | 3,75 (limite) | 57 blocos |

- **Queda:** um jogador lançado pelo Coro só se machuca pelo que cair abaixo do lugar de onde saiu, como com uma carga de vento. Criaturas não têm essa proteção.
- **A área não muda:** valem os círculos do desenho e as 8 criaturas mais próximas.
- **Talismãs:** quem lança, de dentro da área da estrutura, um talismã que empurra com Seno ou Cosseno recebe a mesma força. Dos teoremas prontos, são Passo harmônico e Salto por quadratura. Só conta a onda que mede o empurrão, e não uma que escolha alvos.
- A Âncora **brilha** enquanto o Coro está afinado, conferido a cada 5 segundos. Agachar e tocar mostra a força e a razão de cada voz.

### Preço

- Cada uso custa o mesmo que o círculo, qualquer que seja o acorde. Um empurrão para cima custa de 6 a 10 pontos em "eu" e de 14 a 23 em criaturas.
- Um talismã paga só o preço dele. Toda recusa é grátis. No modo criativo nada é cobrado.

### Por dentro

- Classes: `Voices` (o acorde, sem o jogo), `HarmonicChoir` (o que a Âncora faz e diz) e `Waves` (se uma onda mede um empurrão). `Testimony` é o que `Voices` e `Witnesses` têm em comum, e `RitualAltar` lê os dois.
- A força entra em `ProgramExecutor`, no próprio empurrão. O grafo da prova e o preço não mudam.
- Nada é salvo: a primeira batida depois de carregar confere o Coro de novo.

### Onde se aprende

- Manual: categoria Rituais, entrada Coro Harmônico, com um exemplo que pode ser projetado no mundo.
- Manuscrito: "A corda dividida", dos Coletores de médias, em baús de cartógrafo e na casa do Matemágico, ou comprado no nível 3. Ele dá a pista do acorde mais forte. Não é preciso lê-lo para montar um Coro.

## Gnômon de Eratóstenes (E7.4)

Um Gnômon mede a sombra em duas horas do dia, e a Âncora calcula com ela uma viagem por cima do horizonte. A Triangulação leva depressa entre três lugares conhecidos. O Gnômon leva longe, para um lugar onde ninguém esteve, e só de ida.

### Forma

- **No meio**, uma Âncora rúnica sem teorema e a linha de giz de "Eu" a "Olhar", com **dois círculos em volta do Olhar**, cada um com uma volta. São duas horas do sol, a menor no círculo de dentro (`docs/E5_CHALK_GLYPHS.md`).
- **Em volta**, uma estrutura (`docs/E6_STRUCTURES.md`) com o leste igual ao oeste, peso 8 e um Gnômon. A regra é `data/mathmod/mathmod/structures/gnomon.json`. A simetria é a do caminho do sol, e por isso um Gnômon sozinho fica na linha norte-sul da Âncora.
- **O Gnômon** ocupa o lugar dos testemunhos: não há pedestais nem catalisador. Ele precisa de céu aberto em cima.
- Sem Gnômon na área, a linha leva a poucos blocos, como sempre. Com um Gnômon e algo faltando, a Âncora recusa sem gastar nada.

### As duas horas

As voltas contam desde o nascer do sol, em oitavos de uma volta inteira:

| Volta | Hora | `/time set` | Sombra |
|---|---|---|---|
| 1/8 | Meio da manhã | 2213 | Do tamanho da haste, para oeste |
| 1/4 | Meio-dia | 6000 | Nenhuma |
| 3/8 | Meio da tarde | 9787 | Do tamanho da haste, para leste |

- Com 0 ou 1/2 o sol está no horizonte, e a sombra não tem fim. O círculo diz isso e não é lido.
- **A Âncora mede sozinha** quando o sol chega à hora, se a estrutura estiver de pé e não chover nem nevar **no lugar dela**: em um deserto ela mede mesmo com chuva no resto do mundo. Uma nota toca, e um aviso aparece para quem está a até 16 blocos.
- **A marca fica guardada na Âncora**, mesmo que o círculo mude. Só quebrar a Âncora a apaga.
- A tolerância é de 9 segundos para cada lado. Se o tempo saltar, como ao dormir, a hora perdida não conta.
- A sombra aparece no chão até a segunda medida, e as pontas medidas ficam acesas. Onde o sol não anda, como no Nether e no End, não há medida.

### A conta

A parte da volta entre as duas horas diz quantas vezes a linha cabe na volta inteira. Cada bloco da linha vale 8 no mundo, como na Triangulação.

| Entre as horas | Vezes | Viagem sem pontos no Olhar | De 1 a 8 pontos |
|---|---|---|---|
| 1/4 de volta (manhã e tarde) | 4 | 256 blocos | 64 a 512 |
| 1/8 de volta (meio-dia e uma das outras) | 8 | 512 blocos | 128 a 1024 |

O alcance é multiplicado pelo `range_scale` da dimensão, até **1024** blocos.

### Viajar

- Tocar a Âncora, ou pisar em um gatilho de giz ligado a ela, leva o jogador na direção do olhar. A altura do olhar não conta.
- O outro lado é carregado por um momento, como em um portal. Se demorar, a Âncora avisa, e o jogador espera a até 4 blocos de onde tocou, por no máximo 15 segundos. Quem se afasta não viaja e não paga.
- A chegada é no chão com céu aberto mais próximo, a até 8 blocos do ponto medido e sem lava. Se só houver água, é na superfície dela. Sem lugar, a viagem é recusada.
- Também é recusada a viagem que passa da borda do mundo.

### Preço

- Medir é grátis. Cada viagem custa os pontos da linha, tantas vezes quanto ela cabe na volta, e **uma Pérola de Ender**: de 12 a 20 pontos com 1/4 de volta, e de 24 a 40 com 1/8.
- Agachar e tocar a Âncora mostra o preço da viagem no lugar do da linha. O pagamento é conferido ao tocar e cobrado só na partida. Toda recusa é grátis. No modo criativo nada é cobrado.

### Epifania

Na primeira vez que alguém toca a Âncora com a medida pronta, aprende o que o manuscrito "O horizonte rotacionado" ensina: as runas de rotação e o teorema do quarto de volta. Quem mediu um ângulo sabe o que é uma volta.

### Por dentro

- Classes: `SunLine` (o que o círculo pede), `Sunlight` (onde está o sol, sem o jogo), `Needle` (o Gnômon da estrutura), `EratosthenesGnomon` (o que a Âncora faz e diz) e `Journey` (o que as viagens têm em comum com a Triangulação).
- A Âncora salva só as horas medidas. Uma viagem que espera pelo outro lado não é salva.
- O ritmo em que o Gnômon gera Resto não muda com a hora do dia. Isso segue aberto na E4.5.

### Onde se aprende

- Manual: categoria Rituais, entrada Gnômon de Eratóstenes, com um exemplo que pode ser projetado no mundo.
- Manuscrito: "O poço ao meio-dia", dos Medidores de horizonte, em baús de cartógrafo e na casa do Matemágico, ou comprado no nível 3. Não é preciso lê-lo para medir.

## Torno de Cavalieri (E7.6)

Cavalieri via um sólido como uma pilha de fatias. O Torno constrói assim: o giz diz a forma da fatia, um molde de blocos diz o tamanho dela em cada altura, e a peça sobe em volta da Âncora.

### Forma

- **No meio**, uma Âncora rúnica sem teorema e um desenho de giz **sem símbolos**. Os outros rituais leem uma frase. Este lê só a figura.
- **Em volta**, uma estrutura (`docs/E6_STRUCTURES.md`) com o leste igual ao oeste, peso 16, um Cortador de pedras e um baú, barril ou caixa de shulker (tag `mathmod:lathe_stores`). A área é de 4 blocos para cada lado e até **9 camadas**, para caber o molde. O molde conta no peso, e a estrutura conta só até onde ele acaba. A regra é `data/mathmod/mathmod/structures/lathe.json`.
- **O Cortador de pedras** ocupa o lugar dos testemunhos. Sem ele, um desenho sem símbolos não diz nada, como antes.

### A fatia

- A figura de fora, em volta da Âncora, é a borda: círculo, polígono ou estrela. Duas figuras iguais que se cruzam se somam, como na estrela de seis pontas.
- A figura menor seguinte é um **furo**, que atravessa a peça de cima a baixo e cresce junto com ela, sempre na proporção da fatia mais larga. Um terceiro tamanho não tem sentido, e o Torno recusa.
- O círculo que passa pelas pontas de uma figura só ajudou a traçá-la, e não conta.
- **Da Âncora até as pontas, cada bloco é uma vez o molde.** Com raio 2, a peça é 2 vezes maior que ele em todas as direções.

### O molde

- É metade do perfil, em blocos, em pé sobre a Âncora, que é o eixo. Fica ao norte ou ao sul, logo acima do chão, na linha onde a estrutura se espelha. Dois lados diferentes são recusados.
- **Acaba na primeira camada vazia.** O que está mais alto já é a peça, e por isso uma cúpula pronta não é lida como parte do próprio molde. A Âncora guarda a altura em que a peça passou a cobrir o molde, e a esquece quando esse lugar fica vazio.
- Cada bloco vira um anel do mesmo material, e um vão no molde vira um vão na peça. Escadas e troncos giram de quarto em quarto de volta.
- Servem blocos inteiros, lajes (a dupla gasta duas), escadas, muros, cercas e painéis. Não servem blocos que caem, que guardam algo ou que nenhum item coloca.
- A peça tem até **32 blocos de raio e 64 de altura**.

### Girar

- Tocar a Âncora gira, e tocar de novo para. O Torno põe até **64 blocos por segundo**, da fatia de baixo para cima e no sentido do relógio, com os blocos do baú. A Âncora brilha enquanto isso.
- Se faltar bloco ou pagamento, se houver alguém no lugar de um bloco ou se uma parte estiver em um pedaço do mundo que não está carregado, ele espera, avisa e segue sozinho.
- **Nunca quebra nada.** Só preenche o ar e o que uma mão substituiria, como grama e neve. Água, lava e qualquer outro bloco ficam onde estão.
- O lugar da estrutura fica livre: a área dela, até a camada onde o molde acaba, e nunca menos de 3 camadas. A peça passa por cima e em volta. Na camada do chão, ela também não cobre o giz, porque um bloco em cima apagaria o desenho.
- Os blocos são postos em nome de quem tocou. Por isso valem a proteção do spawn e os eventos dos mods de terreno, e quem tocou precisa estar no jogo e na mesma dimensão.
- Agachar e tocar mostra a peça no ar, o tamanho, os blocos que faltam, o preço e o que o Torno está esperando.

### Preço

- Os próprios blocos, mais **4 pontos de Espaço a cada 64**: uma ametista ou 4 de Resto. Com giz da cor do Espaço, os materiais dele também pagam.
- Parar não perde nada: o que foi pago vale quando ele voltar a girar. Toda recusa é grátis. No modo criativo nada é cobrado.

### Talismãs

- Um talismã que molda blocos (`materialize_construct` e `fill_region`, como o Projétil de Cavalieri), lançado dentro da área, cresce tantas vezes quanto o desenho diz, até **128 blocos**. O preço da magia não muda, e ela gasta os blocos do tamanho novo.
- Se faltarem blocos na mão, vale o maior tamanho que der. O molde não é preciso.

### Por dentro

- Classes: `Slice` (a fatia que o desenho diz), `Piece` (a geometria da peça, sem o jogo), `Mould` (o molde de blocos), `Blade` (o Cortador da estrutura), `CavalieriLathe` (o que a Âncora faz e diz) e `GrownMatter` (as regiões dos talismãs).
- A Âncora salva só se gira, por quem, e quantos blocos já estão pagos. O que falta é achado de novo olhando o mundo.
- Escavar (*Euclidean Bore*) fica para depois do P14, a base segura para mudar o terreno.
  Em 25/12/2026 ela virou o primeiro talismã do P14-A, ainda fora do Torno: `docs/P14_TERRENO.md`.

### Onde se aprende

- Manual: categoria Rituais, entrada Torno de Cavalieri, com uma cúpula que pode ser projetada no mundo.
- Manuscrito: "Fatia por fatia", dos Construtores de limites, em baús de cartógrafo e na casa do Matemágico, ou comprado no nível 4. Não é preciso lê-lo para girar.

## Verificação

- Testes sem o jogo: `KeptCircleTest`, `WitnessesTest`, `SightLineTest`, `SurveyTest`, `VoicesTest`, `WavesTest`, `SunLineTest`, `SunlightTest`, `SliceTest` e `PieceTest`.
- GameTests: `RitualGameTests`, `TriangulationGameTests`, `HarmonicChoirGameTests`, `EratosthenesGnomonGameTests` e `CavalieriLatheGameTests`. As estruturas são construídas a partir das páginas do manual.
- Capturas no jogo: grupo `rituals` de `docs/UI_PREVIEWS.md`.
