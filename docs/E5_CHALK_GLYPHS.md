# E5: glifos de giz

Regras de origem: `docs/W0_WORLD_LAYER_DECISIONS.md` e a E5 do `PLANO_MUNDO_MAGICO.md`.

## Primeira parte: riscar, ligar e apagar

O traço (`mathmod:chalk_glyph`) é um bloco fino, sem colisão e sem item próprio. Sozinho ele não muda nenhuma prova: quem lê os traços é a Âncora, quando eles formam uma figura.

### Riscar

- **Usar o giz em cima de um bloco** risca aquele bloco. O topo precisa ser firme e inteiro, sem líquido nem fogo ao lado.
- **Custo:** um bloco de linha por bloco riscado. Um giz inteiro risca 256 (veja "O giz em uso").
- **Recusa:** o giz não é gasto, e um aviso curto diz onde dá para riscar.
- **No ar, o giz branco abre os valores do lugar** (abaixo). Ele não guarda teorema: a escolha é feita na Âncora.
- **Giz de mundos antigos** podia ter um teorema guardado. Ao carregar, o jogo tira esse dado e mantém o resto, como um nome dado na bigorna. Assim ele volta a empilhar com o giz novo.

### O giz em uso (30/12/2026)

Primeira parte de `entrega/caminhos/PLANO.md`. **O giz tem uma barra, e a pilha continua inteira.**

- **Um giz inteiro risca 256 blocos de linha.** Um símbolo gasta 8, e um sigilo também. Um círculo de raio 4, com um triângulo e três símbolos, gasta 71: um giz faz três.
- **A pilha guarda só gizes inteiros.** Ao riscar, um giz sai dela, fica sozinho em outro espaço e mostra a barra, na cor dele. A dica diz quantos blocos restam.
- **O giz começado gasta primeiro,** esteja na mão, na mochila ou no estojo. Só depois outro inteiro se abre. Sem espaço na mochila, o que se abriu cai aos pés de quem riscou.
- **Quando ele acaba na mão,** outro da mesma cor toma o lugar, se houver na mochila. Assim uma linha comprida não para no meio.
- **As receitas não mudaram,** e pedem gizes inteiros. Um giz começado não serve de ingrediente, para ninguém devolver a ele o que já gastou.
- **O estojo** guarda os inteiros e no máximo um começado de cada cor. Outro começado guardado ali se soma ao primeiro, sem perder nem ganhar nada.
- **Gizes de mundos antigos** são gizes inteiros.
- **Nada é cobrado por uma recusa,** nem quando outro mod ou a proteção do servidor recusa o bloco. A conta de um bloco riscado à mão só se fecha depois que o jogo o aceita.
- **Onde fica:** `item.ChalkPurse` paga, e o componente `mathmod:chalk_used` lembra quantos blocos já saíram. Os números estão em `prices.json`: `chalk.blocks_per_chalk`, `chalk.blocks_per_symbol` e `chalk.blocks_per_sigil`.

As nove perguntas:

1. **Primeira vez:** na mão, no primeiro risco.
2. **Tradição e problema:** nenhuma em especial. Resolve o preço de um traço comprido, que antes era uma pilha.
3. **Quebra e ruína:** não se aplica.
4. **Lugar:** não muda nada.
5. **O que acorda:** a mão.
6. **Quem paga sem ninguém:** ninguém. Riscar pede uma pessoa.
7. **O que diz:** a barra, a dica, e a recusa com quantos blocos faltam.
8. **O que impede de rodar para sempre:** o giz acaba.
9. **Modpack:** os três números, as receitas e o que cabe no estojo.

### O que o giz pergunta (26/12/2026)

O giz risca. Onde já existe algo, ele pergunta o que vai ali. É a parte 1 da proposta das Cifras.

| Giz em | Usar | Agachar e usar |
|---|---|---|
| Chão livre | Risca | Nada |
| Traço de bloco a bloco, perto de uma Âncora | Abre a paleta de símbolos, com *Canto vazio* e *Só linha* | Apaga o símbolo, e depois o traço |
| Traço longe de uma Âncora, ou em volta de uma com teorema | Pergunta: *Canto* ou *Só linha* | Apaga |
| Ponto de um desenho | Abre a paleta de símbolos | Apaga |
| Âncora sem desenho | Abre a **janela do giz**, com o botão *Teoremas*. Antes do primeiro círculo de quem joga, abre a lição do triângulo | Apaga o teorema |
| Âncora com um círculo que ela lê | Abre a janela do giz, com o que está riscado | Apaga o símbolo do meio, e depois o teorema |
| Âncora com desenho pela metade, de rede, de Rol ou de Câmara | Abre a paleta do meio, com os botões *Função* e *Teoremas prontos* | O mesmo |
| Âncora com uma Cifra, ou um pixel dela | Diz qual é, ou o pixel que falta | Apaga a Cifra, ou o pixel |
| Sigilo de um valor | Abre os valores do lugar | Apaga |
| Ar | Abre os valores do lugar, com giz branco | O mesmo |

- **Os nove teoremas prontos** (`AnchorProgramPreset`) aparecem com nome e uma linha do que cada um faz. Clicar inscreve no lugar do anterior, sem gastar giz. O que já está inscrito fica marcado.
- **Segurar o botão só risca.** Não abre nenhuma tela, nem quando a linha chega à Âncora.
- **Giz colorido** não inscreve teoremas nem abre a janela. Em uma Âncora com desenho, ele só mostra os símbolos.
- **O servidor confere cada resposta:** o teorema existe, há giz na mão, o lugar está ao alcance e a pessoa pode construir ali.
- **Guias douradas, figuras grandes e arcos** continuam com o gesto de antes: riscar por cima traça.
- **Um teorema inscrito ainda cala o desenho em volta.** A tela avisa.

### Mão livre (27/12/2026)

É a parte 2 da proposta das Cifras. A linha riscada bloco a bloco aceita os mesmos símbolos dos desenhos exatos.

| No chão, em volta da Âncora | O que diz |
|---|---|
| Linha fechada com 3, 4, 5, 6 ou 8 cantos marcados | Uma figura, com até 1 bloco de folga em cada canto |
| Linhas retas que pulam cantos | Uma estrela |
| Linha fechada sem nenhum canto | Um círculo. O raio é a média, e nenhum bloco pode ficar a mais de 1 dela |
| Linha com dois símbolos, sem fechar | A reta de *levar* |

- **Um leitor só.** `Freehand` troca os blocos pelo desenho exato que eles representam, e quem lê continua sendo o `CircleReading` (e o `NetworkReading`, na rede). Um símbolo vale o mesmo nos dois.
- **Quem diz quantos cantos há são os cantos marcados e os símbolos,** nunca o formato. Um hexágono pequeno e um círculo cobrem quase os mesmos blocos. Pôr um símbolo já marca o canto. *Canto vazio* marca sem símbolo.
- **Nada se adivinha.** Se os cantos marcados formam melhor uma figura com um a mais, a Âncora diz onde falta marcar. Os outros avisos: cantos de menos ou de mais, longe demais, fora do lugar, linha aberta, traço sobrando e linha sem canto que não é redonda.
- **O bônus:** 1 ponto a mais no *quanto* de um empurrão ou no *tempo* de um estado. Nunca passa de 8 e não muda o preço. Curar e limpar agem na hora, então não ganham nada. Onda e medida no *quanto* também não: ali a força não é um número de pontos.
- **Só vale no lugar.** A Folha copiada e a janela escrevem sem o bônus.
- **A janela** abre com o que foi feito à mão, diz o bônus na frase e avisa que refazer por ela o perde. Para mudar a função, é preciso antes apagar os símbolos da mão, como todo giz que sobra. Na tela do ritual, só os pontos mudam.
- **Mundos que já existem não mudam.** Um traço só fala depois de receber um símbolo, e nenhum tinha. Em volta de uma Âncora com teorema, os cantos continuam dando só tamanho e giro.
- **A linha é da Âncora mais próxima.** Quebrar o bloco leva o símbolo junto. Traços, guias e círculos exatos convivem com os da mão.
- **Só giz branco risca blocos.** Os símbolos podem ser de qualquer cor.

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | No primeiro traço perto de uma Âncora, ao usar o giz de novo nele |
| 2. Tradição, e para quê | Todas. É a magia de quem ainda não tem instrumentos, e de quem quer o ponto a mais |
| 3. Como quebra | Um bloco apagado abre a linha. A Âncora diz depois de qual canto |
| 4. O que o lugar muda | O chão firme decide se cabe. A chuva lava traço e símbolo |
| 5. O que a acorda | O mesmo de um círculo: mão, passo, redstone, rede ou outra magia |
| 6. Quem paga sem ninguém | Riscar pede uma pessoa: 1 bloco de linha por bloco e 8 por símbolo. Depois, o círculo paga como sempre |
| 7. O que diz para fora | O comparador e a tela, como os outros desenhos |
| 8. O que a limita | Cantos a até 8 blocos, 32 símbolos, e linhas que não se tocam |
| 9. O que se edita por KubeJS ou datapack | O bônus, em `data/mathmod/mathmod/hand_drawing.json` (`bonus_dots`, de 0 a 8). Um arquivo com erro é recusado com aviso, e o último valor válido continua. O servidor conta o valor ao cliente |

