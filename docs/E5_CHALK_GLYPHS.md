# E5: glifos de giz

Regras de origem: `docs/W0_WORLD_LAYER_DECISIONS.md` e a E5 do `PLANO_MUNDO_MAGICO.md`.

## Primeira parte: riscar, ligar e apagar

O traço (`mathmod:chalk_glyph`) é um bloco fino, sem colisão e sem item próprio. Sozinho ele não muda nenhuma prova: quem lê os traços é a Âncora, quando eles formam uma figura.

### Riscar

- **Usar o giz em cima de um bloco** risca aquele bloco. O topo precisa ser firme e inteiro, sem líquido nem fogo ao lado.
- **Custo:** um giz por bloco riscado. O plano falava em durabilidade, mas um giz com desgaste não empilharia, e ele é ingrediente de oito receitas, sai de 4 em 4 e é vendido em pares.
- **Recusa:** o giz não é gasto, e um aviso curto diz onde dá para riscar.
- **Teorema de âncora:** continua no giz. Usar no ar troca o teorema, e usar na Âncora inscreve. Uma recusa no chão não troca o teorema.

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

Nada disso devolve o giz. No Nether e no End não chove, então o traço fica. Neve não apaga.

Agachado, o giz nunca risca. Isso evita um traço novo quando se erra o clique ao apagar.

## Segunda parte: figuras em volta da Âncora

### Desenhar

- Riscar uma linha fechada em volta da Âncora, na mesma altura que ela.
- **Marcar os cantos:** usar o giz outra vez no traço. O traço ganha um ponto, e nenhum giz é gasto. Usar de novo tira a marca.
- Segurar o botão não marca: só conta um novo aperto, depois de 5 tiques sem uso. Sem isso, riscar com o botão preso encheria a linha de marcas.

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
- **Não há ninguém ali.** Um círculo que age em *Eu* é recusado, e a Âncora diz por quê. Um altar aceso não precisa de quem o acendeu, porque serve quem está na área.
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

- **A opção do servidor sobre magia automática em pessoas.** A proposta a descreve, mas nenhuma das sete partes a lista. Hoje uma magia acordada por redstone alcança quem o desenho já alcançaria, sem ninguém por perto. Precisa de lugar antes de um servidor aberto.
- Sentir o ambiente, uma magia que acorda outra sem fio, o ensaio e *o que acorda esta magia* na tela.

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

- Usar no ar, ou de novo no mesmo ponto, levanta o instrumento. Os instrumentos não se gastam.
- **Guia:** traço leve, tracejado e sem custo. Uma guia reta segue além das pontas. Ela só cria cruzamentos, não faz parte de figura nenhuma e só aparece com um instrumento na mão, ou agachado com giz.
- Com um instrumento na mão, os pontos perto da mira aparecem no chão, um quadro mostra o que será usado, e o próximo traço aparece antes de ser feito.

### Custo e limites

- Um giz a cada 8 blocos de traço, arredondado para cima. O círculo de raio 4 gasta 4, e cada lado de um hexágono de raio 4 gasta 1.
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
- Usar o giz na **Âncora** escolhe o símbolo do meio, que aparece em cima dela. A paleta tem também o botão que inscreve o teorema do giz. Sem desenho em volta, o giz inscreve direto, como antes.
- Longe desses pontos, ou com o botão preso, o giz continua traçando de bloco em bloco.
- Cada símbolo gasta um giz. Trocar por outro gasta de novo. Mudar só os pontos é de graça.
- Os símbolos ficam a pelo menos um bloco um do outro, e são 32 no máximo.

### Símbolos

São os mesmos da fórmula, na Mesa de Prova. Nenhum é um símbolo comum da matemática.

| Pergunta | Símbolos |
|---|---|
| Quem | Eu, Criaturas, Criaturas hostis, Minério |
| Para onde | Para cima, Olhar, À frente, Passo |
| Quanto | Impulso, Tempo, Quantos, Onda, Só os pontos |
| Volta | Do começo à meia volta, de oitavo em oitavo |
| Medida | Lugar, Velocidade, Juntar, Partir |
| Vira | Marca, Sinal |
| Estado | Os 12 estados que uma magia mantém |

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
| Pentágono | o quê, qual medida, como juntar, até quantos, vezes quanto | Mede. O símbolo no meio diz no que vira: marca ou sinal |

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

### Conferir

Inspecionar a Âncora diz as grandezas que um círculo branco pede. Com cor, diz quanto cada giz aceita e quanto vale cada material, ou avisa que a figura não pede aquela grandeza.

### Outras dimensões

Não há giz aquático, porque as cores são grandezas. Quem segue as regras de cada dimensão é o círculo: onde ela proíbe um aspecto da magia, a Âncora diz qual e nada é gasto. É a mesma regra dos talismãs. Hoje nenhum símbolo é aquático, então nenhum círculo é proibido no Nether.

### Em um altar

Com quatro Pedestais de testemunho em volta, um círculo de estados que duram acende o Altar de Correspondência em vez de agir uma vez (`docs/E7_RITUALS.md`).

## Verificação

- Testes do reconhecimento, sem o jogo: `ChalkFigureTest`, `ChalkDrawingTest`, `DrawnPixelsTest`, `CircleReadingTest` e `CircleProgramTest`.
- GameTests: `ChalkGlyphGameTests` e `ChalkFigureGameTests` (com os gatilhos), `WakeGameTests` (redstone e comparador), `InstrumentGameTests` e `CircleGameTests`.
- Capturas no jogo: grupos `chalk`, `figures`, `triggers`, `circles`, `learned`, `signs`, `readings` e `colors` de `docs/UI_PREVIEWS.md`.
