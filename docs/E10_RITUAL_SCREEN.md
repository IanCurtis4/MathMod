# E10: a tela dos rituais

Uma tela só para todo desenho de giz: a maquete do lugar à esquerda, o que o desenho diz à direita. Proposta adotada em 24/12/2026, em sete partes.

## Primeira parte: a cena e a escrita

### Regras

- **Abrir:** agachado, com a mão vazia, em uma Âncora com giz em volta ou em uma Folha. No Quadro, um clique em uma frase abre o desenho dela, e fechar volta ao Quadro.
- **Sem giz em volta,** a Âncora continua a dizer uma linha sobre o teorema inscrito.
- **O que ia para o chat** com o toque agachado agora fica na tela, com o que falta na estrutura. O toque sem agachar continua igual: acende, apaga ou recusa no chat.
- **No mundo:** a área, o mapa e as horas continuam a aparecer no ar. O servidor as renova enquanto a tela está aberta, e elas ainda estão lá quando ela fecha.
- **A maquete** mostra os blocos reais em volta, em plena luz: o chão e as camadas da estrutura, ou uma camada só quando não há estrutura. Nada acima disso aparece, para um teto não esconder o desenho.
- **O que falta** aparece como bloco fantasma com moldura dourada. O que está errado tem moldura vermelha.
- **Uma Folha** não tem chão. O desenho dela aparece em um chão liso, com o bloco que a carrega no meio.
- **Um pedestal que falta** não aparece como fantasma: sem todos eles não há altar para ler, e a tela mostra o desenho como um círculo comum.
- **Janela estreita** (menos de 400 pontos de largura): um lado por vez, com um botão que troca.

### A ordem da escrita

`Writing` refaz o desenho na ordem de uma mão: em volta de cada meio, os círculos de fora para dentro, depois as figuras, depois as linhas soltas. Os símbolos vêm no fim, de fora para dentro, a partir do canto de dois anéis. Guias ficam fora. Cada peça diz o instrumento e o giz que gasta, com a mesma conta dos instrumentos (`Stroke.chalk`).

### A cena

`RitualScene` é tudo o que a tela sabe: título, palavras, desenho, raio e altura da estrutura, e os lugares a mudar. `RitualScenes` a lê no servidor. A tela não conhece nenhum ritual pelo nome, então um ritual novo só precisa preencher a cena.

A tela pede notícias uma vez por segundo (`RitualSceneRequestPayload`), e o servidor não guarda quem está olhando. Só responde a quem está perto do desenho, ou a quem tem aberto um Quadro que o lista.

### O que ainda não abre

A Mesa de Demonstração não guarda desenhos. Ela abre a tela a partir do Acervo, na quinta parte.

### Classes

`RitualScene`, `RitualScenes`, `Writing`, `SceneModel` (a maquete), `ChalkFloor` (o giz, igual no chão do mundo e na maquete) e `RitualSceneScreen`. Testes: `WritingTest` e `RitualGameTests.aSceneShowsWhatIsMissing`.

## Segunda parte: a fórmula ao lado

### Regras

- **As peças** da direita são os cantos do desenho, na ordem em que ele é lido. Um clique em uma peça, em uma palavra ou no símbolo da maquete escolhe o canto, e os três lados o acendem juntos. Um canto vazio é a peça `_`, que vale o de costume.
- **Pontos** mudam de graça e na hora, também pelo Quadro e em uma Folha. Como em toda mudança do desenho, um ritual aceso se apaga.
- **Outro símbolo ou outro raio** vira uma guia dourada no chão, que todos veem. A guia não diz nada: até ser traçada, vale o desenho antigo.
- **Traçar:** um uso do giz em cima da guia desenha a peça inteira. Um símbolo gasta 8 blocos de linha, e o círculo gasta o mesmo que com o compasso, na cor do giz da mão. O círculo antigo some. Agachado, o giz tira a guia.
- **Uma guia inteira,** com traços e símbolos, vem da janela do giz (`docs/E5_CHALK_GLYPHS.md`, primeira parte). Ela se traça do mesmo jeito, peça por peça, e sai toda de uma vez com o giz, agachado.
- **Desistir:** escolher de novo o que já está no chão também tira a guia.
- **Só aparece o que serve.** Cada opção é testada lendo o desenho com ela (`FormulaEdits.fits`), então a tela não repete nenhuma regra de leitura. Os itens oferecidos são os da barra rápida e da outra mão, e os grupos do item escolhido.
- **O raio** é o do círculo de fora, de 1 a 8 blocos inteiros, sempre fora do círculo de dentro.
- **Uma Folha** não tem chão para guia. Nela só os pontos mudam.
- **Âncora com teorema inscrito** ou desenho que não pode ser lido: sem peças, só as palavras.

