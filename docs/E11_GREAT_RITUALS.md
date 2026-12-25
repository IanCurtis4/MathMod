# E11: os grandes rituais

Adotada em 24/12/2026, com a Proteção primeiro. Regras de origem: a E11 do `PLANO_MUNDO_MAGICO.md`. Uma figura no chão diz o que a magia faz, e cada canto dela é um desenho inteiro. Um perfil de giz em pé vai dizer onde ela vale (E11.2).

## Primeira parte: a figura grande

### Regras

- **O meio** é uma Âncora sem teorema e sem giz. Enquanto tem uma figura grande, ela recusa desenho pequeno e teorema.
- **O tamanho** é a distância até a Âncora do primeiro canto: de 12 a 24 blocos, em linha reta, na mesma altura. Os outros cantos seguem os ponteiros do relógio. O bloco de cada canto é o mais perto do lugar exato.
- **A figura** é uma que o jogador já aprendeu, escolhida no compasso. Compasso na Âncora do meio e depois na do canto: nasce uma guia dourada, de graça. Enquanto a mira está na segunda Âncora, a figura aparece antes de ser feita. Caixas douradas marcam os cantos sem Âncora, até a figura fechar. Depois, só para quem tem giz ou um instrumento na mão, porque um canto pode ficar vazio.
- **Os lados** se traçam um a um, com a régua de canto a canto (com ou sem Âncora no canto) ou com giz na guia. Só giz branco, 1 a cada 8 blocos, como em qualquer traço. Agachado, o giz devolve um lado à guia. Sem nenhum lado em giz, apaga a figura.
- **O chão** tem que ser firme em todo o lado, fora os blocos das Âncoras. Onde falta, um brilho mostra o lugar. Se o chão cai depois, só aquele lado volta a ser guia. A chuva não lava estes lados, porque ninguém cobre uma figura deste tamanho.
- **O canto é de quem desenha nele.** Os lados param meio bloco antes do giz que há em volta da Âncora do canto.

### O que a figura diz

`GreatReading` não olha como os desenhos dos cantos são feitos, só o que cada um entrega (`Gives`).

| Figura | Verbo | Perguntas, no sentido do relógio |
|---|---|---|
| Quadrado | Proteção | quem (pessoas), qual estado (uma ação), em que nível (um valor), por quanto tempo (Resto) |

- As perguntas giram até combinar com o que já está nos cantos. Quem pesa mais que as outras juntas. Sem nada nos cantos, a primeira pergunta fica no canto do compasso.
- **Canto vazio** é um lugar sem Âncora ou uma Âncora sem giz. Vale o de costume, e só *quem* não pode faltar.
- **Canto errado** entrega outra coisa, ou tem giz que não diz nada. A Âncora do meio diz o que pediu e o que recebeu.
- **O Resto** vem de uma Cisterna no próprio canto, sem Âncora.
- **Um nível só.** Uma figura grande no canto de outra é recusada, e nem chega a ser lida.
- As outras figuras ainda não têm verbo. O triângulo é das brocas (E11.6 e E11.7).

Com tudo certo, o toque responde que falta o perfil em pé. Quem entrega pessoas é o Rol, da E11.3.

### Na tela

- A mesma tela dos rituais, com a figura toda na maquete. O símbolo de cada desenho flutua sobre o canto. Dourado: falta. Vermelho: não serve.
- A fórmula mostra as quatro perguntas. Um canto não se muda pela tela: a ligação embaixo dele entra no desenho que está lá, e a seta volta. De dentro de um canto, há o caminho para a figura grande.
- *Como função*: `cada (proteger estado nível tempo) quem`, com o nome de cada desenho entre parênteses.
- O Acervo lista a figura grande com a etiqueta própria.
- Com mais de 2000 blocos, a maquete vai inteira para a placa de vídeo (`WorldMesh`), em vez de bloco a bloco.

### Classes