**Ficou de fora:** *Rumo a* um ponto (só a janela o escreve), uma figura menor no canto de uma figura de blocos, a Onda e as duas horas do Gnômon em um canto de blocos. A Cifra grande à mão está em `docs/CIFRAS.md`.

Classes: `Freehand` (os blocos viram desenho exato, sem Minecraft), `HandFloor` (olha os blocos), `HandBonus` e `HandBonusReloadListener` (o bônus).

### A forma do desenho (30/12/2026)

É a parte 6 da proposta das Cifras. Quatro símbolos, do grupo *Forma*, dizem um número que ninguém escolhe: quem o diz é o desenho.

| Símbolo | O que mede | De 1 a 8 |
|---|---|---|
| *Abertura* | O canto em que ele está | 1 ponto a cada 22,5°. O do quadrado dá 4 |
| *Regularidade* | O quanto a figura se afasta da perfeita | 8 é perfeita |
| *Giro* | Para onde aponta o canto de *quem* | Oitavos de volta, no sentido do relógio. O norte dá 8 |
| *Distância* | Do canto até a Âncora | 1 ponto por bloco |

- **Onde cabem:** nos cantos *quanto*, *nível* e *por quanto tempo*, como um número qualquer. O preço é o do número.
- **À mão, a figura pode ser torta.** Com um destes símbolos em um canto, a Âncora aceita cantos em qualquer ângulo, com lados retos. Um triângulo torto dá três valores, conforme o canto em que a *Abertura* está. Sem nenhum deles, vale a regra de antes, e o aviso conta que eles existem.
- **O bônus da mão continua:** 1 ponto a mais, como nas outras figuras de blocos.
- **O erro de um bloco não conta como torto.** A *Regularidade* desconta a mesma folga que o leitor já dava.
- **A janela mostra o número** que a figura exata vai ter. Uma Cifra guardada de uma figura torta continua com o número dela.
- **O mínimo é 1,** para nenhum desenho virar uma magia que não faz nada.

As nove perguntas:

1. **Primeira vez:** na paleta, em *Forma*, e na lição *Triângulo torto*.
2. **Tradição e problema:** Medidores. A força passa a ser desenhada, e não contada em pontos.
3. **Quebra e ruína:** um canto movido muda o número. A Âncora diz qual é.
4. **Lugar:** o terreno que obriga a figura a entortar passa a servir para alguma coisa.
5. **O que acorda:** o mesmo de um círculo.
6. **Quem paga sem ninguém:** o círculo, como sempre.
7. **O que diz:** a frase da Âncora traz o número e de onde ele vem.
8. **O que a limita:** 8, como em todo *quanto*, e cantos a até 8 blocos.
9. **KubeJS:** nada novo. O bônus da mão e os preços já estão em arquivos.

**Ficou de fora:** uma Cifra construída a partir de uma figura torta é escrita grande com a figura certa. Nas redes de itens e nos nós de uma peça, estes símbolos ainda não valem.

Classe: `drawing.FigureShape`.

### A janela do giz (26/12/2026)

É a parte 3 da proposta das Cifras. Giz branco na Âncora abre uma janela que monta a função por etapas. **Nada se digita.** O texto da função é só para ler.

| Coluna | O que mostra |
|---|---|
| Esquerda | As etapas ligadas por `|>`, com espaços que se clicam. Embaixo, a frase em palavras, o que está em aberto e a função como texto |
| Meio | Só o que cabe no espaço escolhido, com ícone e nome, e os pontos de 1 a 8 |
| Direita | O chão visto de cima, com o norte no alto, *Riscar no chão* e *Só a guia* |

- **Ela só oferece o que os círculos já fazem:** levar, empurrar, dar um estado e medir, com até três etapas, os raios, a figura que gira, a Onda, a medida dentro de um empurrão, as duas horas do Gnômon e o Recado. Uma opção só aparece se o leitor de sempre (`CircleReading`) lê o desenho dela de volta igual.
- **Um espaço em aberto** é um canto vazio no chão. No texto, ele é um argumento. Até alguém responder, vale o de costume. *Quem*, *qual estado* e *até onde* sempre pedem resposta.
- **Ela abre com o que está no chão,** também se foi feito à mão. Uma guia já posta conta como parte do desenho.
- **Só a guia** é grátis, e todos a veem. Giz por cima traça uma peça de cada vez. Agachado, o giz tira a guia inteira.
- **Riscar no chão** traça tudo de uma vez, pelo preço das ferramentas: o comprimento de cada traço, em blocos de linha, e 8 por símbolo. O que já está no chão não se paga de novo.
- **Nada se apaga sozinho.** Giz que a função não usa fica vermelho na planta, e *Riscar* espera até alguém apagá-lo. Trocar um símbolo ou o raio do círculo de fora é a exceção de sempre: o novo toma o lugar do antigo.
- **Ela não risca** por cima de bloco, sem chão firme, no desenho de outra Âncora, no giz antigo de uma ruína, nem com giz a menos. Tudo ou nada: ou o desenho sai inteiro, ou nada muda.
- **O servidor faz a conta de novo.** O cliente manda só a função escolhida, nunca blocos. O servidor confere o giz branco na mão, o alcance, a permissão, o chão e a quantidade, e refaz o desenho.
- **Figuras aprendidas:** as do compasso também valem na janela (veja *A janela aprende com a mão*). O giz é o mesmo.
- **Teclado:** Tab e setas andam, Enter escolhe, 1 a 8 mudam os pontos, Esc ou a tecla do inventário fecha.
- **Janelas estreitas** (menos de 400 pontos) mostram as opções e o chão em abas.

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na primeira Âncora que alguém toca com giz |
| 2. Tradição, e para quê | Todas. É o caderno de quem ainda não sabe a figura de cor |
| 3. Como quebra | Como qualquer desenho: um traço apagado, e a Âncora diz o que falta |
| 4. O que o lugar muda | O chão firme e livre decide se cabe. A chuva lava o giz, não a guia |
| 5. O que a acorda | O mesmo de um círculo: mão, passo, redstone, rede ou outra magia |
| 6. Quem paga sem ninguém | Riscar pede uma pessoa com giz. Depois, o círculo paga como sempre |
| 7. O que diz para fora | A guia dourada, que todos veem, e o comparador, como hoje |
| 8. O que a limita | 48 traços, 32 símbolos, 8 blocos de raio e três etapas |

**Guardar a função como Cifra** está em `docs/CIFRAS.md`.

### A janela aprende com a mão (29/12/2026)

Do plano de progressão de 28/12/2026 (escolhas nossas). **Só se abrevia o que já se fez. Nenhum desenho fica trancado:** à mão, com régua, compasso e a paleta, todo símbolo vale desde o começo.

- **Ela abre depois do primeiro círculo que funcionar,** tocado por quem joga. Antes, giz branco na Âncora abre a lição do triângulo, com *Símbolos* e *Teoremas* ao alcance.
- **Cada peça entra quando funciona uma vez:** um símbolo, o que uma figura faz, a figura que gira, o círculo de fora, o de dentro, duas figuras juntas, uma medida em um canto, e as voltas, que contam como uma só. Uma mensagem diz o que entrou.
- **Uma figura traz os símbolos com que ela começa,** ou haveria figura conhecida que ninguém poderia abrir. Um quadrado traz *Eu* e *Rapidez*; o Passo traz o hexágono.
- **Outros caminhos:** guardar ou aprender uma Cifra ensina as peças dela; uma runa de manuscrito ou de epifania ensina o símbolo com o mesmo desenho; uma figura que o compasso já faz também conta.
- **O que está no chão vale ali,** mesmo que outra pessoa tenha riscado.
- **Pontos do lugar e Cifras nunca faltam,** porque só a janela os escreve.
- **O que falta vem por último, apagado,** sob *Ainda só à mão*. Ao passar o mouse, diz o que falta usar e como.
- **Quem já jogava não perde nada:** um jogador salvo antes disto (versão 3 ou menos do conhecimento) recebe tudo, também o que vier depois. No criativo, a janela é inteira.
- **O servidor confere:** uma função com peça que falta é recusada, com o nome dela.
- **Opção do servidor:** `chalk_window.windowLearns`, ligada de fábrica. Desligada, a janela é inteira para todos.
- **Não ensina ninguém:** magia que ninguém tocou, e a Âncora de mostra de uma aldeia.

Classes: `Pieces` (de que uma função é feita) e `ChalkPieces` (o que cada pessoa já usou). Testes: `PiecesTest` e `windowLearnsWhatWorked`. Capturas: grupo `learning`.

**Ficou de fora:** "levar até um ponto" (não existe nos círculos; *rumo a* um ponto existe, abaixo), rede, listas e figuras grandes (seguem na paleta e nos instrumentos), e giz colorido na mão ao abrir a janela.