### As duas leituras

**Em palavras** é o texto de sempre, com o que custa e o que falta. **Como função** mostra o mesmo desenho como função aplicada, só para ler: `cada`, `peneira`, `primeiros`, `enrolar`, e `_` para um canto vazio. Cada parte dos dois textos está presa ao canto que a diz (`PieceLinks`, pela `insertion` do estilo, que não aparece).

### Classes

`Formula` (as peças e os cantos), `FormulaEdits` (o que pode mudar), `ChalkPlan` (a guia, salva na Âncora), `RitualEdits` (o servidor confere e aplica), `ChalkGuide` (o giz traça), `FormulaPanel` e `FormulaCode` (a tela). Testes: `FormulaTest`, `ChalkPlanTest` e `RitualGameTests.theScreenPlansAndTheChalkTraces`.

## Terceira parte: o estado no próprio símbolo

### Regras

- **Um anel** em volta de cada símbolo diz como vai aquele canto, igual no chão do mundo e na maquete. Nas peças da fórmula ele é uma barra embaixo do símbolo. Verde funciona, dourado espera, vermelho parou.
- **O anel enche** no sentido do relógio, a partir do norte, quando há algo que acaba ou se completa: tempo pago, itens pagos, espaço da rede, horas medidas, sólido do Torno. Sem isso, o anel fica inteiro.
- **O número** fica na borda do símbolo mais perto de quem lê, virado para essa pessoa, e só aparece no chão para quem está a menos de 16 blocos. Na tela, o nome da peça diz o que ele conta.
- **Um ritual apagado não diz nada**, para o chão ficar limpo. Uma frase de rede fora de uma rede acesa mostra vermelho, porque ela devia trabalhar.

| Ritual | Cantos |
| --- | --- |
| Altar de Correspondência | quem: quantos alcança agora; por quanto tempo: quanto já está pago |
| Centro da rede | o quê: espaços ocupados; onde: itens já pagos |
| Frases da rede e Folhas | o quê: quantos a rede tem; quantos: o que foi na última vez, ou o que já está lá |
| Contas e julgamentos | cada resultado, de 0 a 8 |
| Triangulação | até onde: cantos ao alcance |
| Gnômon | até onde: horas já medidas |
| Coro | com que força: quantas vezes mais forte |
| Torno | em volta da Âncora: quanto do sólido está de pé |

### Quem avisa quem

A tela aberta pergunta pelo estado quatro vezes por segundo (`RitualStatePayload`, só os anéis) e pela cena inteira uma vez por segundo. O servidor não guarda quem olha. No chão, a Âncora avisa quem está por perto uma vez por segundo, e só quando algo muda: o anel anda em 16 passos. O que a rede tem no depósito só é contado para a tela, porque abrir todos os inventários é caro. As Folhas mostram o estado só na tela.

### Classes

`Gauge` (um canto), `RitualGauges` (lê cada ritual no servidor) e `ChalkGauges` (desenha no chão e na maquete). Um ritual novo só precisa dizer seus cantos em `RitualGauges`. Testes: `RitualGameTests.aLitAltarSaysHowItGoes` e `NetworkGameTests.whatIsCarriedIsPaid`.

## Quarta parte: o efeito

### Regras

- **É uma previsão.** O servidor usa os alvos de agora e as mesmas regras de quando a magia age: a mesma prova, os mesmos limites da dimensão, a mesma receita. Nada é gasto e nada muda. Em um círculo que age ao toque, "eu" é quem olha a tela.
- **A maquete escurece** e mostra um pedaço redondo do mundo, do tamanho da área, com no máximo 32 blocos de raio. Uma área maior continua além da borda, e o texto diz quanto aparece.
- **Quem está na área** aparece com moldura: verde-água conta, cinza não conta, e o motivo está no nome. Quem está invisível para quem olha não aparece.
- **A linha dourada** é o caminho de quem leva o empurrão, passo a passo como o jogo faz, até onde para, se a criatura não reagir.
- **Quando nada aconteceria**, o texto diz por quê, com a mesma frase da recusa.
- **A linha do tempo** dura 5 segundos e recomeça. As setas vão de um momento a outro.

| Magia | O que mostra |
| --- | --- |
| Empurrões, com ou sem Coro | área, alvos e caminhos |
| Estados, no altar ou de uma vez | área, alvos e o símbolo do que cada um recebe |
| Levar, manter e fabricar na rede, também nas Folhas | bloco usado em verde-água, depósito em azul, itens pelo arco |
| Centro da rede | alcance, depósito e frases |
| Mudar blocos | os blocos que obedecem |
| Medir, contar, viajar, Gnômon e Torno | ainda nada: o botão fica apagado e diz isso |