`great`: `GreatFigure` (a geometria), `GreatVerb` e `GreatReading` (o que diz), sem Minecraft; `GreatFigures` (o mundo) e `GreatWords` (as frases). `item.GreatDrawing` (compasso, régua e giz), `client.GreatFloor` (o chão), `RitualScene.Great` (a tela). Um verbo novo é um valor de `GreatVerb` e os seus textos `great.mathmod.*`, `figure.great.*` e `code.great.*`. Testes: `GreatFigureTest`, `GreatReadingTest`, `DrawnPixelsTest`, `GreatFigureGameTests` e o grupo `great` da verificação visual.

## Segunda parte: o perfil em pé e a casca

### Regras

- **O perfil** é um círculo de giz em pé sobre a Âncora do meio, em um dos dois planos do eixo (norte e sul, ou leste e oeste). O raio vai de 3 a 8 blocos inteiros, e o bloco mais baixo fica logo acima da Âncora.
- **Raio no mundo** = raio do perfil × raio da figura no chão, como no Torno, até 128. 5 × 20 = 100.
- **Mirar:** com o compasso pousado na Âncora do meio de uma figura grande, a mira no ar acima dela mostra o círculo que passa por ali, no plano que fica de frente para quem olha. Usar deixa a guia dourada, de graça. Usar de novo troca a guia.
- **Blocos-guia:** só os blocos por onde o traço passa, 8 × raio, marcados por caixas douradas. Serve qualquer bloco inteiro e firme, que não cai e não guarda nada. **Metade basta:** 4 × raio + 1 blocos, do mais baixo ao mais alto, de um lado só.
- **Fundir:** giz branco em um bloco-guia sobe por todos eles, 1 a cada 8 blocos de traço, e eles viram um arco inteiro no mesmo lugar (`great_arc`). Cada pedaço lembra o bloco que era. Quebrar qualquer parte devolve os outros blocos ao lugar, e a parte quebrada cai como o bloco que era. Agachado, o giz desfaz o arco. Com tudo pronto dos dois lados, funde o círculo inteiro.
- **A casca** nasce do giro do arco em torno do eixo: meia-volta para o círculo inteiro e a volta toda para a metade. Depois cresce do tamanho do desenho até o do mundo.
- **Ensaio:** o botão da tela mostra o giro e o crescimento no lugar, só para quem pediu, de graça. Onde a casca corta o terreno aparece uma linha de giz.
- **Sem o arco**, o toque na Âncora diz quantos blocos faltam ou que falta o giz. Com ele, a Âncora acende a magia (terceira parte).

### Classes

`great`: `GreatProfile` (o círculo e os seus blocos) e `GreatShell` (o giro, o crescimento e o que fica dentro), sem Minecraft. `block`: `GreatArcs` (fundir e devolver), `GreatArcBlock` e `GreatArcBlockEntity` (um pedaço, que lembra o bloco que era). `item.GreatAim` (a mira) e `item.GreatDrawing`. `client`: `GreatArcModel` (o arco curvo), `GreatFloor` (a guia) e `ShellRehearsal` (o ensaio). Testes: `GreatProfileTest`, `GreatArcGameTests` e o grupo `great` da verificação visual.

## Terceira parte: o Rol e a Proteção

### O Rol

- **Desenho:** um só círculo em volta da Âncora e o símbolo do Rol no meio. Guias não contam. Com qualquer outra coisa, o símbolo é um símbolo solto, como os outros.
- **Assinar:** cada pessoa usa a Âncora. Jogadores falsos, redes e gatilhos não assinam. O primeiro é o dono, e só ele apaga nomes, na tela, ao clicar em um. Cabem 32.
- **Guardar:** os nomes ficam na Âncora. Sem o desenho eles não valem, e voltam a valer quando ele é refeito. Quebrar a Âncora os apaga.
- **Reutilizável:** `great.Roll` não sabe nada da Proteção. `RuneAnchorBlockEntity.roll()` responde quem assinou em qualquer Âncora. Na biblioteca, um Rol dá "uma lista de pessoas".

### A Proteção

