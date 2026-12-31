# E11: os grandes rituais

Adotada em 24/12/2026, com a Proteção primeiro. Regras de origem: a E11 do `PLANO_MUNDO_MAGICO.md`. Uma figura no chão diz o que a magia faz, e cada canto dela é um desenho inteiro. Um perfil de giz em pé vai dizer onde ela vale (E11.2).

## Primeira parte: a figura grande

### Regras

- **O meio** é uma Âncora sem teorema e sem giz. Enquanto tem uma figura grande, ela recusa desenho pequeno e teorema.
- **O tamanho** é a distância até a Âncora do primeiro canto: de 12 a 24 blocos, em linha reta, na mesma altura. Os outros cantos seguem os ponteiros do relógio. O bloco de cada canto é o mais perto do lugar exato.
- **A figura** é uma que o jogador já aprendeu, escolhida no compasso. Compasso na Âncora do meio e depois na do canto: nasce uma guia dourada, de graça. Enquanto a mira está na segunda Âncora, a figura aparece antes de ser feita. Caixas douradas marcam os cantos sem Âncora, até a figura fechar. Depois, só para quem tem giz ou um instrumento na mão, porque um canto pode ficar vazio.
- **Os lados** se traçam um a um, com a régua de canto a canto (com ou sem Âncora no canto) ou com giz na guia. Só giz branco, um bloco de linha por bloco, como em qualquer traço. Agachado, o giz devolve um lado à guia. Sem nenhum lado em giz, apaga a figura.
- **O chão** tem que ser firme em todo o lado, fora os blocos das Âncoras. Onde falta, um brilho mostra o lugar. Se o chão cai depois, só aquele lado volta a ser guia. A chuva não lava estes lados, porque ninguém cobre uma figura deste tamanho.
- **O canto é de quem desenha nele.** Os lados param meio bloco antes do giz que há em volta da Âncora do canto.

### O que a figura diz

`GreatReading` não olha como os desenhos dos cantos são feitos, só o que cada um entrega (`Gives`).

| Figura | Verbo | Perguntas, no sentido do relógio |
|---|---|---|
| Quadrado | Proteção | quem (pessoas), qual estado (uma ação), em que nível (um valor), por quanto tempo (Resto) |
| Quadrado | Nexus | onde (uma Câmara), quantos (uma ação), de quanto em quanto tempo (Resto), o quê (um valor) |

- As perguntas giram até combinar com o que já está nos cantos. A que não pode faltar pesa mais que as outras juntas. Sem nada nos cantos, a primeira pergunta fica no canto do compasso.
- **Canto vazio** é um lugar sem Âncora ou uma Âncora sem giz. Vale o de costume, e só a primeira pergunta (*quem*, ou *onde* no Nexus) não pode faltar.
- **Canto errado** entrega outra coisa, ou tem giz que não diz nada. A Âncora do meio diz o que pediu e o que recebeu.
- **O Resto** vem de uma Cisterna no próprio canto, sem Âncora.
- **Um nível só.** Uma figura grande no canto de outra é recusada, e nem chega a ser lida.
- As outras figuras ainda não têm verbo. O triângulo é a broca de Arquimedes (sexta parte), ou a de Riemann quando um mastro está de pé no meio (sétima parte).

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
- **Fundir:** giz branco em um bloco-guia sobe por todos eles, pelo comprimento do traço, e eles viram um arco inteiro no mesmo lugar (`great_arc`). Cada pedaço lembra o bloco que era. Quebrar qualquer parte devolve os outros blocos ao lugar, e a parte quebrada cai como o bloco que era. Agachado, o giz desfaz o arco. Com tudo pronto dos dois lados, funde o círculo inteiro.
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
5. **O que a acorda:** a mão de quem assinou, uma rede, ou desde a E11½ um gatilho e o Recado de outra magia. Se ninguém a acendeu com a mão, a opção `automaticMagicOnPeople` diz se ela dá estados a quem assinou (`docs/E5_CHALK_GLYPHS.md`).
6. **Quem paga sem ninguém perto:** a Cisterna do canto, que um Gnômon enche. Sem ninguém do Rol dentro, não gasta.
7. **O que diz para fora:** a luz da Âncora, a linha (cheia, fraca, piscando), a tela e a biblioteca. Sinal no comparador é da E11½.
8. **O que a limita:** o preço, o repouso sem ninguém dentro, os 30 segundos quebrada e os 128 blocos. Ninguém entra no Rol sem assinar, e jogadores de fora não são empurrados.

### Classes