Classes: `ChalkFunction` (a função e o que cabe em cada espaço), `FunctionLayout` (o lugar de cada peça), `ChalkPlan` (a guia), `ChalkScribe` (o servidor confere e risca), `ChalkFunctionScreen`, `FunctionWords` e `FunctionFloor` (a tela).

### Valores do lugar (26/12/2026)

Um lugar pode saber um valor por um nome. Hoje o valor é um **Ponto**: três números, *x*, *y* e *z*, e a dimensão deles. Quem guarda é um **sigilo**: giz em um bloco do chão, sem item e sem Âncora. Vem da seção *Valores do lugar e tipos* da proposta das Cifras.

**Guardar.** Giz branco no ar abre *Valores deste lugar*. O botão *Valores* da janela do giz e o giz em um sigilo abrem a mesma tela.

1. Escolher *Aqui*, o bloco em que se está, ou *Olhar*, o bloco na mira, até 16 blocos.
2. Dar um nome de até 18 letras. É a única coisa que se digita, e é só um rótulo. Maiúsculas não contam.
3. *Riscar o sigilo* gasta 8 blocos de linha. O desenho sai do nome: o mesmo nome dá sempre o mesmo desenho.

- **O ponto é o lugar do sigilo.** Com *Olhar*, é o bloco vazio encostado na face que está na mira.
- **O sigilo pede** um bloco vazio sobre chão firme, fora do desenho de uma Âncora e dos lados em giz de uma figura grande. A chuva não o lava.
- **Nada risca por cima de um sigilo.** Régua, compasso, símbolos, a janela, a guia dourada e os lados de uma figura grande recusam, brilham no lugar, dizem onde ele está e não gastam giz. Uma guia passa por cima, porque não deixa giz: é o caso do esquadro, e da régua e do compasso com a pessoa agachada.
- **Onde vale:** a até 64 blocos do sigilo, em linha reta, só no que está carregado, como o Acervo. Um lugar sabe até 64 valores, os mais próximos.
- **Um nome por lugar.** A tela recusa um nome que o lugar já sabe. Se dois sigilos iguais ficarem ao alcance da mesma Âncora, vale o mais próximo dela.
- **O tipo e o valor:** o símbolo cheio é um valor, e o contorno é o tipo. O tipo se guarda como árvore, com os tipos que a linguagem já tem (`RuneTypeExpression`): Ponto é a folha `block_pos`, e uma função é um galho. O que está atrás do nome diz de que espécie é, e hoje só existe `point`. Um sigilo de um tipo que esta versão não conhece fica como está e não diz nada.
- **Um valor que falta é nenhum,** nunca zero nem um lado qualquer. Quem o usa para.

**Usar.** Na janela do giz, cada ponto que o lugar sabe aparece no espaço *Para onde* de um empurrão, como *Rumo a casa*. O empurrão vai em linha reta da Âncora ao ponto, com a força de sempre e pelo mesmo preço. A distância não muda nada. As figuras em volta giram esse lado, como giram os outros.

- **Apagar o giz esquece o ponto.** A magia que o usa para, não cobra nada e diz o nome que falta. A janela também diz, e não risca.
- **O nome fica no desenho da Âncora.** Se alguém riscar outro sigilo com o mesmo nome, ela volta a agir, rumo ao ponto novo.

**Quem vê e quem apaga.** Todos por perto veem os valores, como veem o giz e o Acervo. Apaga quem está ao alcance e pode construir ali, com o giz, com o × da tela ou quebrando. O sigilo não guarda dono. Um mod de proteção decide como em qualquer bloco: ele é perguntado ao riscar e ao apagar.

**O servidor confere tudo.** O cliente manda só o nome e se é *Aqui* ou *Olhar*, nunca coordenadas.

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | No botão *Valores* da janela do giz, e no sigilo no chão |
| 2. Tradição, e para quê | Todas. Um empurrão que leva para casa, sem contar blocos |
| 3. Como quebra | Um sigilo apagado, ou o chão tirado de baixo dele. A magia diz o nome que falta |
| 4. O que o lugar muda | Tudo: é o lugar que sabe. A 65 blocos dali, ninguém sabe o nome |
| 5. O que a acorda | Nada. O sigilo não age. Quem age é o círculo que o usa, com os gatilhos dele |
| 6. Quem paga sem ninguém | Riscar pede uma pessoa com giz. Depois, ninguém paga pelo sigilo |
| 7. O que diz para fora | A mão vazia nele diz o nome, o tipo e os números |
| 8. O que a limita | 64 blocos, 64 valores, 18 letras, e só o que está carregado |

**Ficou de fora:** *levar até* um ponto e *a distância até* um ponto, porque os círculos não sabem fazer isso; os tipos Número, Direção e Quem; o contorno como argumento em um espaço; tipos criados pelo jogador; valores vivos; e a cópia do valor em uma Cifra.

### Ligar

- Um traço sozinho aparece como uma marca. Com vizinhos, vira linha.
- São 8 ligações possíveis: 4 lados e 4 quinas.
- **Quina:** só liga quando nenhum dos dois blocos entre os traços está riscado. Assim uma área cheia vira uma grade, não uma teia, e cada curva tem um só caminho.
- As linhas são planas. Não sobem nem descem degraus.
- Estruturas giradas ou espelhadas giram e espelham as linhas.

### Apagar

| O que | Efeito |
|---|---|
| Agachar e usar o giz no traço | Apaga na hora |
| Quebrar com a mão | Apaga na hora |
| Chuva, a céu aberto | Apaga aos poucos, pelo tique aleatório: em média, pouco mais de um minuto por bloco |
| Água ou lava corrente | Apaga ao passar |
| Fogo em um bloco vizinho | Queima o traço |
| Pistão, ou falta do bloco de baixo | Apaga na hora |

Nada disso devolve o giz. No Nether e no End não chove, então o traço fica. Neve não apaga. O **giz antigo** das ruínas também fica: nem a chuva nem o giz o apagam (`docs/E11M_RUINS.md`).

Agachado, o giz nunca risca. Isso evita um traço novo quando se erra o clique ao apagar.

## Segunda parte: figuras em volta da Âncora

### Desenhar

- Riscar uma linha fechada em volta da Âncora, na mesma altura que ela.
- **Marcar os cantos:** usar o giz outra vez no traço e escolher *Canto*. O traço ganha um ponto, e nenhum giz é gasto. *Só linha* tira a marca.
- Segurar o botão não pergunta nada: só conta um novo aperto, depois de 5 tiques sem uso. Sem isso, riscar com o botão preso abriria a tela a cada bloco.

Os cantos são marcados à mão porque o chão é uma grade. Um hexágono e um círculo pequenos ocupam quase os mesmos blocos, e só quem desenhou sabe quantos cantos quis fazer.

### O que vale como figura

| Regra | Valor |
|---|---|
| Cantos | 3 a 8, menos 7, a ângulos e distâncias iguais da Âncora |
| Raio | Até 8 blocos. É a média da distância dos cantos |
| Tolerância de cantos e lados | 1 bloco. O lado pode ser reto ou seguir o arco do círculo |
| Tolerância das linhas de uma estrela | 0,6 bloco, o bastante para a grade |
| Raio mínimo de uma estrela | 3 blocos. Menor que isso, ela enche o chão e não se distingue de um polígono |

Traços que não tocam a figura não atrapalham. Duas figuras que se tocam, mesmo em volta de Âncoras diferentes, contam como uma só linha e falham. Se houver mais de uma figura em volta da Âncora, vale a menor.

### O que a prova recebe

| Runa | Valor | Exemplo |
|---|---|---|
| `figure_turn` (Giro da figura) | Elemento do grupo cíclico de ordem *n*, com valor *k* | Hexágono: 1 de 6. Estrela de cinco pontas: 2 de 5 |
| `figure_radius` (Raio da figura) | Número | 4,3 |

As duas são do Tier II, só observam o mundo e só funcionam em uma Âncora. Em um talismã, a prova é recusada.

### Varredura da figura

Novo teorema de âncora. Consome a oferenda de ametista (ou o Resto equivalente) e lança até 8 criaturas que estão dentro da figura. Jogadores são ignorados. A direção é o norte girado um passo da figura, no sentido horário: o quadrado lança para o leste, o hexágono para 60 graus. O alcance é o raio da figura.

A prova é montada antes de pagar. Sem figura ou sem alvo, a oferenda não é gasta.

### Quando a figura falha

A Âncora diz o motivo e o bloco, contado a partir dela, e mostra faíscas no lugar. Isso aparece ao realizar uma prova que usa a figura e ao inspecionar a Âncora, mesmo vazia.

| Motivo | Quer dizer |
|---|---|
| Falta uma figura | Nenhuma linha tem 3 cantos marcados |
| Cantos demais | Mais de 8 na mesma linha, muitas vezes porque duas figuras se tocam |
| Canto longe demais | Passa de 8 blocos, mesmo com 1 de folga |
| Canto fora do lugar | Mais de 1 bloco longe do ponto certo |
| Sete cantos | Régua e compasso não dividem uma volta em sete |
| Canto sem ligação | A linha até o próximo canto está aberta |
| Traço fora da figura | Há um traço ligado à figura que não faz parte dela |

