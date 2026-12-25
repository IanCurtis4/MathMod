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
- **Traçar:** um uso do giz em cima da guia desenha a peça inteira. Um símbolo gasta 1 giz, e o círculo gasta o mesmo que com o compasso, na cor do giz da mão. O círculo antigo some. Agachado, o giz tira a guia.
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
