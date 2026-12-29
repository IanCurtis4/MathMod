# Formas livres

O arco em pé era um círculo ou um retângulo. Agora quem joga monta o perfil que quiser, e ele gira do mesmo jeito.

## Parte 1: perfil livre

Vale na Proteção, no Nexus e na Câmara. No Nexus, só a largura conta: ele alcança uma área redonda.

### Como se desenha

1. Pouse a **régua** na Âncora do meio e mire no ar. Cada uso põe um canto, em blocos inteiros.
2. O perfil fecha sozinho. Do primeiro canto, uma linha desce até o chão e vai até o eixo. Do último, uma linha vai reta até o eixo.
3. Um canto no eixo termina o perfil e solta a régua. Usar de novo no último canto o tira.
4. Com o **compasso** pousado, a mira curva o lado mais perto, no arco que passa por ela, para fora ou para dentro.
5. Metade dos blocos e giz branco fundem tudo, como no círculo. Giz agachado apaga a guia.

O primeiro canto sozinho dá o retângulo de antes. Um cone são dois usos: um canto no chão e outro no eixo.

Limites, em `great.Outline` e `great.GreatProfile`: raio 8, altura 16, 9 cantos. Um lado curva no máximo até meio círculo, de meio em meio bloco. Um perfil sem volume, ou que cruza a si mesmo, fica só na guia, e o jogo diz por quê.

### A casca

| | Regra |
| --- | --- |
| Tamanho | o perfil vezes o raio da figura no chão. A parte mais distante para no limite `great_reach` |
| De onde cresce | da altura em que o perfil é mais largo. Um cone largo no chão fica de pé nele; um losango desce pela metade |
| Fundo | desce 4 blocos ao crescer, para que ninguém fique em pé sobre a borda. Vale também para o retângulo |
| O que empurra | só a borda, para o lado que sai dela mais depressa. Onde ela se inclina sobre alguém, o empurrão é na horizontal |
| Preço | a área da casca, na mesma medida da esfera. A esfera custa o que custava |
| Volume | a soma das fatias, cada uma um cone sem a ponta. Serve à Câmara |

### As perguntas

1. **Onde se vê primeiro:** a guia dourada ao mirar, a lição *Perfil livre* e o manual. Uma ruína com um perfil diferente fica para depois.
2. **Que tradição:** proposta, a dos Construtores.
3. **Quando quebra:** como o arco: quebrar uma parte devolve os blocos.
4. **O lugar:** um teto baixo cabe onde uma esfera não cabe, e custa menos.
5. **O que acorda, quem paga, o que diz para fora:** iguais aos da Proteção, do Nexus e da Câmara.
6. **O que limita:** os números acima e o limite da casca.
7. **KubeJS:** o preço por área e o limite da casca já estão em arquivo. Raio, altura e cantos são limites de desenho, fechados.
8. **Explicado no jogo, número legível, peça que serve a outro ritual:** o perfil diz raio, altura, alcance, preço e blocos que faltam antes de qualquer bloco. O mesmo perfil serve a três rituais.

### Classes

`great.Outline` (cantos, medidas, borda) e `great.OutlineWords`. `great.GreatProfile` guarda o perfil e lê a mira, e `great.GreatShell` o faz crescer. Testes: `OutlineTest`, `GreatWardGameTests.aWardInTheShapeOfACone` e `GreatChamberGameTests.aRulerPutsOneCornerAfterTheOther`.

## Parte 2: movimento

O perfil já girava. Agora ele também sobe, se afasta e torce enquanto gira. Uma hélice não é uma forma pronta: é um círculo ao lado do eixo que sobe a cada volta.

### Como se desenha

1. **Um perfil fora do eixo.** Agachado, com o **compasso** pousado, o primeiro uso põe um centro e o segundo um ponto do círculo. Agachado, com a **régua**, o primeiro canto fica solto, e usar de novo nele fecha o perfil. Só girando, ele deixa um anel de meio vazio. Também vale na Câmara.
2. **O movimento.** Com o perfil fechado, pouse o **esquadro** na Âncora do meio e mire onde o perfil deve estar **depois de uma volta**.
   - Mais alto, ele sobe. Mais longe do eixo, ele se afasta.
   - O mesmo lugar de novo dá mais uma volta, até 8. Depois da oitava, volta à primeira.
   - Agachado, ele torce mais 1/8 de volta em torno do próprio centro.
   - Mirar onde ele já está, sem torção, tira o movimento.
3. A guia dourada mostra o perfil depois de cada volta e o caminho do centro. O movimento pode mudar com o perfil já em pé, sem gastar blocos.
4. Um lado em pé faz um caminho. Os dois fazem dois, opostos.

Um perfil novo perde o movimento; curvar um lado o mantém. O que passaria pelo eixo é recusado, com aviso. Limites, em `great.Motion`: 8 voltas e 8 blocos por volta para cada lado.

### A casca

| | Regra |
| --- | --- |
| Tamanho | como na parte 1. O que conta para o limite é a parte mais distante de todo o caminho |
| O que empurra | a parede do tubo, para fora dele, e portanto também para o eixo. Entre duas voltas não há nada |
| Dentro | quem do Rol está dentro do tubo. No vazio do meio ninguém está dentro |
| Preço | a área que se vê de fora. Voltas que se cobrem pagam uma vez |
| Tempo | cada volta leva 5 segundos para se formar, até 12 no total |

