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