## Terceira parte: traço de gatilho

### Fazer

- Usar **pó de redstone** em um traço faz dele um gatilho. Gasta um pó, que não volta. O traço continua fazendo parte da linha e da figura, e pode ser também um canto.
- Usar redstone de novo não gasta nada. O aviso repete quantas Âncoras estão ligadas àquela linha, o que serve para conferir depois de mudar o desenho.
- Para desfazer, apagar o traço.

### Ligar

- A linha precisa **encostar em um dos quatro lados** da Âncora, na mesma altura, ou **formar uma figura** em volta dela. Uma linha que encosta é desenhada até a Âncora.
- O passo anda até 32 blocos de linha e chega às 8 Âncoras mais próximas.
- Uma figura só aceita os próprios traços. Por isso, para um teorema que usa a figura, o gatilho fica na própria figura.

### Disparar

| Situação | Efeito |
|---|---|
| Uma criatura pisa | A Âncora realiza a prova uma vez, com o custo normal |
| Ela continua no gatilho | Nada, até sair por mais de 5 tiques e pisar de novo |
| A prova é recusada | Nova tentativa a cada 5 tiques, enquanto a criatura estiver no gatilho |
| Várias criaturas pisam juntas | Uma prova vale para todas que estão no mesmo traço. A Âncora descansa 5 tiques entre dois disparos |
| Jogador agachado, ou quem pula por cima | Não dispara |

- A nova tentativa existe porque a criatura toca o traço antes de entrar na figura. Sem ela, uma varredura falharia por falta de alvo justo quando alguém entra.
- A prova é realizada entre dois movimentos da criatura, e não no meio do passo dela.
- Uma recusa solta fumaça na Âncora. Inspecionar a Âncora diz por que a última tentativa falhou, com a mão, com um passo ou com redstone. Quando há mais de uma linha a dizer, tudo vai para o chat, para uma mensagem não cobrir a outra. O motivo não é guardado quando o mundo fecha.
- Os avisos do gatilho saem no chat, porque não cabem na linha acima da barra.

### Acordar com redstone (E11½, parte 1)

É a primeira parte de "O caminho", na proposta de integração ao jogo: *um sensor de luz acende um altar*. Não há bloco novo. O mesmo traço de gatilho ouve a redstone.

- **O que serve:** qualquer sinal que chegue ao traço: alavanca, botão, placa de pressão, sensor de luz, pó, repetidor. O pó aponta para o gatilho.
- **Só o começo do sinal conta, uma vez.** Um sinal que continua não repete nem tenta de novo depois de uma recusa. Para tentar de novo, o sinal desliga e liga.
- **Fazer um gatilho ao lado de um sinal já ligado não dispara.** O aviso diz para desligar e ligar.
- **Não há ninguém ali.** Um círculo que age em *Eu* é recusado, e a Âncora diz por quê. Desde a parte 2, um Rol ligado por giz à Âncora dá um *Eu* a ele. Um altar aceso não precisa de quem o acendeu, porque serve quem está na área.
- **O preço é o de sempre**, tirado do que está na Âncora, no chão ou na Cisterna.
- **Só acende.** Redstone nunca apaga um altar, e nunca acorda um Rol nem uma broca. É a regra que os gatilhos já tinham.
- **Uma Âncora que está dando sinal não ouve redstone**, então nunca acorda a si mesma. Duas Âncoras podem acordar uma à outra em roda, como dois repetidores. Cada volta paga o preço, e acaba quando acaba o pagamento.

### Ler com o comparador (E11½, parte 1)

| Sinal | Estado | Quando |
|---|---|---|
| 0 | nada escrito | Sem desenho, teorema nem fatia |
| 1 | pronta | Dá para ler, e nada está em curso |
| 2 | trabalhando | Dando sinal, ou acesa e com efeito, ou medindo |
| 3 | espera pagamento | A última tentativa parou por falta de pagamento, ou está acesa e sem ele |
| 4 | recusada | O desenho não se lê, ou a última tentativa foi recusada por outro motivo |

- Os cinco estados e os números ficam em um lugar só: `AnchorState`.
- A recusa vale até a próxima tentativa que der certo ou até o desenho mudar. O motivo não é guardado quando o mundo fecha.
- **Câmaras e brocas** seguem com a leitura delas, de 0 a 15 (`docs/E11_GREAT_RITUALS.md`).
- **O pó de redstone lê outra coisa:** o sinal que a magia manda. A rede (*Sinal, Quantos*) também lê esse sinal, e não o estado.
- Com um comparador encostado, inspecionar a Âncora diz o número e o que ele quer dizer.
- **O comparador não quebra a simetria** do altar: ele e o repetidor não contam na estrutura (`docs/E6_STRUCTURES.md`).

### Em mundos que já existem

- Nada é gerado no terreno, e nenhum bloco precisa ser refeito.
- Um comparador que lia a força do sinal de uma Âncora passa a ler o estado. Quem quer a força usa pó.
- Um gatilho antigo que já estava ao lado de um sinal ligado pode disparar uma vez, na primeira mudança ao lado dele.

### As oito perguntas

1. **Onde aparece primeiro:** na lição *Acordar com redstone* do guia e no manual. Ruínas e aldeias são de partes seguintes.
2. **Tradição ou problema:** o problema da vigília: quem age quando ninguém está olhando.
3. **Como se quebra:** apagar o traço corta a ligação. O desenho e o altar ficam.
4. **O que o lugar muda:** a luz do dia, com um sensor. Clima e bioma são da parte 2.
5. **O que acorda:** um passo ou o começo de um sinal.
6. **Quem paga sem ninguém perto:** a Âncora, o chão ou a Cisterna. Sem pagamento, nada acontece, e o comparador dá 3. Longe de todos, em um chunk parado, nada acorda.
7. **O que diz para fora:** o comparador, a fumaça na recusa, e o motivo ao inspecionar.
8. **O que a detém:** um sinal vale uma vez, cada vez custa, e *Eu* pede alguém presente.

### O que ficou de fora

- Sentir o ambiente. Uma magia que acorda outra por giz, o ensaio e a opção do servidor sobre pessoas são da parte 2, abaixo.

### Uma magia acorda outra (E11½, parte 2)

O **Recado** no meio de um círculo comum diz: *quando esta magia agir, avise*. O aviso corre pelo giz que encosta na Âncora e acorda as que estão na outra ponta. O código é `ChalkWave`.

- **O aviso só sai se a magia agiu.** Uma recusa para a corrente ali. Apagar um altar não avisa, e um altar que já estava aceso não passa o aviso adiante.
- **Uma contagem com Recado** só avisa se houver alguém. Com zero, é recusada e nada é gasto. Só *Quantos* aceita o Recado: as outras medidas não dizem se há algo.
- **Esperar:** o símbolo *Tempo* na outra ponta de uma linha de giz que sai do Recado atrasa o aviso, 1 segundo por ponto. Sem pontos são 4.
- **O fio não tem lado.** Ele chega a todas as Âncoras que a linha toca, nos dois sentidos. Dois traços que se encontram pela quina são uma linha só: por isso a lição põe as três Âncoras em linha reta.
- **Quem começou é o *Eu* da corrente inteira.** Se a pessoa sai, morre ou muda de dimensão, o resto da corrente não tem ninguém.
- **Cada Âncora paga o próprio preço.**
- **Quem recebe:** as mesmas Âncoras que um gatilho acorda. Nunca um Rol nem uma broca. Um teorema inscrito recebe, mas não avisa.
- **Uma Âncora que acabou de agir por outro motivo** descansa 5 tiques, e o aviso espera por ela.
- **A corrente não é guardada.** Se o mundo fecha no meio, ela acaba ali. O que já agiu já pagou.

Os números ficam em um lugar só, `ChalkWave`:

| Número | Valor | Tipo |
|---|---|---|
| Âncoras por vez, com a primeira | 8 | Segurança |
| Blocos de linha entre duas Âncoras | 32 | Segurança |
| Vezes que uma Âncora age em uma corrente | 1 | Segurança |
| Espera entre uma Âncora e a próxima | 5 tiques | Equilíbrio, um palpite |
| Espera por ponto de *Tempo* | 20 tiques | Equilíbrio, um palpite |

- **Uma roda de giz para sozinha**, porque cada Âncora age uma vez. Um gatilho que acorda várias começa uma corrente só.
- **Uma roda que passa por redstone** começa uma corrente nova a cada volta. Duas Âncoras lado a lado param sozinhas, porque a que dá sinal não ouve redstone e um sinal que continua não repete. Quem monta de propósito um circuito com espera tem um relógio: cada volta paga, e ele acaba com o pagamento. Não há outro limite para isso.
- **O que se lê:** a Âncora diz quantas acordou, que falta giz, que o giz não chega a ninguém, ou que a corrente parou nas 8. Quem começou lê no chat onde ela parou e por quê.
- **Na tela:** *O que acorda esta magia* e *O que ela acorda depois* são ligações, em vermelho na que foi recusada. **Ensaio** mostra o caminho no mundo, só para quem pediu, sem gastar nada. Ele olha cada Âncora sozinha, como está agora, e segue até o fim mesmo onde a de verdade pararia. Só prevê círculos e o Altar de Correspondência.