`drawing.RollDrawing` e `great.Roll` (sem Minecraft), `great.RollWords`, `great.WardView` (o que os clientes sabem). `ritual`: `GreatWard` (o que ela faz e guarda), `WardPlan` (o que os cantos dizem), `KeptStates` (dar um estado de novo, também usado pelo Altar). `network.RollErasePayload`. `client`: `WardShells` e `ShellDrawing`, que o ensaio também usa. Testes: `RollTest`, `RollDrawingTest`, `GreatShellTest`, `GreatWardGameTests`.

## Quarta parte: listas e funções

### Regras

- **Uma lista é uma linha de giz** que vai do símbolo do que se lista até a Âncora. Cada coisa vira uma **conta**, com valor de 0 a 8. O símbolo na Âncora diz o que o valor final vira: Sinal, Recado ou Sinete, como em uma contagem ou um Juízo.
- **Onde vale:** em uma Âncora na área de um Centro aceso, uma vez por segundo, de graça. Em Folhas, não.
- **A ordem na linha é a ordem das contas:** o que está mais perto do começo é feito antes.

| Na linha | Nome | O que faz |
| --- | --- | --- |
| Círculo com o centro na linha | Peneira | passa o item do meio, ou quem vale os pontos do meio ou mais |
| Círculo que só encosta, com um Vão e pontos | Cada um | a conta entra no Vão, e o resultado fica no lugar dela |
| O mesmo, com a Espiral no lugar dos pontos | Enrolar | a Espiral guarda o que se enrolou até ali, e todas viram um valor |
| Traço que corta a linha em ângulo reto | Primeiro | só a primeira conta passa |
| Traço que para na linha, em ângulo reto | Resto da lista | a primeira conta cai, e as outras seguem |

- **As funções:** o maior, o menor, a soma (até 8) e o que falta (o primeiro menos o segundo, nunca abaixo de 0). As duas perguntas se leem no sentido do relógio, a partir do ponto em que o círculo encosta na linha. Por isso o lugar do Vão muda o que falta em o que sobra.
- **De onde a Espiral começa:** os pontos dela. Sem pontos: 0 para o maior e a soma, 8 para o menor e o que falta.
- **O que se lista:**
  - um grupo de itens: uma conta para cada item do grupo, também para o que acabou. Um item só: uma conta. Tudo: uma conta para cada item que a rede tem. Do que há mais ao que há menos. Uma pilha vale 8, ou tantas pilhas quantos os pontos do símbolo;
  - Rol, Criaturas ou Hostis: quem está na área da rede, a partir do mais perto do desenho. O valor é a vida. Do Rol, só entra quem assinou um Rol dessa área. Criaturas não inclui jogadores.
- **A Âncora só aceita um valor.** Depois de enrolar ou de ficar com o primeiro, só cabe Cada um. O primeiro de uma lista vazia é 0, a não ser que ela tenha o Talvez (abaixo).
- **Sempre termina:** até 64 contas e 8 coisas na linha, ou 512 passos. Nada na linha volta atrás. Memória continua a ser do fio (`E9_NETWORK.md`), com um segundo por volta.

### Na tela

- O texto tem uma linha para cada coisa no traço e, embaixo, os valores das contas naquele ponto, até oito.
- *Como função*: o que é feito por último vem primeiro, como em `Sinal (enrolar (O maior) 0 (cada (O que falta 8) (qualquer um de “minérios brutos”)))`.
- As funções têm um painel próprio na paleta. A biblioteca diz "Percorre uma lista" e que ela dá um valor. O Quadro lista e desliga listas como contagens.
- Duas lições no guia 3D, com dez passos cada, do chão vazio ao pó de redstone: *Lista: o que mais falta* e *Lista de pessoas*, que começa pelo Rol. Uma terceira, *Talvez: casa vazia*, continua a segunda. No manual, oito páginas em *A lógica da rede*.
- **Um desenho pela metade diz o próximo passo.** Uma linha sem símbolo na Âncora pede o Sinal. Uma linha que chega inteira pede o círculo que encosta. Um Rol com algo a mais diz o que sobra, e um Rol assinado diz para que serve. Uma lista de pessoas vazia diz quem conta.
- **A lâmpada só acende ou apaga.** A força do sinal se vê no pó de redstone ou na tela. O comparador mostra o estado da Âncora (E11½).

### Escolhas desta parte

- A lista é da rede, e não um verbo da figura grande: ela dá um valor, e um valor já serve em fios, Sinetes, frases e no nível da Proteção.
- A composição é a ordem na linha. Círculos encostados um no outro não foram feitos.
- Ficaram de fora: guardar uma função em uma Folha ou em um canto, a peneira ao contrário e as camadas das brocas como lista (E11.6 e E11.7).