| Canto | O que aceita | Vazio |
| --- | --- | --- |
| Quem | Rol com ao menos uma assinatura | não acende |
| Qual estado | círculo comum: quadrado de um estado que dura, e triângulo de empurrar | Resistência para o Rol, e empurra as hostis |
| Em que nível | pentágono que vira sinal, contagem ou juízo da rede, ou Coro Harmônico | os pontos do círculo |
| Por quanto tempo | Cisterna do Resto | ametista ou Resto perto do meio, como em outros rituais |

- **Acender e apagar:** só quem assinou, ou alguém no criativo, que não paga. Uma rede também pode, porque não é uma pessoa. O tempo pago não se perde.
- **Só a casca trabalha:** a cada 2 tiques, o que está a até 1,5 bloco dela é empurrado para fora, com a força dos pontos (8 pontos = 1 bloco por tique). Os empurrões não se somam: só completam o que falta. Na metade de baixo o empurrão é rente ao chão.
- **Eu** no estado é quem assinou e está dentro. Os outros símbolos valem para quem toca a casca. "Hostis" são as mesmas de todo o mod (`Monster`): fantasmas, slimes e ghasts não contam.
- **Recusas do canto do estado:** empurrar Eu, empurrão com direção ou com outro círculo como força, estado instantâneo, e frases da rede.
- **Nível** de 0 a 8 troca os pontos do círculo. O 0 é repouso. O Coro multiplica o empurrão, até 3,75 blocos por tique.
- **Jogadores fora do Rol** passam. `great_rituals.wardPushesOutsiders`, na configuração do servidor, muda isso. Espectadores e quem está no criativo nunca são empurrados, nem o que carrega alguém que passa.
- **Preço por hora:** (raio ÷ 25)². O 25 é `ward_radius_for_one_per_hour`, em `remainder.json`. Só corre com alguém do Rol dentro e nível acima de 0.
- **Sem Resto:** a Âncora e a linha escurecem, e ela tenta de novo a cada 5 batidas.
- **Quebrou:** se um canto, um lado ou o arco falha, a linha pisca e a casca continua com o que sabia por 30 segundos. Depois apaga. Os blocos do arco ficam de pé.
- **O que se vê:** o giro e o crescimento, para todos, e depois só a linha de giz onde a casca corta o chão.
- **Limites:** a Âncora do meio precisa estar carregada. Nada carrega um pedaço do mundo por conta própria: se um canto não está carregado, vale a última leitura. O giz dos cantos é comum e a chuva o lava.

### As oito perguntas

1. **Onde se vê primeiro:** a linha de giz no chão e a casca que cresce, de longe. Ainda não há uma pronta no mundo: isso é da E11½.
2. **Que tradição, e para quê:** proposta: os Construtores de limites, para guardar um lugar à noite. A decidir com as ruínas.
3. **Quando quebra:** a linha pisca e a tela diz qual canto. A ruína ensinaria a assinar e a completar o arco.
4. **O lugar:** o terreno desenha a linha, e a chuva lava os cantos sem teto. A dimensão limita o que o canto do estado já limitava.
5. **O que a acorda:** a mão de quem assinou ou uma rede. Passo e redstone, não (E11½).
6. **Quem paga sem ninguém perto:** a Cisterna do canto, que um Gnômon enche. Sem ninguém do Rol dentro, não gasta.
7. **O que diz para fora:** a luz da Âncora, a linha (cheia, fraca, piscando), a tela e a biblioteca. Sinal no comparador é da E11½.
8. **O que a limita:** o preço, o repouso sem ninguém dentro, os 30 segundos quebrada e os 128 blocos. Ninguém entra no Rol sem assinar, e jogadores de fora não são empurrados.

### Classes

`drawing.RollDrawing` e `great.Roll` (sem Minecraft), `great.RollWords`, `great.WardView` (o que os clientes sabem). `ritual`: `GreatWard` (o que ela faz e guarda), `WardPlan` (o que os cantos dizem), `KeptStates` (dar um estado de novo, também usado pelo Altar). `network.RollErasePayload`. `client`: `WardShells` e `ShellDrawing`, que o ensaio também usa. Testes: `RollTest`, `RollDrawingTest`, `GreatShellTest`, `GreatWardGameTests`.