### Quem calcula

O efeito vem dentro da cena, uma vez por segundo. O caminho do empurrão é calculado na tela com os blocos que o jogador já tem, a partir da velocidade que o servidor manda.

### Classes

`Effect` (o que aconteceria), `RitualEffects` (lê cada ritual), `ProgramExecutor.foresee` e `ErrandPost.route` (as regras de verdade, sem agir), `Flight` (o caminho), `EffectModel` e `WorldMesh` (desenho). Testes: `CircleGameTests.theEffectIsForeseen`, `RitualGameTests.aLitAltarSaysHowItGoes` e `NetworkGameTests.aTableMakesWhatIsMissing`.

## Quinta parte: o Acervo

### Regras

- **O que entra.** O lado direito da tela tem duas abas, Fórmula e Acervo. O Acervo lista os desenhos a até 64 blocos do jogador, em pedaços carregados do mundo: Âncoras com giz ou teorema, e Folhas com frase. São no máximo 256, os mais perto.
- **Um clique mostra o ritual na maquete** e a lista continua aberta. Um clique em um símbolo da maquete volta para a fórmula. De longe só se lê: mudar pontos ou traçar guias ainda pede estar perto, ou o Quadro.
- **A Mesa de Demonstração** abre o Acervo para quem a usa agachado e de mãos vazias, com o ritual mais perto na maquete.
- **Etiquetas automáticas.** Todo ritual tem três: o que faz, sobre o quê e como está. O alvo vem dos blocos que a frase toca de verdade, em grupos: fornalhas, baús, bancadas e máquinas (o resto que guarda algo).
- **Etiquetas do jogador.** Um nome de até 18 letras e uma cor de giz. Só quem criou as vê: elas ficam salvas no jogador e o servidor não as manda a mais ninguém. Cabem 8 por ritual e 256 rituais. Uma etiqueta sem ritual some, e um ritual apagado perde as suas quando o lugar dele está carregado.
- **Procurar.** A busca olha nome, texto, estado, alvos, blocos e etiquetas, sem se importar com acentos. Filtros do mesmo tipo se somam, e de tipos diferentes se cruzam. A ordem é por distância, por nome ou com os avisos primeiro.
- **Em repouso não é defeito.** Um altar apagado ou um círculo que espera um toque aparece em dourado. Vermelho é só para o que não se lê ou parou.

### O símbolo Bloco

Toma o lugar de Aqui em uma frase da rede e guarda um bloco ou um grupo de blocos, como a Matéria faz com itens.

- Vale para cada bloco daquele tipo dentro do círculo de fora do desenho, até 16, os mais perto primeiro. Sem círculo, até 4 blocos. Em uma Folha, a conta parte da Folha.
- Cada bloco é usado pelo lado voltado para o desenho, como um funil faria: de cima de uma fornalha entra minério, do lado entra carvão, de baixo sai o que ficou pronto.
- Um quadrado mantém a quantidade em cada bloco. As outras figuras tratam todos como um lugar só.
- Não vale com Sinal, porque uma Âncora só fala com o que encosta nela, nem em um pentágono de dentro.

### Quem avisa quem

A tela pede a lista a cada 2 segundos, e só com o Acervo aberto (`Ask.LIBRARY`, `LibraryPayload`). A procura olha só as entidades de bloco dos pedaços carregados. Os blocos com nome são procurados a cada 5 batidas, por seção, e uma seção que não tem o bloco nem é lida.

### Classes

`RitualLibrary` (lê os rituais), `LibraryEntry`, `Does` e `Target` (as etiquetas automáticas), `RitualTags` (as do jogador), `LibraryPanel` (a tela), `BlockPlaces` (os blocos com nome). Um ritual novo aparece sozinho na lista, e só precisa dizer o que faz se for de um tipo novo. Testes: `NetworkReadingTest.aBlockWithANameIsHereInManyPlaces`, `NetworkGameTests.aBlockWithANameIsEveryOneOfThem` e `theLibraryListsWhatIsAround`.

## Sexta parte: um desenho dentro de outro

### Regras