### As oito perguntas

1. **Onde se vê primeiro:** na lição do guia e no manual. Uma pronta no mundo é da E11½.
2. **Que tradição, e para quê:** proposta: os contadores de armazém, para saber o que falta antes do inverno. A decidir com as ruínas.
3. **Quando quebra:** a Âncora diz o que falta e em que ponto da linha. Uma ruína poderia trazer a linha sem a Espiral.
4. **O lugar:** a lista vê o que há na área: itens guardados, criaturas e pessoas. A chuva lava o giz sem teto, como o de outros desenhos.
5. **O que a acorda:** a batida da rede, a cada segundo. Sem Centro aceso, ela dorme.
6. **Quem paga sem ninguém perto:** ninguém. Contar é grátis, e o Centro já tem o preço dele.
7. **O que diz para fora:** redstone, Recado, Sinete, a tela, o Quadro e a biblioteca.
8. **O que a limita:** 64 contas, 8 coisas na linha, a área da rede e um valor de 0 a 8. Pessoas só entram depois de assinar.

### Classes

`drawing`: `Listing` (o que a lista faz) e `ListingReader` (a leitura do giz), sem Minecraft. `errand`: `Beads` (o que há na lista, no mundo) e `LogicPost`. Uma função nova é um valor de `Listing.Function`, um símbolo e os seus textos `errand.mathmod.list.*`. Testes: `ListingTest`, `NetworkGameTests.aListKnowsWhatIsMissingMost` e `aListKnowsWhoIsHurt`, `ListStepsGameTests` (as duas listas feitas clique a clique, pelos passos das lições), e o grupo `lists` da verificação visual.

### Talvez: quando não há nada

Uma lista vazia dá um número. Com *O menor*, dá 8: uma casa vazia parece uma casa em que todos estão bem. O símbolo **Talvez** separa "não há ninguém" de "o valor é 0".

- **Onde:** em cima da linha da lista, em qualquer ponto entre o começo e a Âncora. O lugar não muda nada, porque ele vale para a lista inteira. Um segundo Talvez é um símbolo que sobra, e fora de uma lista o desenho diz que falta a lista.
- **Sem pontos:** se não sobra nenhuma conta para virar valor, a resposta é **nada**. *Cada um* depois disso também não age.
- **Com pontos, de 1 a 8:** "se não houver, use este valor".
- **Sem o símbolo, nada muda.** Os desenhos que já existem dão os mesmos números de antes.
- **Uma conta que vale 0 é uma conta.** Só a falta de contas é nada.

| Quem lê | O que faz com *nada* |
| --- | --- |
| Redstone | apaga |
| Uma frase que usa o Sinete | espera, e diz que a lista está vazia |
| Um fio ou um Juízo | lê 0 |
| O nível de uma Proteção | fica no mínimo |

- **Na tela:** um traço na Âncora no lugar do número, e "Espera: nada. A lista está vazia e não dá valor." *Como função*, `talvez` ou `senão 2`. O traço não é notação matemática comum.
- **O símbolo:** uma taça vazia com uma conta pontilhada em cima. Fica na paleta em *Se faltar*, ao lado dos estados. É a escolha mais simples, e trocá-la é trocar `formula/maybe.png`.
- **Só valores.** Uma lista não devolve um plano de ação, com ou sem Talvez.

As nove perguntas:

1. **Onde se vê primeiro:** na lição *Talvez: casa vazia* e no manual. Nenhuma ruína o traz.
2. **Que tradição, e para quê:** proposta: os contadores de armazém, para não tomar um depósito vazio por um que não foi contado.
3. **Quando quebra:** sem ele, a lista volta a dar o número de sempre. Uma casa vazia acende a lâmpada da saúde, e quem vê procura o que falta.
4. **O lugar:** o que há na área da rede decide se há contas. A chuva lava o símbolo sem teto.
5. **O que a acorda:** a batida da rede, como a lista.
6. **Quem paga sem ninguém perto:** ninguém. Contar é grátis.
7. **O que diz para fora:** redstone apagado, a frase que espera, a tela e o Quadro.
8. **O que a limita:** um por lista, e um valor de 0 a 8. Não dá nenhuma volta a mais.
9. **O que um modpack muda:** o desenho do símbolo e os textos, por pacote de recursos. Não há preço nem receita. A leitura do desenho fica fechada, como a proposta do KubeJS pede.

**Para que serve no jogo:** uma lâmpada ou um alarme da saúde da casa que apaga quando todos saem, e uma Proteção que cai para um nível escolhido com a casa vazia.