### Magia automática em pessoas (E11½, parte 2)

**Automática** é a magia que nenhuma pessoa começou: por redstone, por uma rede, por uma criatura em um gatilho, ou por uma corrente que começou assim. A mão e o passo de uma pessoa não são automáticos, nem o que eles acordam. A opção é `automaticMagicOnPeople`, na configuração do servidor.

| Valor | Em quem ela pode agir |
|---|---|
| `ALTAR` | Quem está na área de um Altar de Correspondência aceso |
| `SIGNATURE` | Quem assinou um Rol ligado por giz à Âncora |
| `ALTAR_OR_SIGNATURE` (padrão) | Um dos dois basta |
| `ALTAR_AND_SIGNATURE` | Só um altar, e só em quem assinou |
| `ANYONE` (sem exigência) | Qualquer pessoa ao alcance |
| `NOBODY` (ninguém) | Ninguém |

- **Decidido em 26/12/2026:** o *Nada* da proposta tinha duas leituras, então virou dois valores: `ANYONE` e `NOBODY`. São seis ao todo.
- **`ANYONE` não muda as outras proteções:** a Proteção continua a servir só quem assinou, e só empurra pessoas com `wardPushesOutsiders`.
- **Por que este padrão:** mantém os altares acesos por redstone como eram, e fora deles só alcança quem assinou. `NOBODY` é mais rígido, mas apagaria o efeito desses altares em pessoas.
- **Círculo que diz *Eu*, sem ninguém:** age na pessoa mais próxima que assinou, dentro do alcance dele. Com `ANYONE`, na mais próxima, sem Rol. A pessoa lê um aviso. O lugar paga, mesmo que ela esteja no criativo.
- **Altar e Proteção** guardam se acenderam sem uma mão. A Proteção dá estados só onde a assinatura basta, porque quem ela serve já assinou. Empurrar quem está fora continua com `wardPushesOutsiders`.
- **Um gatilho no chão continua a agir em quem pisa**, em qualquer valor. A opção não protege de uma armadilha.
- **Triangulação e Gnômon** continuam a pedir uma pessoa presente.
- **Mundos que já existem:** um altar que já estava aceso conta como aceso à mão, até apagar e acender de novo.

### As oito perguntas da parte 2

1. **Onde aparece primeiro:** na lição *Uma magia acorda outra* e no manual. Ruínas e aldeias são de partes seguintes.
2. **Tradição ou problema:** a proposição que se apoia na anterior: cada passo só vale se o de antes valeu.
3. **Como se quebra:** apagar um traço corta a corrente ali. O desenho que fica ainda mostra o caminho.
4. **O que o lugar muda:** o que cada círculo já muda com a dimensão. A chuva lava o giz, então um teto guarda a corrente. O clima como gatilho é de uma parte seguinte.
5. **O que acorda:** mão, passo, redstone, rede ou outra magia.
6. **Quem paga sem ninguém perto:** cada Âncora, com o que há nela, no chão ou na Cisterna.
7. **O que diz para fora:** faíscas no giz, o comparador, o texto da Âncora e as ligações na tela.
8. **O que a detém:** uma vez por Âncora, 8 por corrente, o preço, e a opção do servidor para pessoas.

### O que ficou de fora da parte 2

- Um Recado de círculo que entra em um Juízo. O Juízo continua a ler o Recado da rede e o sinal de uma Âncora.
- Guardar uma corrente que estava no meio quando o mundo fechou.
- O ensaio de grandes rituais, de Câmaras, do Centro, do Coro, da Triangulação, do Gnômon, do Torno e de teoremas inscritos: ele diz que seriam acordados e não prevê o resto.

## Quarta parte: traçar com régua, compasso e esquadro

Primeira das quatro partes da linguagem geométrica (E5.7). O chão em volta de uma Âncora recebe traços exatos, que podem se tocar e se cruzar. O traço de bloco em bloco continua existindo e é o fio que leva um gatilho.

### Pontos

- Um instrumento só pousa em um **ponto que o desenho já tem**. No começo são o meio da Âncora e cada bloco inteiro nas quatro direções, até 8.
- Onde dois traços se cruzam, ou se tocam, nasce um ponto. As pontas de uma linha também são pontos.
- Por isso, só sai exata a figura que régua e compasso constroem. Um polígono de 7, 9 ou 11 lados não sai.
- O clique vale para o ponto mais próximo, a até 0,45 bloco. Clicar na Âncora vale para o meio.

### Instrumentos

| Item | Primeiro uso | Segundo uso | Agachado |
|---|---|---|---|
| Régua | Um ponto | Outro ponto: linha reta. A próxima linha parte dali | Só uma guia |
| Compasso | O centro | Um ponto por onde o círculo passa | Só uma guia |
| Esquadro | Uma linha reta | Um ponto: guia em ângulo reto com a linha | Apaga todas as guias |

- **Em um nó no ar,** a régua mostra a fileira de barras até outro nó (parte 8 de `docs/E12_METAMAGIA.md`). O uso no chão não mudou.
- Usar no ar, ou de novo no mesmo ponto, levanta o instrumento. Os instrumentos não se gastam.
- **Guia:** traço leve, tracejado e sem custo. Uma guia reta segue além das pontas. Ela só cria cruzamentos, não faz parte de figura nenhuma e só aparece com um instrumento na mão, ou agachado com giz.
- Com um instrumento na mão, os pontos perto da mira aparecem no chão, um quadro mostra o que será usado, e o próximo traço aparece antes de ser feito.

### Custo e limites

- Um bloco de linha por bloco de traço, arredondado para cima. O círculo de raio 4 gasta 26, e cada lado de um hexágono de raio 4 gasta 4.
- O chão precisa ser firme e livre em todo o caminho do giz.
- O desenho vai até 8 blocos e meio da Âncora, com no máximo 48 traços, guias incluídas.

### Apagar

| O que | Efeito |
|---|---|
| Agachar e usar o giz sobre um traço, guia ou símbolo | Apaga aquele. O símbolo sai antes do traço embaixo dele |
| Tirar o chão, ou pôr um bloco inteiro em cima | O traço some em até um segundo |
| Chuva, a céu aberto | Leva um traço de cada vez, em média um minuto e pouco cada |
| Quebrar a Âncora | O desenho inteiro some, porque está guardado nela |

### Ler

- Inspecionar a Âncora diz os círculos e as figuras em volta dela, de fora para dentro.
- Uma figura exata dá raio e giro à prova, sem cantos marcados, e vem antes da figura feita de blocos. Entre várias, vale a menor. Isso é para o teorema inscrito. Sem teorema, vale o que o círculo diz (sexta parte).
- Duas figuras iguais cruzadas são duas figuras: um hexagrama são dois triângulos.

## Quinta parte: símbolos nos vértices e no meio

Segunda das quatro partes da linguagem geométrica. Quem lê os símbolos é a Âncora, na sexta parte.

### Pôr

- Usar o giz em um **ponto que tem giz** abre a paleta: um vértice, um cruzamento, o centro de um círculo. Um quadro dourado mostra o ponto antes do clique.
- O símbolo do **meio** aparece em cima da Âncora. O giz branco abre a janela do giz (primeira parte), e o botão *Símbolos* dela leva à paleta do meio. Em um desenho que a Âncora ainda não lê, a paleta abre direto.
- Longe desses pontos, ou com o botão preso, o giz continua traçando de bloco em bloco.
- Cada símbolo gasta 8 blocos de linha. Trocar por outro gasta de novo. Mudar só os pontos é de graça.
- Os símbolos ficam a pelo menos um bloco um do outro, e são 32 no máximo.

### Símbolos

São os mesmos da fórmula, na Mesa de Prova. Nenhum é um símbolo comum da matemática.

| Pergunta | Símbolos |
|---|---|
| Quem | Eu, Criaturas, Criaturas hostis, Minério |
| Para onde | Para cima, Olhar, À frente, Passo, Para longe (cada um para o lado oposto ao da Âncora). *Rumo a um ponto* só vem da janela, porque leva o nome de um valor do lugar |
| Quanto | Impulso, Tempo, Quantos, Onda, Só os pontos |
| Volta | Do começo à meia volta, de oitavo em oitavo |
| Medida | Lugar, Velocidade, Juntar, Partir |
| Vira | Marca, Sinal, Recado |
| Estado | Os 12 estados que uma magia mantém, ou uma *propriedade* de um arquivo de dados (`docs/VERBOS.md`) |

- **Pontos:** os de "Quanto" e o Olhar levam de 0 a 8 pontos em volta. Cada um é um oitavo do máximo, e nenhum ponto é o valor de costume. Na paleta, as teclas de 0 a 8 também escolhem.
- **Anéis:** o símbolo ganha um anel, e os traços param antes dele. Quem responde "Quem" ganha dois, porque é por ali que a leitura começa. Um círculo traçado em volta do símbolo faz o papel do anel. As voltas não têm anel: elas marcam um círculo.

### Apagar