- **Ligações.** Embaixo das palavras, a fórmula lista os outros desenhos inteiros que têm a ver com este, separados pelo papel: canto vazio, cantos ligados, a rede, de onde vem o valor, quem usa o valor e os desenhos da rede. São no máximo 64, os mais perto.
- **Entrar e voltar.** Um clique entra no outro desenho. A trilha aparece no alto da tela, com uma seta para voltar um passo (ou Backspace). Voltar a um desenho da trilha encurta a trilha, e ela guarda até 8 passos. Escolher um ritual no Acervo começa outra trilha.
- **O canto que recebe um valor.** Uma ligação que responde um canto acende esse canto na maquete. Com o canto escolhido, ela fica logo embaixo dele.
- **Canto vazio.** Um canto de Triangulação ou um Centro com linha, sem triângulo fechado, mostra um canto vazio em dourado e o que falta. Clicar abre o Acervo só com o que cabe ali. Um clique na linha do alto tira esse filtro.
- **O que cada desenho entrega** (`Gives`): uma ação (empurrar, manter, levar, fabricar, mudar), um valor (medir, contar, julgar), um depósito (Centro) ou um lugar (Triangulação). Uma Folha não entrega nada como canto, porque não tem Âncora.
- **Longe demais.** O que está a mais de 64 blocos do jogador, ou fora dos pedaços carregados, aparece com a direção e a distância, mas não abre.

### O que fica para a E11

A figura grande entre Âncoras, em que cada canto é um círculo inteiro, é a E11.1 (`docs/E11_GREAT_RITUALS.md`). Ela usa as mesmas ligações, com `Role.CORNER` e `Role.EMPTY`, e a volta com `Role.WHOLE`.

### Classes

`RitualLinks` (acha as ligações), `RitualLink`, `Trail` (a trilha), `Gives`. Testes: `TrailTest`, `NetworkGameTests.aWireBringsAValue`, `aNameRulesAnErrand`, `aTriangleOfCentersIsOneNetwork` e `TriangulationGameTests.threeCornersCarryTowardTheGaze`.

## Sétima parte: o guia em 3D

O pedido veio do teste humano da rede: a magia geométrica só fica clara vendo alguém fazer. O guia mostra, no estilo do Ponder, uma maquete em que cada desenho é feito um passo de cada vez.

### Regras

- **24 lições na E10**, em quatro grupos na ordem em que se aprende: Figuras (pontos, triângulo, quadrado, hexágono, pentágono, estrela, símbolos), Círculos (empurrar, varrer, manter um estado, levar, medir), Rituais (os cinco) e Rede (Centro, frases, Folha, Juízo, Centros ligados).
- **Um passo é uma frase e uma cena.** A maquete faz o que a frase diz, com o instrumento sobre a ponta do traço, e depois espera o tempo de ler. O texto tem até 135 letras, para caber em três linhas embaixo da maquete em uma janela estreita.
- **As cores dizem o papel.** Anel dourado: onde clicar com o instrumento. Anel verde-água: do que o texto fala. Traço azul: guia. Os blocos caem um a um no lugar.
- **Só ensina o que funciona.** Os cliques caem em pontos que existem, a figura fecha pelas regras do giz, e a leitura do desenho pronto é a do jogo. As estruturas vêm dos modelos do manual, sem cópia. O último passo mostra o efeito com um boneco, um porco ou itens que voam, sem tocar no mundo.
- **Tocar.** Abre tocando e para no fim. Espaço pausa, as setas vão de passo em passo, e um clique em um passo toca a partir dele. A aba Assuntos lista todas as lições.

### Por onde se abre

- `?` na tela do ritual: a lição mais parecida com o desenho aberto (`Lessons.like`).
- `?` na paleta de símbolos: a lição do desenho, ou a dos símbolos se ele ainda não tem nenhum.
- `W` sobre um item da matemagia em um inventário, com uma linha na descrição do item. A tecla muda nos controles e vale só dentro de telas.
- Mesa de Demonstração, agachado, quando não há desenho por perto para o Acervo listar.

Fechar volta à tela de antes.

### Classes

`guide` não depende do Minecraft, fora `LessonBlocks`: `Lessons` (as lições), `LessonBuilder`, `Lesson`, `Step`, `Show` (o efeito), `Playback` (o tempo), `ManualStructures`. No cliente, `GuideScreen`, `GuideModel` (por cima da `SceneModel`), `GuideKeys` e `Billboard`. Uma lição nova é um método em `Lessons` e os seus textos. Testes: `LessonsTest`, `GuideGameTests.theRitualsOfTheGuideStand` e o grupo `guide` da verificação visual.

## Depois da E10: a maquete do talismã

A tela do talismã (Proof Desk) mostra a mesma maquete do efeito, para a magia que está aberta nela.

### Regras