Classes: `Sign.MAYBE`, `Listing.otherwise`, `ErrandReport.State.NOTHING` e `NetworkValues.nothing`. Testes: `ListingTest`, `NetworkGameTests.aListMayAnswerNothing`, o fim de `ListStepsGameTests` e o grupo `maybe` da verificação visual.

## Quinta parte: Nexus e Câmaras

Volume é capacidade, fatias são tipos, casca é preço.

### A Câmara

- **Desenho:** um só círculo em volta de uma Âncora e o símbolo da Câmara no meio, sem mais nada.
- **O sólido** é o que o arco em pé faria ao girar em volta da Âncora, no tamanho em que ele está: 1 bloco do arco é 1 bloco do sólido. Nada fica lá dentro, e o espaço continua livre.
- **O arco:** com o compasso pousado na Âncora, um círculo de raio 3 a 8, que dá uma esfera. Com a régua, um retângulo com o canto de cima na mira, que dá uma coluna ou um disco: raio de 2 a 8 e altura de 2 a 16. A régua só faz isso sobre uma Câmara. Guia, blocos, metade que basta, giz e devolução dos blocos são os da segunda parte.

| Medida | O que dá | Número (`remainder.json`) |
| --- | --- | --- |
| Volume | itens | 1728 por bloco |
| Altura | tipos de item | 8 por bloco |
| Superfície | Resto por hora | 1 a cada 50 blocos |

| Sólido | Itens | Tipos | Resto por hora |
| --- | --- | --- | --- |
| Esfera de raio 4 | 463 mil | 64 | 4 |
| Esfera de raio 8 | 3,7 milhões | 128 | 16 |
| Coluna de raio 2 e altura 16 | 347 mil | 128 | 4,5 |
| Disco de raio 8 e altura 2 | 695 mil | 16 | 10 |

- **Abrir e fechar:** um toque na Âncora. Fechada, não gasta, e o tempo pago fica. No modo criativo é grátis.
- **Quem paga:** a Cisterna do canto do Nexus, depois a Cisterna mais perto (até 4 blocos), depois 1 ametista por vez.
- **Quem alcança:** funis e canos, pela Âncora, e qualquer rede. Aberta na área de um Centro ou de um Nexus, entra sozinha no depósito.
- **Trancada:** sem Resto, sem o arco, sem o desenho, ou com um sólido pequeno para o que guarda. Nada se perde, e abre sozinha quando tudo volta.
- **Um tipo** é o item com os seus dados. Uma espada com nome é outro tipo.
- **Onde ficam os itens:** em um arquivo do mundo (`mathmod_chambers`), cada Câmara com um número. Tipos de um mod que saiu esperam por ele.
- **Quebrar a Âncora** de uma Câmara com itens deixa cair uma Câmara selada. O item só leva o número. Usado em outra Câmara pronta e vazia, passa tudo para ela, se couber. Não some no chão, não queima e não entra em outro recipiente.
- **Comparador:** 0 vazia ou trancada, e de 1 a 15 conforme enche.
- **Quem abre e fecha** é escolha do servidor, desde 27/12/2026. A opção é `great_rituals.chamberOpensFor`, em `mathmod-server.toml`:

| Valor | Quem abre e fecha a Câmara de alguém |
| --- | --- |
| `ANYONE`, o padrão | Qualquer pessoa, como um baú |
| `OWNER_OR_SIGNATURE` | Quem é dono, e quem assinou um Rol dessa pessoa, ligado por giz à Âncora |
| `OWNER` | Só quem é dono |

  - **Dono** é quem a abriu primeiro com a mão. Vai junto com os itens, também na Câmara selada: quem a carrega não a abre em outro lugar sem poder. Uma Câmara de antes desta opção é de quem a abrir primeiro.
  - **O Rol de outra pessoa não vale,** nem se quem é dono o assinou.
  - **Sem uma mão, ela não abre** nos dois valores de baixo. Redstone, rede ou Recado bastariam para passar pela tranca. Trancada por falta de Resto, continua a abrir sozinha.
  - **Quem administra** o servidor sempre pode.
  - **O que a opção não impede:** um funil encostado em uma Câmara aberta, e alguém que quebra a Âncora. Isso é de um mod que protege terreno.
  - A tela diz de quem ela é só onde a opção limita alguém.

### O Nexus

- **O que é:** o centro de uma rede, sem altar e sem testemunhas. A área é a casca do arco do meio, até 128 blocos.