Um símbolo some como um traço: com o giz, sem o chão embaixo dos anéis, na chuva, ou com a Âncora. Ele não some quando os traços dele somem.

## Sexta parte: ler o círculo como fórmula

Terceira das quatro partes da linguagem geométrica. Uma Âncora **sem teorema** faz o que o desenho em volta dela diz.

### Ordem

1. **Círculo de fora:** até onde. **Círculo de dentro:** a partir de onde. Mais de dois não vale.
2. **Figura vazia em volta:** moldura. Gira a direção em *k/n* de volta. Várias somam os giros. Um polígono e uma estrela nos mesmos cantos: o polígono fala e a estrela gira.
3. **Figura com símbolos:** a frase. Começa no canto de quem (dois anéis) e segue o relógio. O número de cantos é o número de perguntas.

| Figura | Perguntas, em ordem | Faz |
|---|---|---|
| Linha | quem, até onde | Leva você, ou marca o bloco que você olha |
| Triângulo | quem, para onde, quanto | Empurra |
| Quadrado | quem, qual estado, em que nível, por quanto tempo | Dá um estado, cura ou purifica |
| Pentágono | o quê, qual medida, como juntar, até quantos, vezes quanto | Mede. O símbolo no meio diz no que vira: marca, sinal ou, para uma contagem, recado |

- **Canto vazio:** o valor de costume. Metade do máximo onde há pontos, "para cima" no triângulo, e no pentágono o que combina com o meio. Só o estado não tem valor de costume.
- **Um pentágono menor no canto de "quanto":** é calculado antes, e dá a força do empurrão. Cada coisa contada vale um ponto. Uma velocidade já é uma velocidade.
- **Onda no canto de "quanto":** junta o que uma onda soma entre duas voltas. Pede dois círculos em volta dela, cada um com uma volta, a menor no de dentro.
- **Olhar entre duas voltas:** na linha que leva "Eu", dois círculos assim em volta do Olhar são duas horas do sol, de 1/8 a 3/8 de volta. A linha sozinha age como sempre, e com um Gnômon em volta mede uma viagem longa (`docs/E7_RITUALS.md`).
- **Desenho sem símbolos:** não diz nada sozinho. Dentro de um Torno de Cavalieri é a fatia de uma construção, e a figura menor dentro dela é um furo (`docs/E7_RITUALS.md`).
- **Juntar:** até 3 frases. Empurrões no mesmo alvo se somam. Linha, marca e alquimia defensiva ficam sozinhas. Uma medida só se junta a outra que também vira sinal.

### Limites

- Os pontos são oitavos do limite que o servidor já impõe a cada runa. O círculo não alcança nada que um teorema não alcance.
- O círculo vira a mesma prova que um talismã usa, com os mesmos bloqueios por dimensão. O orçamento é 128, porque um lugar segura uma prova maior. A mesma pergunta em duas figuras é feita uma vez só.
- **"Eu"** é quem toca a Âncora ou pisa no gatilho, e só um jogador pode ser. Sem jogador, a recusa diz isso.
- **"Criaturas"** não inclui jogadores, e vale para as 8 mais próximas dentro do círculo.

### Preço

- **O lugar paga, a cada uso.** O preço é a soma das grandezas da prova, em pontos. Um ponto é um de Resto. Um fragmento de ametista paga 4, o mesmo valor que os teoremas usam.
- Vale primeiro a ametista jogada a até 2,5 blocos. Sem ela, uma Cisterna sozinha paga os pontos exatos. Não há troco de ametista.
- Os materiais que as runas pedem ficam jogados ali também. Um catalisador não se gasta, e pode estar em um Pedestal de Testemunha.
- Tudo é conferido antes de cobrar. Uma magia que não mudaria nada, como curar quem está inteiro ou repetir um efeito ainda ativo, não gasta nada. Isso vale também para o teorema inscrito na Âncora. Quem toca a Âncora no modo criativo não paga.

| Círculo | Pontos | Ametista | Também pede |
|---|---|---|---|
| Salto: Eu, Para cima, 2 pontos | 1 | 1 | |
| Linha: Eu, Olhar, 6 pontos | 4 | 1 | Pérola do fim |
| Varredura: Criaturas, Passo, 3 pontos | 12 | 3 | |
| Varredura: Criaturas, Passo, 7 pontos | 21 | 6 | |
| Aceleração e visão noctiluzente | 9 | 3 | |
| Resistência | 6 | 2 | Sal vital e matriz homuncular (fica) |
| Contar criaturas, em sinal | 3 | 1 | |

### Conferir

- Inspecionar a Âncora diz a frase em palavras e o preço. Pôr o símbolo que completa uma frase também avisa.
- Quando não dá para ler, ela diz o motivo e o canto, e solta faíscas nele. Nada é gasto.
- Com um teorema inscrito, o círculo se cala, e a inspeção diz isso.

## Sétima parte: figuras aprendidas

Última das quatro partes da linguagem geométrica. Quem já construiu uma figura não precisa repetir cada lado.

- **Aprender:** fechar uma figura com a **régua**, em volta da Âncora ou do centro de um círculo traçado. Vale para cada jogador, continua depois da morte, e o chat avisa. Guias não ensinam.
- **O que se aprende:** a forma, sem lugar nem tamanho. São 11: polígonos de 3, 4, 5, 6, 8, 10 e 12 cantos, e estrelas de 5, 8, 10 e 12 pontas de um traço só. Um hexagrama são dois triângulos.
- **Escolher:** usar o **compasso no ar** passa do círculo para cada figura aprendida, e volta ao círculo. A escolha fica no compasso. Nas mãos de quem não aprendeu, ele traça círculos.
- **Traçar:** o meio, e depois o primeiro canto. Os dois precisam ser pontos do desenho, como sempre. O traço aparece antes de ser feito.
- **Custo:** o mesmo giz que a régua gastaria. A figura sai inteira ou não sai: se um lado não cabe, falta chão ou falta giz, nada é gasto. Um lado que já existe não é cobrado de novo.
- **Agachado:** saem só guias, sem giz.

## Leituras do lugar (28/12/2026)

Um símbolo pode ser um número que ninguém escolheu: o do lugar. *Calor*, *Ordem*, *Claridade*, *Noite* e *Chuva* cabem no canto que pede *quanto*, *nível* ou *tempo*. Escolhas e números nossos, do plano de 28/12/2026.

- A leitura vai de 0 a 8 e vale como pontos de giz. É feita na Âncora, no instante em que o círculo age, e o preço segue o número.
- Com 0, nada acontece e nada é gasto.
- **Calor:** o ar vale 4, ou 3 onde neva, 5 no deserto e 6 no Nether. Se algum bloco encosta na Âncora, vale o que mais foge do ar; em um empate, o mais quente. Fogo apagado não conta. É a mesma escala do Motor de Carnot.
- **Ordem:** 4 + 3 × a ressonância do lugar, o campo que o Gnômon já sente.
- **Claridade, Noite e Chuva:** as mesmas leituras da rede (`docs/E9_NETWORK.md`).
- A Âncora diz o número lido agora, e de que bloco ele vem.
- Em um pentágono da rede, *Calor* e *Ordem* também são valores: acendem uma lâmpada ou decidem um *se*.
- Um altar guarda o número lido quando acende. Uma Folha dobrada leva o número lido na Âncora.
- **Recusas:** pontos de giz em volta de uma leitura, porque o número não é seu; uma Proteção, que vale por horas; e o talismã, que não tem lugar.

### As nove perguntas

1. **Quem encontra no mundo?** Quem anda: o mesmo desenho age diferente na neve, no deserto e ao lado da lava.
2. **Como se aprende?** Lição *Ler o lugar*, duas páginas do manual e o que a Âncora diz.
3. **Serve à automação?** Sim: em um círculo com gatilho, e como valor da rede.
4. **Conversa com outras magias?** O número é comum a empurrões, estados, tempo, motor e rede.
5. **E com a redstone?** Pelo pentágono da rede que vira sinal.
6. **Como se ativa?** Como qualquer círculo.
7. **Quanto custa?** O preço comum daquele número de pontos.
8. **Há abuso?** O número para em 8, como o giz, e nunca muda o preço para baixo sem mudar a força.
9. **O que um pacote muda?** `block_heat` e `engine_cold`, por bloco, e as faixas `engine.*_air_cold` e `order.*`.

## Linha de queda (28/12/2026)

O gelo do Motor de Carnot era uma conta escondida dentro dele. Agora a conta é do jogador: **o que cai do alto para o baixo ajuda a magia no caminho**. Escolhas e números nossos, do plano de 28/12/2026.

### A conta

Calor carrega desordem: o calor dividido por quão quente ele está. Essa desordem tem de ir a algum lugar, e o frio a aceita. O que sobra está livre:

> queda = 1 − baixo ÷ alto

É uma classe só, `drawing.Fall`, que o motor e o apoio chamam.

### Desenhar