- **O lugar é o de agora.** A maquete é um pedaço do mundo em volta de quem segura o talismã, e a previsão usa a mesma prova e os mesmos limites do lançamento. Olhar não gasta nada. Itens que faltam e runas demais não impedem a previsão, porque a tela já diz isso em outro lugar.
- **Acompanha a fórmula.** Mudar um número, o alvo ou a magia refaz a previsão na hora. Vale para teoremas, fórmulas novas e a prova inscrita.
- **Onde fica.** Ao lado da fórmula quando a janela tem lugar para as duas. Em uma janela estreita, ou com uma lista de itens dos lados, o olho no alto troca uma pela outra, e os números continuam embaixo.
- **O corpo de Cavalieri sai dos olhos.** A maquete mostrou que ele saía dos pés e batia no chão com um olhar um pouco para baixo. Agora, o que é lançado do lugar de quem conjura (`player_position`) sai dos olhos, na previsão e no lançamento. Um outro ponto de origem fica como está.
- **O que mostra.** Empurrões com o caminho, estados com o símbolo, o lugar do teleporte, a marca e o voo do corpo de Cavalieri. As magias montadas no Laboratório que fazem outra coisa dizem que ainda não mostram o efeito.
- **A área é uma caixa,** como a busca do talismã, e não um círculo.
- **Não conta segredos.** Criaturas fora da vista de quem lança não aparecem, e o centro dos minérios ou das criaturas só o lançamento diz, nem mesmo que não há nenhum. Em toda maquete do mundo, minérios e baús enterrados aparecem como a pedra ao lado.
- **Debaixo de um teto,** a maquete corta o teto para mostrar o chão. Isso vale também para os rituais.

### Quem calcula

A tela pergunta ao servidor quando a magia muda e a cada meio segundo. Como ao inscrever, ela manda só o teorema ou as escolhas da fórmula, nunca um grafo. O servidor responde no máximo uma vez a cada 2 ticks, e só para uma tela de talismã aberta.

### Classes

`SpellEffects` (lê a prova), `ProgramExecutor.foresee` (as regras de verdade), `SpellEffectRequestPayload`, `SpellEffectPayload`, `SpellEffectPane` (tempo, giro e texto), `EffectModel` (o desenho, o mesmo dos rituais) e `EffectWords`. Testes: `ProofDeskGameTests.theDeskForeseesWhatACastWouldDo`, `ProofDeskLayoutTest` e o grupo `spells` da verificação visual.

## O ritual inteiro: a peça no ar (29/12/2026)

Pedido de quem decide: a peça no ar era uma caixa-preta, e um ritual deve se ver como uma coisa só, com os rituais auxiliares. A magia do chão continua funcionando sem a peça.

### Regras

- **Na maquete,** a peça aparece com o símbolo e o valor de agora sobre cada nó. O fio dourado vai do nó até a parte do chão que ele muda. O fio azul vai até o desenho que ele lê, com um anel até onde esse desenho conta. Os dois viram coral quando a conta não alcança a Âncora da peça. Um anel dourado mostra até onde o círculo age agora, quando a peça muda o alcance.
- **O botão** *Ritual inteiro* / *Só o chão* mostra ou esconde a peça. Acima da altura comum só aparecem a peça e o que ela lê, para uma árvore não tapar nada.
- **Na fórmula,** a fileira *Peça no ar* tem um quadro por nó. Escolher um, ali ou na maquete, diz o nome, o valor, o que ele faz, o que está errado e o caminho até o desenho que ele lê. A Âncora lida mostra o caminho de volta.
- **Na janela do giz,** a aba *No ar* só existe quando há uma peça. Ela explica cada nó, abre a janela dele quando ele está ao alcance do giz, e leva à maquete.
- **Só leitura.** Os valores vêm do servidor, uma vez por segundo, pela mesma conta que a magia usa. Uma Cifra em um nó mostra só o que conta, e não o desenho dela.

### As nove perguntas

1. Na maquete e na janela, na primeira vez em que se abre uma Âncora com uma peça. 2. Não se aplica: é uma tela. 3. Uma peça quebrada some da tela, e o chão segue. 4. Os valores são os do lugar. 5. Nada novo acorda. 6. Olhar não gasta nada. 7. Ela diz por que a magia está fraca. 8. Não se aplica. 9. Os alcances vêm dos arquivos de faixas; os textos, do pacote de idioma.

### Classes

`Above` (o que o servidor conta), `PieceAbove` (quem lê o mundo), `OverheadWords`, `RitualLinks` (papéis `READ` e `HEEDED`), `SceneModel`, `ScenePlace`, `FormulaPanel` e `ChalkFunctionScreen`. Testes: `SolidPieceGameTests.aNodeCountsWithAWholeMagic` e o grupo `above`.