### As brocas

As duas seguem a mesma regra: a de Arquimedes só se afasta, a de Riemann só desce. `Gallery` e `Descent` fazem a conta por `Motion`, e os números delas não mudaram. O gesto delas continua o próprio.

### As perguntas

1. **Onde se vê primeiro:** a guia ao mirar, a lição *Movimento do perfil*, o manual e as próprias brocas. Uma ruína fica para depois.
2. **Que tradição:** proposta, a dos Medidores, que olham o caminho.
3. **Quando quebra, o que acorda, quem paga, o que diz para fora:** iguais à Proteção.
4. **O lugar:** um morro ou uma torre pode ter um caminho protegido em volta, com o meio livre.
5. **KubeJS:** preço por área e limite da casca já estão em arquivo. Voltas e passos são limites de desenho.
6. **Explicado no jogo, número legível, peça que serve a outro ritual:** a mira diz voltas, passos, alcance e preço. O manual diz a regra e não dá a receita da hélice.

### Classes

`great.Motion` (a regra) e `great.Swept` (o sólido que fica). Testes: `MotionTest` e `GreatWardGameTests.aWardThatGoesUpAsAHelix`.

## Parte 3: ampliar

Uma Cifra é uma função. Escrita no meio de uma figura grande, ela é chamada para cada um que está dentro da forma em pé. O pulo do talismã vira o pulo de todos.

### Como se desenha

1. Uma figura grande com **um canto por pergunta da Cifra**: triângulo para um empurrão, quadrado para um estado.
2. A Cifra na Âncora do meio, com giz branco, pequena ou grande. Pode vir antes ou depois da figura.
3. O arco ou o perfil em pé, com ou sem movimento. Ele diz **onde**, no lugar dos anéis do círculo.
4. Um toque no meio age **uma vez**. Gatilho, nota e redstone também.

Sem Cifra, valem os verbos de antes: o quadrado protege ou junta a rede, e o triângulo cava. Apagar a Cifra os devolve. Com uma magia acesa ou uma broca em trabalho, a Cifra não entra.

### Os cantos

Canto vazio mantém a resposta da Cifra. As perguntas correm no sentido horário, e começam onde mais cantos servem, como nas outras figuras.

| Canto | O que serve | O que troca |
| --- | --- | --- |
| Quem | um Rol | só quem assinou, em todas as figuras da Cifra do mesmo tipo |
| Para onde | um círculo ou Cifra com um só triângulo | a direção, e só ela |
| Qual estado | um círculo ou Cifra com um só quadrado | o estado, e só ele |
| Quanto, em que nível, por quanto tempo | uma medida que vira sinal ou uma contagem da rede | os pontos, de 1 a 8. Com 0 nada acontece. Um Coro não serve, porque não é um número |

### Quem recebe, e o preço

- *Eu* é cada pessoa dentro. *Hostis* e *criaturas* são as de dentro, nunca pessoas.
- Até 32 por vez, os mais próximos primeiro (`great_figures.spread_creatures`).
- O lugar paga no meio, uma vez por criatura, o mesmo que uma Cifra em uma lista. Todos são conferidos antes, e quem não receberia nada não custa.
- Uma pessoa empurrada cai sem se ferir. Um estado que fere não aceita um Rol.
- Resistência e Absorção só chegam a quem tocou, como já era nas listas. Para os outros, a Proteção e o altar.
- Sem uma mão que comece, vale a regra do servidor (`automaticMagicOnPeople`), e um Rol no canto conta como assinatura.

### O que ficou de fora

- Uma forma que gira não faz ninguém girar: o movimento só diz onde.
- Só empurrões e estados. Linhas, medidas e selos não se ampliam.

### As perguntas

1. **Onde se vê primeiro:** a tela da Âncora diz a pergunta de cada canto, e há a lição *Ampliar uma Cifra* e o manual. Uma ruína fica para depois.
2. **Que tradição:** proposta, a dos Compositores, que falam a língua das funções.
3. **Quando quebra:** figura, arco ou pixel que falta dizem qual é, e nada se gasta.
4. **O lugar:** a forma cabe no vale, na torre ou na sala.
5. **O que acorda, quem paga, o que diz para fora:** toque, passo, nota ou redstone; o que está junto da Âncora do meio; o comparador, como em um círculo.
6. **O que limita:** 32 criaturas, 128 blocos e o preço por criatura.
7. **KubeJS:** o número de criaturas em `ranges.json`, e o ritual se desliga em `rituals/spread.json`.
8. **Explicado no jogo, número legível, peça que serve a outro ritual:** agachado, a Âncora lista quem está dentro, quem fica de fora e o preço. Qualquer Cifra de empurrão ou estado serve.

### Classes

`ritual.GreatSpread` (os cantos trocam as respostas), `program.EachCast.inside` (a chamada para cada um), `great.GreatReading.Middle` e os verbos `SPREAD_PUSH` e `SPREAD_KEEP`. Testes: `GreatReadingTest` e `GreatSpreadGameTests`.