| Canto | O que aceita | Vazio |
| --- | --- | --- |
| Onde | uma Câmara, mesmo ainda fechada | não acende |
| Quantos | um desenho que fabrica, ou que mantém uma quantidade em algum lugar | nenhuma frase tem preferência |
| De quanto em quanto tempo | Cisterna do Resto | paga a Cisterna perto do meio |
| O quê | uma lista de itens | entra de tudo |

- **Quantos:** as frases desse canto são feitas antes das outras.
- **O quê:** só entra nas Câmaras o que a lista lista e o que as peneiras de item dela deixam passar. Pontos, funções e cortes são sobre valores e não contam aqui. Baús da rede não obedecem à lista.
- **Até 8 Câmaras,** a do canto sempre, e depois as mais perto do meio.
- **Preço:** só o que ele carrega, como um Centro. Acender é grátis.
- **Quebrou:** se um canto, um lado ou o arco falha, ele se apaga e pede outro toque, como um Centro. As Câmaras não dependem dele.
- **Limites da E9 continuam:** 64 frases, 128 inventários, e só o que está carregado trabalha. Quem está mais perto de outro Centro aceso é dele.

### Escolhas desta parte

- A Câmara funciona sozinha e em qualquer rede, não só em um Nexus.
- Não há perfil livre: círculo e retângulo dão as três formas da proposta. Outros sólidos são da E14.
- **Ordem de preferência (30/12/2026):** os pontos no símbolo da Câmara, de 0 a 8. Em qualquer rede, a de mais pontos enche primeiro, e também é a primeira de onde a rede tira. Com pontos iguais, vale a ordem de antes. Ela fica na própria Câmara, e não no canto *o quê* da proposta, para servir também fora de um Nexus. Os pontos não mudam quais 8 entram.
- Um Nexus não se junta a outros Centros em triângulo.
- O símbolo da Câmara fica em *Para onde* na paleta, porque a linha *Onde* está cheia.
- A Câmara selada só vem de uma Câmara com itens, e não aparece no inventário criativo.

### As oito perguntas

1. **Onde se vê primeiro:** o arco em pé e a luz da Âncora, e as lições do guia. Uma pronta no mundo é da E11½.
2. **Que tradição, e para quê:** proposta: os contadores de armazém, para guardar a colheita de uma aldeia inteira. A decidir com as ruínas.
3. **Quando quebra:** ela se tranca, e a tela diz o que falta. Uma ruína poderia ter o arco sem alguns blocos e os itens ainda lá dentro.
4. **O lugar:** a chuva lava o giz sem teto, e a Câmara se tranca. A dimensão muda o alcance da Cisterna, mas não a capacidade.
5. **O que a acorda:** a mão, o Juízo de uma rede ao lado da Âncora, ou desde a E11½ um gatilho e o Recado de outra magia, que só abrem.
6. **Quem paga sem ninguém perto:** a Cisterna, que um Gnômon enche. Sem ela, a Câmara se tranca e guarda tudo.
7. **O que diz para fora:** a luz, o comparador, a tela, a biblioteca, e contagens e listas da rede.
8. **O que a limita:** o preço da casca, os tipos por altura e as 8 Câmaras por rede. Não mexe com pessoas. Quem pode abrir é escolha do servidor; o padrão é qualquer um, como um baú.

### Classes

Sem Minecraft: `great.GreatProfile` (agora também retângulo, com volume, superfície e fatias), `great.ChamberSize` e `drawing.ChamberDrawing`. `great.ChamberWords` (as frases). `ritual`: `GreatChamber` (uma Câmara), `ChamberVault` (o que todas guardam), `NexusPlan` (o que os cantos dizem) e `NetworkCenter` (a rede, com altar ou com figura grande). `item.SealedChamberItem`. Testes: `ChamberSizeTest`, `ChamberDrawingTest`, `GreatChamberGameTests`, `NetworkGameTests.aChamberIsAPartOfTheStore` e o grupo `chamber` da verificação visual.

## Sexta parte: a broca de Arquimedes

Um triângulo grande cava **uma galeria só**, em espiral, no nível da própria Âncora. O que ela tira vai para um baú ou para uma Câmara. É a primeira magia que usa a base de colheita e trabalho longo (`docs/P14_TERRENO.md`), e é experimental como ela.

### Os três cantos

No sentido dos ponteiros do relógio, a partir do primeiro:

| Canto | O que aceita | Vazio |
| --- | --- | --- |
| Para onde | uma Câmara, ou o desenho do Centro da rede com um baú encostado na Âncora dele | não cava |
| Quantos por segundo | um desenho que dá um número de 0 a 8 | 16 blocos por segundo |
| O quê | uma lista de itens, que serve de peneira | tudo |