- Uma linha reta com o mesmo símbolo nas duas pontas, *Calor* ou *Ordem*. As pontas ficam livres: o lado de uma figura não é uma linha de queda.
- Ela tem de encostar em um círculo ou em uma figura em volta da Âncora. Só uma por desenho.
- Cada ponta de *Calor* lê o bloco que mais foge do ar, até `fall.reach` blocos dela, para lava e água não tocarem no giz. Sem nenhum, lê o ar. A ponta mais alta é o começo, seja qual for.
- **Um bloco só serve à ponta mais perto dele,** também entre Âncoras diferentes. Um bloco de gelo não serve a uma vila inteira.
- *Claridade*, *Noite* e *Chuva* não caem de um lugar a outro, e a Âncora diz isso.

### O que ela dá

- **Apoio:** +1 ponto na força de um empurrão ou no tempo de um estado, com metade de queda, e +2 com três quartos. Soma com a mão livre e com uma leitura do lugar, até 8. O preço não muda, como na mão livre.
- **Motor:** a ponta mais baixa é o lado frio, que não precisa mais tocar no desenho.
- **O apoio é do lugar:** uma Cifra, uma Folha dobrada e o que um altar guarda não o levam. Uma voz do Coro o recebe.
- A Âncora diz as duas leituras, a parte livre e o apoio antes de cobrar.
- A janela do giz não mexe na linha, nem a escreve.

### As nove perguntas

1. **Quem encontra no mundo?** Lava, gelo, neve e deserto são as pontas. Quem anda acha lugares que já têm uma.
2. **Como se aprende?** Lição *Linha de queda*, duas páginas do manual, e a conta inteira na Âncora.
3. **Serve à automação?** Sim: vale também quando um gatilho ou a rede aciona o círculo.
4. **Conversa com outras magias?** Empurrões, estados, Coro e motor usam a mesma linha.
5. **E com a redstone?** Um pistão que tira o gelo tira o apoio.
6. **Como se ativa?** Não se ativa: vale enquanto as pontas estão lá.
7. **Quanto custa?** O giz e os blocos. O preço da magia não muda.
8. **Há abuso?** No máximo 2 pontos, nunca além de 8, e um bloco serve a uma ponta só. Se virar obrigação em todo ritual, o teto baixa em `ranges.json`.
9. **O que um pacote muda?** `fall.one_dot_percent`, `fall.two_dots_percent`, `fall.reach`, e os mapas `block_heat` e `engine_cold`.

## Lugares em ordem (29/12/2026)

Toda magia gasta ordem. Onde ela já cai sozinha, a magia aproveita. A *Ordem* de um lugar passa a ser algo que se procura, se constrói e se gasta. Escolhas e números nossos, do plano de 28/12/2026.

### De onde ela vem

| O que | Quanto | Onde se muda |
|---|---|---|
| O campo do mundo | 4 + 3 × a ressonância | `order.usual`, `order.per_resonance` |
| Estrutura antiga em volta | +2 | `order.structure` e a tag `mathmod:ordered` |
| Construção em volta: quatro lados iguais, raio 4, altura 5, peso 12 | +2 | `order.construction` e a estrutura `mathmod:order` |
| Quadrado que a mantém | +1 por ponto | `order.kept` e `order.remainder_per_square` |
| Monte de Borra, ou outro bloco que fale por si | vale 2, no lugar de tudo | mapa `block_order` |

- Tudo se soma e para em 8. A Âncora diz o número e cada parcela.
- **Monte de Borra:** 9 Borras, e volta a ser 9. A Borra é a desordem que o Disco tirou do minério. O plano dizia Ordem 1; ficou 2, porque com 1 qualquer lugar comum já daria os 2 pontos de apoio, e um nó não serviria para nada.
- **Quadrado com *Ordem* e *Aqui*:** vale no círculo em volta dele, ou em 4 blocos. Paga cada minuto adiantado, em Resto, o quadrado dos pontos. Dois quadrados não se somam: vale o mais forte.
- **O Gnômon só lê o campo do mundo.** Senão Resto faria mais Resto.
- Uma *Soma* em uma linha não procura construções em volta de cada fatia, por custo do servidor.

### A linha de queda com *Ordem*

Vale a mesma conta do Calor. De 4 a 2 cai metade: +1. De 8 a 2 caem três quartos: +2. Um monte serve só à ponta mais perto.

### Achar um nó

*Corda* no canto *para onde*, e uma linha com *Ordem* no começo e *Refinar* no fim. O empurrão vai para o lado em que a Ordem mais cresce, a partir do começo da linha. As regras estão em `docs/REFINAR.md`. Só o campo do mundo tem um lado: o que se constrói começa de uma vez.

**Medido em 29/12/2026**, em um mundo de teste, em planícies e na altura 270, com uma amostra a cada 8 blocos em 512 por 512: 15 nós, a uns 100 blocos um do outro, com Ordem de 6,1 a 6,8. Em outros biomas e alturas o número muda, e isso não foi medido.

### As nove perguntas

1. **Quem encontra no mundo?** Estruturas antigas e nós, de quem explora.
2. **Como se aprende?** Lições *Ordem que cai*, *Para onde a Ordem cresce* e *Quadrado: manter a Ordem*, a página *Um lugar em ordem* e o que a Âncora diz.
3. **Serve à automação?** Sim: o quadrado é da rede, e o apoio vale com gatilhos.
4. **Conversa com outras magias?** A mesma Ordem serve a empurrões, estados, tempo, somas e pentágonos da rede.
5. **E com a redstone?** Pelo pentágono que lê *Ordem*, e por um pistão que tira o monte.
6. **Como se ativa?** Construções e montes valem enquanto estão lá; o quadrado, enquanto a rede paga.
7. **Quanto custa?** Blocos, Borras, ou 1, 4, 9... de Resto por minuto.
8. **Há abuso?** O apoio para em 2 pontos, a Ordem para em 8, e o Gnômon não a sente.
9. **O que um pacote muda?** A última coluna da tabela.

E as três do plano: a explicação está no jogo, o número se lê na Âncora, e o monte, a linha e o quadrado servem a qualquer desenho.

## Aprender comparando (29/12/2026)

Fazer a mesma magia duas vezes, mudar uma coisa só e ver o resultado mudar é uma epifania. A regra e os nomes estão em `docs/PROGRESSION.md`, "Epiphanies By Comparing". Na janela, duas delas abrem escolhas novas, abaixo das etapas:

- **Linha de queda** (depois de *Queda*): sem linha, *Calor* ou *Ordem*. A janela acha um lugar ao lado, onde a linha encosta no círculo ou na figura e não muda a frase. Uma linha feita à mão fica onde está.
- **Giz** (depois de *Troca*): a cor do que falta riscar. Gasta o giz dessa cor, e o que já está no chão fica como está.

**Cifras e Proteção (30/12/2026).** Três epifanias a mais, com as mesmas regras: *Referencial* (a mesma Cifra escrita girada), *Regra* (outro número no Vão) e *Casca* (a mesma Proteção com outro alcance). Quem não conhece a Cifra que tocou não aprende com ela. As outras figuras grandes ainda não ensinam assim.

A linha e a cor não fazem parte da função: uma Cifra não as guarda, porque são do lugar e do pagamento.

### As nove perguntas

1. **Onde se vê primeiro:** no Caderno de campo, que faz a pergunta antes, e no manual, *Comparar*. O caso comum é tirar e pôr o gelo.
2. **Que tradição:** todas. É o método que elas dividem.
3. **Quando quebra:** se duas coisas mudaram, o caderno não diz nada.
4. **O lugar:** é a matéria da comparação: mesmo desenho, outro lugar.
5. **O que acorda, quem paga:** a mão, e o preço comum da magia.
6. **O que diz para fora:** uma frase no chat com o antes e o depois, uma vez.
7. **O que limita:** 24 desenhos lembrados.
8. **Explicado no jogo, número legível, peça que serve a outro ritual:** o caderno guarda os dois números, e a lei vale em qualquer desenho.
9. **KubeJS:** cada epifania é um arquivo (`docs/KUBEJS.md`).

## Instrumentos de bolso (29/12/2026)

Um instrumento nunca faz o que o giz não faz. Ele poupa gestos ou mostra um número. Qualquer pessoa o fabrica. Na mão de quem não teve a epifania, ele diz qual comparação falta (`item.LearnedItem`).

| Instrumento | Epifania | O que faz |
|---|---|---|
| **Cordel** | *Nó* | Dois toques em blocos, e ele diz a queda de *Calor* ou de *Ordem* entre os dois, com o que a causa, quanto fica livre e o apoio que uma linha ali daria. Lê como a ponta de uma linha lê (`Falls.between`) |
| **Lente de campo** | *Isolar* | Na mão, mostra setas a até 16 blocos, uma vez por segundo e só para quem a segura: para onde a Ordem do lugar cresce (`Orders.arrows`). Violeta é pouca Ordem, dourado é muita. Usar diz a soma de onde a pessoa está |
| **Estojo de giz** | *Troca* | Guarda até 1024 de cada giz. Tudo que risca gasta primeiro o giz solto e depois o do estojo (`item.ChalkPurse`). Em uma Âncora, diz a cor que a matéria em volta mais pagaria, ou a que o preço mais pede, e põe esse giz na outra mão |
| **Molde de bolso** | *Limite* | Copia o desenho em pé de uma Âncora, mesmo só em guia, e mostra a casca em tamanho real em qualquer bloco. Só quem usa vê. Uma broca não fecha casca, e ele a recusa |