- **Quantos por segundo:** cada ponto vale 2 blocos. Zero é repouso, e ela segue sozinha quando o número sobe.
- **O quê:** só sai o bloco que a lista lista e que as peneiras dela deixam passar. Vale o bloco como item, e não o que ele dá: `#c:ores` tira minérios. O resto fica, e a galeria não se abre.
- O baú é o primeiro com um lugar vazio, entre os que tocam a Âncora do canto.

### A ponta

- Com o compasso pousado na Âncora do meio, mira-se no ar, ao lado dela. A guia é um braço deitado, 2 blocos acima da Âncora, com um anel de 8 blocos na ponta.
- **O tamanho do braço é o Passo:** de 6 a 12 blocos, a distância de uma volta à outra. A guia aparece dos dois lados, e **um lado basta**. A galeria começa do lado construído.
- Blocos, giz branco, fusão e devolução são os do arco (segunda parte).
- O símbolo do Passo é uma escada com dois pontos, e flutua sobre o braço. É próprio do mod. Não é o *Passo* da paleta, que é de gatilhos.

### A galeria

| Medida | Valor |
| --- | --- |
| Alcance | 4 vezes o raio da figura: de 48 a 96 blocos |
| Começo | fora da figura e dos desenhos dos cantos: pelo menos 4 blocos além do raio |
| Largura e altura | 3 por 3, redonda, do nível da Âncora para cima |
| Comprimento | π × (alcance² − começo²) ÷ Passo |
| Preço | 1 de Resto, ou 1 ametista, a cada 64 blocos tirados |

Com raio 12, Passo 8 e o Centro da rede em um canto, são 748 blocos de comprimento e até 5673 blocos tirados, por até 89 de Resto. A 16 por segundo, uns 6 minutos.

O número de blocos e o preço são o máximo que a forma permite. O número exato diria quantos vãos há na pedra.

### Dois toques

1. **O primeiro só mostra.** No mundo, linhas por todo o caminho, também através da pedra, por uns 25 segundos. No chat: comprimento, blocos, preço, para onde vai a colheita e o aviso. Nada é gasto.
2. **O segundo cava,** se vier depois de 1 segundo e meio e antes de 1 minuto, com tudo igual ao que foi mostrado.

- **Quem acende:** só uma pessoa, com a própria mão, que possa construir ali. Rede, passo e redstone não acendem. Ela cava em seu nome, e precisa ficar no jogo e na mesma dimensão.
- **Quem para:** qualquer pessoa, com um toque, ou um "não" de uma rede. Recomeçar segue dali, sem pagar de novo.
- O botão *Ensaio* da tela mostra as mesmas linhas a qualquer hora.

### O que ela encontra

| No caminho | O que acontece |
| --- | --- |
| **Paredes, pisos e tetos de blocos simples** | **saem, como a pedra.** Ela não distingue uma casa de um morro |
| Baús, máquinas, portas, tochas, líquidos, rocha-mãe, obsidiana | ficam no lugar. Ela passa em volta, conta e diz quantos deixou |
| Lugar protegido | termina. Outro começo tenta dali |
| Chunk não carregado | espera, sem carregar nada |
| Baú cheio, quebrado ou longe; falta de Resto | espera e segue sozinha. Um baú novo, em outro lado da Âncora ou de outro tipo, serve |
| Figura, canto ou ponta quebrados | para na hora e avisa quem a acendeu |
| Outra broca | cada bloco sai uma vez só, para uma das duas |

O chão debaixo da galeria fica. Um líquido vizinho pode escorrer para dentro dela.

### Escolhas desta parte

- **Diferenças da proposta:** no máximo 16 blocos por segundo, e não 64, porque é o limite da base. O Passo vai até 12, e não 14, para o braço caber dentro da figura. A ponta é um braço com anel, porque um círculo solto ao lado do eixo não ficaria de pé.
- **Dois toques** em vez de uma tela com botão, para que ninguém comece sem ver o aviso.
- **Líquidos ficam.** A proposta não diz o que fazer com eles.
- **Peneirar só minério é barato:** paga pelo que sai, e não pelo que olha. É um palpite, até alguém jogar.
- **Mudar um canto pode empurrar o começo da galeria.** Aí o caminho é outro: ela para, ou recomeça do início, e passa de graça pelo que já é ar.
- **Sem camadas.** Uma galeria, um andar. Várias alturas não estão no plano desta parte.

### As oito perguntas

1. **Onde se vê primeiro:** a ponta em pé ao lado da Âncora, a lição do guia e o manual. Uma pronta no mundo é da E11½.
2. **Que tradição, e para quê:** proposta: os mineiros que seguiam a espiral para voltar sempre pelo mesmo caminho. A decidir com as ruínas.
3. **Quando quebra:** para, e a galeria fica aberta até ali. Uma ruína pode mostrar a ponta sem o anel e uma espiral que acaba em um rio.
4. **O lugar:** o que há na pedra decide o que ela deixa. A marca é a galeria, para sempre.
5. **O que a acorda:** só a mão. Uma rede pode parar, mudar a velocidade e pôr em repouso, mas não acender.
6. **Quem paga sem ninguém perto:** a Cisterna. Mas quem a acendeu precisa estar no jogo, e os chunks carregados.
7. **O que diz para fora:** a luz da Âncora enquanto cava, a tela com o quanto já andou, e um comparador, de 1 a 15 do caminho.
8. **O que a limita:** o alcance, 16 blocos por segundo, o preço, o baú, a proteção e a dureza 5.

### Classes

Sem Minecraft: `great.Gallery` (a curva e os lugares dela), e em `great.GreatProfile` a ponta. `ritual.GreatDrill` (os toques, o segundo a segundo, o que é salvo) e `ritual.DrillPlan` (o que os cantos dizem). `client.GalleryRehearsal` e `network.GalleryPayload` (as linhas do ensaio). Testes: `GalleryTest`, `GreatReadingTest`, `GreatDrillGameTests` e o grupo `drill` da verificação visual.

## Sétima parte: a broca de Riemann

O mesmo triângulo grande, com um **mastro** no eixo, vira uma **aposta**. A broca desce girando, uma folha a cada volta, e só procura minérios. Cada folha custa o dobro da anterior. O que ela achou só é seu quando ela volta. Não abre galeria. Usa a base de colheita e trabalho longo, e é experimental como ela.

### Como se distingue da outra broca

**Quem decide é a forma em pé, e não o chão.** O chão diz *o quê*: um triângulo é uma broca. A ponta diz *para onde ela vai*:

| Em pé, sobre a Âncora do meio | Broca |
| --- | --- |
| Nada, ou outro contorno que sobrou | de Arquimedes, à espera da ponta, como antes |
| Braço para o lado, com um anel (guia ou construído) | de Arquimedes, como antes |
| Mastro no eixo, com um anel no alto (guia ou construído) | de Riemann |

Nenhum triângulo já desenhado muda de sentido, porque o mastro não existia. Só a mira do compasso mudou: a menos de 3 blocos do eixo ela dava um braço de 6, e agora dá o mastro.

### O mastro

- Com o compasso pousado na Âncora do meio, mira-se no ar, bem acima dela. São 13 blocos: 5 em pé e um anel de 8 no alto.
- Tem um tamanho só, porque a altura da folha é sempre 8. Não tem metade: fica de pé inteiro. Custa 2 de giz.
- O símbolo do Passo flutua sobre o anel. Sobre um braço ele fala de afastar, e sobre o eixo, de descer.

### Os três cantos

| Canto | O que aceita | Vazio |
| --- | --- | --- |
| Para onde | uma Câmara, ou o desenho do Centro da rede com um baú encostado na Âncora dele | não começa |
| Quantas folhas | um desenho que dá um número. Mais de 6 vale 6. Zero: não começa | a pessoa decide depois de cada folha |
| O quê | uma lista de itens, que serve de peneira | todos os minérios |

Mesmo com uma lista, **só saem minérios** (a etiqueta `c:ores`, que outros mods também usam).

### A descida

| Medida | Valor |
| --- | --- |
| Alcance | 4 vezes o raio da figura: de 48 a 96 blocos, sem o miolo debaixo da figura |
| Uma folha | uma volta inteira, 8 blocos para baixo, em 64 segundos |
| Folhas | até 6, ou até o fundo do mundo |
| Preço | 32 de Resto na primeira, depois 64, 128, 256, 512 e 1024 |
| Quando se paga | em 8 partes por folha, uma a cada 8 segundos |
| O que cabe | 4096 minérios. Com isso ela volta |

- Uma Cisterna guarda 64. Da terceira folha em diante é preciso ter várias, ou enchê-las durante a volta. Sem Cisterna, sai 1 ametista a cada 4 de Resto.
- **Nada no mundo muda na descida.** Ela só olha.

### Dois toques, e uma decisão por folha