- O estojo devolve tudo com agachar + usar, até para quem não tem a epifania, para o giz nunca ficar preso.
- A lente mostra só o campo do mundo. O que alguém construiu soma de uma vez, sem um lado em que cresce.
- O cordel avisa quando uma linha não caberia entre os dois pontos: ela é plana, e fica no alcance de uma Âncora.

### As nove perguntas

1. **Onde se vê primeiro:** no manual, *Instrumentos de bolso*, e ao usar um deles sem a epifania.
2. **Que tradição:** o cordel e a lente são dos Medidores; o estojo, dos Coletores; o molde, dos Construtores.
3. **Quando quebra:** eles não quebram. Sem a epifania, dizem o que comparar.
4. **O lugar:** é o que o cordel e a lente medem.
5. **O que acorda, quem paga:** a mão. Medir não custa nada.
6. **O que diz para fora:** frases no chat e desenhos no ar, só para quem usa.
7. **O que limita:** 64 blocos de cordel, 16 de lente, 1024 de cada giz.
8. **Explicado no jogo, número legível, peça que serve a outro ritual:** cada medida é a mesma que uma linha, um canto ou um motor leria ali.
9. **KubeJS:** `instruments.*` em `ranges.json`, e as quatro receitas são do sistema do jogo.

## Oitava parte: giz colorido (E5.2)

Decidido em 23/12/2026: **a cor diz como pagar**. Uma figura colorida aceita os materiais da grandeza dela no lugar da ametista. O efeito e o preço não mudam.

### Fazer

- São oito gizes, um para cada grandeza, na cor do testemunho preparado dela. Oito gizes rúnicos e um corante fazem oito.

| Corante | Grandeza | Corante | Grandeza |
|---|---|---|---|
| Amarelo | Energia | Azul | Informação |
| Cinza-claro | Inércia | Ciano | Precisão |
| Roxo | Espaço | Verde | Estabilidade |
| Laranja | Duração | Vermelho | Vitalidade |

- O giz rúnico, branco, continua como estava. Só ele traça linhas de bloco em bloco e inscreve teoremas.

### Traçar

- A régua e o compasso usam a cor do **giz que está na outra mão**, e gastam esse giz. Sem giz na mão, usam o branco do inventário.
- Traçar por cima troca a cor, só no pedaço coberto. O que já tem aquela cor não é cobrado de novo. Guias não têm cor.
- O anel de um símbolo tem a cor da linha embaixo dele. Qualquer giz põe símbolos.

### Ler

- Uma figura tem cor quando **todos os lados dela** são dessa cor. Basta um lado de outra cor para ela valer como branca. Uma linha entre dois símbolos segue a mesma regra.
- Uma figura menor, no canto de "quanto", soma a cor dela à da figura de fora.
- Círculos e molduras podem ter cor, mas não pagam nada: só paga quem fala.

### Pagar

- Cada figura colorida libera os pontos da sua grandeza que **ela sozinha** pede, e nunca mais do que o círculo inteiro pede. O que duas figuras pedem juntas é pedido uma vez só.
- Vale o que está jogado a até 2,5 blocos e que uma magia gastaria, testemunhos preparados incluídos. Cada unidade vale o mesmo que na preparação de um talismã. Catalisadores não pagam. A ametista paga sempre como ametista.
- Os materiais são gastos primeiro, os que valem mais antes. O resto sai da ametista ou da Cisterna.
- Nada é gasto à toa. Um material que vale mais do que falta fica no chão, e também fica o que não pouparia nenhuma ametista. Por isso a cor nunca encarece uma magia.
- Um item que serve a duas cores do círculo conta para uma só, e fica por último.

| Varredura com 7 pontos (21 pontos, 12 de energia) | Gasta |
|---|---|
| Triângulo branco | 6 ametistas, ou 21 de Resto |
| Triângulo na cor da energia | 9 penas e 3 ametistas, ou 12 penas e 9 de Resto |
| O mesmo, com elixir mercurial | 3 elixires e 3 ametistas |

### Pagar com Faísca

Decidido no plano de energia de 28/12/2026 (escolhas e números nossos). A Faísca (FE) já é energia, então ela paga uma figura **amarela**, e só os pontos de energia do preço. Vida, espaço e as outras grandezas não são energia, e nenhuma quantidade de Faísca as compra.

- Vêm primeiro os Acumuladores a até 4 blocos da Âncora, a distância de uma Cisterna, o mais perto antes. Depois vem tudo o que a rede do lugar guarda, em baterias de qualquer mod.
- Um ponto custa `circle.energy_per_point` em `prices.json`: 64.000 FE, o que um motor tira de 1 de Resto. Um pacote que baixar um número deve baixar o outro, ou o motor paga duas vezes.
- Os materiais jogados perto são gastos antes da Faísca, porque alguém os pôs ali. Só pontos inteiros são cobrados, e não há troco.
- Vale para tudo o que se paga em uma Âncora, também magia sem ninguém por perto. O talismã continua pagando com o que está na mochila.
- **Contra o abuso:** a Faísca nunca vira Resto nem ametista, e nenhuma magia fica de graça: o preço é o mesmo. Uma rede desligada não paga.

### Conferir

Inspecionar a Âncora diz as grandezas que um círculo branco pede. Com cor, diz quanto cada giz aceita e quanto vale cada material, ou avisa que a figura não pede aquela grandeza. Em uma figura amarela, diz também quanta Faísca pagaria essa parte.

## Giz encerado

Decidido no plano do mundo de 28/12/2026 (escolhas e números nossos). **A água leva o que está solto, e a cera prende.**

- Oito gizes de uma cor e um favo de mel fazem oito gizes encerados dela. São nove receitas comuns, em `data/mathmod/recipe/waxed_*.json`.
- **Risca debaixo d'água parada,** à mão, com régua, com compasso, pela janela e nas figuras grandes. Em água corrente ele também não pega. O giz comum é recusado onde há água, também com régua e compasso, que antes a ignoravam. Um desenho que já existia debaixo d'água continua como estava.
- **Nada o lava:** nem a chuva, nem a correnteza, que para diante dele. O fogo e a lava ainda o apagam. Um dedo não: é preciso agachar com um giz na mão. Um balde tira só a água.
- **O ônus vem da mesma explicação: a cera isola dos dois lados.** Um só traço encerado, e o desenho inteiro não recebe apoio de uma linha de queda. A linha também não leva o frio a um motor, nem disputa um bloco com outra linha. A Âncora diz por quê, e o desenho todo fica cor de cera.
- **O ônus também é uma ferramenta:** encerar isola um ritual do que está em volta, em terra ou no mar. O bônus da mão livre continua, porque vem da mão e não do lugar.
- **No mar há duas saídas:** encerar e riscar direto na água, ou erguer uma cúpula seca, riscar com giz comum e ganhar o apoio.
- Traçar com giz comum por cima não tira a cera. Traçar com giz encerado por cima do comum encera só o pedaço coberto.
- **Onde fica:** `Stroke.waxed`, `ChalkDrawing.waxed`, `ChalkGlyphBlock.WAX` e, na leitura, só `RuneAnchorBlockEntity.fallLine`.
- **Ficou de fora:** o sigilo de um valor do lugar e a Cifra grande em pixels não ficam debaixo d'água. Quem inunda um desenho de régua feito em terra não o apaga, como a chuva também não.

### Outras dimensões

Não há giz de uma dimensão, porque as cores são grandezas. Quem segue as regras de cada dimensão é o círculo: onde ela proíbe um aspecto da magia, a Âncora diz qual e nada é gasto. É a mesma regra dos talismãs. Hoje nenhum símbolo é aquático, então nenhum círculo é proibido no Nether.

### Em um altar

Com quatro Pedestais de testemunho em volta, um círculo de estados que duram acende o Altar de Correspondência em vez de agir uma vez (`docs/E7_RITUALS.md`).

## Verificação

- Testes do reconhecimento, sem o jogo: `ChalkFunctionTest` (toda função da janela tem um desenho que o leitor lê igual), `ChalkFigureTest`, `ChalkDrawingTest`, `DrawnPixelsTest`, `CircleReadingTest`, `CircleProgramTest` e `PlaceGlyphTest`.
- GameTests: `ChalkGestureGameTests` (o que o giz pergunta, as respostas e as recusas), `ChalkWindowGameTests` (a janela do giz no servidor), `PlaceValueGameTests` (os valores do lugar), `ChalkGlyphGameTests` e `ChalkFigureGameTests` (com os gatilhos), `WakeGameTests` (redstone e comparador), `ChainGameTests` (correntes e magia automática em pessoas), `InstrumentGameTests` e `CircleGameTests`.
- Capturas no jogo: grupos `chalk`, `window`, `figures`, `triggers`, `circles`, `learned`, `signs`, `values`, `readings` e `colors` de `docs/UI_PREVIEWS.md`.