1. **O primeiro toque só mostra:** a primeira folha em linhas, também através da pedra, e no chat o alcance, o preço, o baú, o risco e o aviso. As outras folhas não aparecem, porque ninguém apostou nelas ainda.
2. **O segundo aposta,** com os mesmos tempos da outra broca. Só uma pessoa, com a própria mão, que possa construir ali.
3. **No fim da folha,** o chat diz quantos minérios ela achou e quanto custa a próxima. Um toque desce mais. Sem resposta em 30 segundos, ela volta sozinha.
4. **Na volta,** os minérios vão para o baú, dos mais fundos para os mais altos, até 16 por segundo e sem preço. Nada mais se perde.

O número de minérios é a única coisa que ela conta sobre a rocha: nem quais, nem onde.

### Como se perde, e o que não se perde

| O que acontece | Na descida | Na volta |
| --- | --- | --- |
| Falta Resto por 30 segundos | **perde a aposta** | não custa nada |
| Figura, canto ou mastro quebrados | **perde a aposta** | para. Consertar e tocar segue dali |
| Dois toques no meio de uma folha | **desiste.** O primeiro só avisa | um toque para, outro segue |
| A Âncora do meio quebrada | **perde a aposta** | **perde o que faltava trazer** |
| Quem apostou sai do jogo ou da dimensão | espera, sem gastar | espera |
| Chunk não carregado | espera, sem gastar | espera |
| Baú cheio, quebrado ou longe | não olha para ele | espera. Um baú novo serve |
| Minério em lugar protegido | conta como achado | fica no lugar, e ela segue |

*Perder a aposta* é perder o Resto já pago. Os minérios ficam onde estavam, e o mundo não muda.

### Escolhas desta parte

- **O preço sai em partes,** e não de uma vez no começo da folha: uma Cisterna só guarda 64, e assim o "se faltar Resto no meio", da proposta, pode mesmo acontecer. Há 30 segundos de aviso antes de perder.
- **Voltar é o que acontece sem resposta.** Quem se distrai fica com o que tem.
- **Só quem apostou decide** e desiste. Na volta, qualquer pessoa pode parar ou seguir. Quem segue passa a colher em seu nome.
- **Só sai minério,** para que ela nunca leve uma parede. Um minério usado em uma construção sai, e o aviso diz isso.
- **O que é duro demais nem é contado,** como os detritos ancestrais do Nether: a base não os colhe.
- **Lugar protegido não termina a volta,** ao contrário da outra broca: os minérios estão espalhados, e um vizinho protegido não deve segurar os outros.
- **Diferenças da proposta e do protótipo:** a rede não recebe tudo de uma vez, e sim até 16 por segundo, que é o limite da base. "Parar quando já há o bastante" depende do número no canto, lido no fim de cada folha. Desenhar o mastro usa o compasso, como toda ponta, e não um *Passo* de giz sobre o eixo.

### As oito perguntas

1. **Onde se vê primeiro:** o mastro com o anel no alto, a lição do guia e o manual. Um pronto no mundo é da E11½.
2. **Que tradição, e para quê:** proposta: os que desciam a escada em caracol e juravam que cada volta era outro lugar. A decidir com as ruínas.
3. **Quando quebra:** na descida a aposta se perde; na volta ela espera o conserto. Uma ruína pode mostrar um mastro tombado e Cisternas vazias em volta, com o minério ainda na rocha.
4. **O lugar:** a altura decide quantas folhas cabem, e a rocha, o que há nelas. A marca são buracos de um bloco, onde havia minério.
5. **O que a acorda:** só a mão. Um número no canto decide as folhas no lugar da pessoa. Redstone e o "não" de uma rede não a param, para que ninguém perca uma aposta por um fio.
6. **Quem paga sem ninguém perto:** as Cisternas. Mas quem apostou precisa estar no jogo, e os chunks carregados.
7. **O que diz para fora:** a luz da Âncora, a tela com a folha e o que foi apostado, o chat no fim de cada folha, e um comparador: o número da folha na descida, 15 na volta.
8. **O que a limita:** 6 folhas, o fundo do mundo, o preço que dobra, 4096 minérios, o baú, a proteção e a dureza 5.

### Classes

Sem Minecraft: `great.Descent` (a volta e as folhas) e, em `great.GreatProfile`, o mastro. `ritual.GreatDescent` (a aposta, o segundo a segundo, o que é salvo). Os cantos são lidos por `ritual.DrillPlan`, como na outra broca. `network.DescentPayload` e `client.GalleryRehearsal` (o ensaio). Testes: `DescentTest`, `GreatProfileTest`, `GreatReadingTest`, `GreatDescentGameTests` e o grupo `riemann` da verificação visual.
