# Matéria, energia e tempo ("E15")

Uma parte por seção. A proposta é `entrega/propostas/E15-materia-energia-e-tempo.md`.

## Parte 1: a Folha dobrada

Uma Folha ritual em branco, usada na Âncora de uma magia pronta, guarda essa magia para ser lançada uma vez, em qualquer lugar.

### Dobrar

- O lugar confere tudo o que conferiria para agir, e não age. Ele paga `rituals.folded_times` vezes o preço do ritual. Uma recusa não gasta nada.
- Em uma Âncora com Cifra, o uso comum **copia** a Cifra, como antes. Agachado, **dobra**. Só dobra quem conhece a Cifra.
- A conta usa os valores do lugar no momento de dobrar. O bônus da mão livre fica no chão, como em qualquer cópia.

| O que se dobra | O que a Folha faz | Preço antes de multiplicar |
| --- | --- | --- |
| Círculo comum | O mesmo efeito, com quem lança no centro | o do círculo |
| Altar de Correspondência | Dá o estado, pelo tempo escrito, a quem estiver a até `folded.altar_reach` blocos | acender uma vez |
| Coro Harmônico | A onda, com a força do acorde de quando foi dobrada | o do círculo |
| Triangulação, com o triângulo fechado | Volta ao canto onde foi dobrada, até onde a linha alcança. O canto precisa estar de pé, na mesma dimensão | uma viagem |
| Gnômon, com as duas horas medidas | A viagem longa, para onde se olha. A Folha só se gasta na chegada | uma viagem |
| Torno, até `folded.solid_blocks` blocos | Ergue a peça inteira no bloco olhado, com blocos do inventário. É tudo ou nada, e só preenche o vazio | os pagamentos da peça |

### O que não se dobra

- O que trabalha sempre no mesmo lugar: rede, figuras grandes, Rol, Câmaras e um teorema inscrito.
- O que fala do lugar: contas, sinais, recados e pontos com nome.
- Selar blocos, e levar blocos selados.
- Um ritual incompleto, ou desligado pelo servidor.

### Lançar

- A Folha se gasta só quando a magia acontece. No criativo, não se gasta.
- O descanso é o do talismã, e os dois o dividem.
- Valem as constantes da dimensão de quem lança. Um ritual ou uma runa que o servidor desligou depois é recusado, e a Folha fica.
- Em uma Âncora, uma Folha dobrada não se abre, para ninguém gastá-la por engano.
- Uma Folha de uma versão mais nova fica como está, com um aviso.

### Escolhas nossas

A pessoa pode mudar qualquer uma: agachar para dobrar uma Cifra; a venda pelo matemágico, por 3 esmeraldas, de Cifras já dobradas; o alcance do altar contado de quem lança; e o preço em dobro, que veio da proposta.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Nas trocas do matemágico aprendiz, ao lado da Cifra que ele ensina. Também na lição *Dobrar uma magia* e no manual |
| 2. Tradição, e para quê | Coletores: levar o trabalho junto. É só um ponto de vista, e não tranca nada |
| 3. Como quebra | A que volta a um canto deixa de funcionar quando o canto cai. Nenhuma ruína ensina isto ainda |
| 4. O que o lugar muda | Onde se dobra: a força do Coro, o canto, o molde. Onde se lança: o alcance da dimensão, e o sol, para a viagem longa |
| 5. O que a acorda | Só a mão |
| 6. Quem paga sem ninguém | Já foi paga ao dobrar |
| 7. O que diz para fora | O ícone de carta, a dica com tudo o que ela faz, e o motivo de cada recusa |
| 8. O que a limita | Um uso, o preço maior, o descanso, e as mesmas permissões de quem lança com a mão |
| 9. O que se edita | `rituals.folded_times`, `folded.altar_reach`, `folded.solid_blocks` e `sold_folded` em cada Cifra do mundo |

### O que ficou de fora

- Mais de um uso por Folha. É uma melhoria para depois.
- Uma ruína que ensine a dobrar.

### Classes

- `fold/`: `FoldedMagic` (o que a Folha guarda, no formato das Cifras), `Folding` (dobrar e lançar), `FoldedWords` (a dica).
- `drawing/Foldable` (o que fala do lugar), `ritual/FoldedSolid` (a peça), `ritual/FoldedTrips` (a viagem que espera), e um método em cada ritual.
- Testes: `FoldedMagicGameTests`, e um em cada teste de Triangulação, Gnômon, Torno, Cifras e matemágico. Capturas: grupo `folded`.

## Parte 2: a hora do dia

O Gnômon de Eratóstenes lê o sol. Com outra linha de giz, a mesma estrutura o leva a uma hora.

### O desenho

- Uma linha com *Sol* em uma ponta e uma volta na outra, na estrutura do Gnômon completa, com céu aberto em cima.
- A volta diz a hora: começo da volta, nascer do sol; um oitavo, meio da manhã; um quarto, meio-dia; três oitavos, meio da tarde; meia volta, pôr do sol. A noite não se escolhe.
- *Sol* só vale nessa linha. Sem a estrutura, ela não faz nada.

### A corrida

- O sol só anda para a frente. Do meio-dia ao nascer do sol, passa pela noite, e o dia seguinte conta como novo.
- Cada oitavo de volta leva `sun.seconds_per_eighth` segundos e custa `sun.duration_per_eighth` de Duração. Um oitavo começado paga inteiro. Do meio-dia ao pôr do sol são 8 de Resto, ou 2 ametistas.
- Só o relógio do dia corre. Plantas, fornalhas e o Resto seguem o tempo do jogo, e não ganham nada.
- Enquanto o sol corre, nenhum Gnômon mede a sombra, e nenhuma outra hora é aceita.
- Uma hora fora do caminho, por comando ou por quem dorme, encerra a corrida. O passo do dia volta ao que era.
- Com o dia parado pela regra `doDaylightCycle`, ou em uma dimensão sem sol que ande, a Âncora recusa e diz por quê. Nenhuma recusa cobra.

### O acordo

- A hora é de todos. Contam as pessoas nas dimensões em que o sol anda, menos os espectadores.
- Concorda quem toca. Concorda também quem assinou um Rol ligado por giz à Âncora e está no mundo.
- Quantos precisam concordar é escolha do servidor, em `hour_of_day.hourOfDayNeeds`: `AS_SLEEPING` (o de fábrica: tantos quantos a regra `playersSleepingPercentage` pede para pular a noite), `EVERYBODY` ou `ANYONE`.
- Todos leem quem levou o sol, e até que hora.

### Escolhas nossas

A pessoa pode mudar qualquer uma: a assinatura no Rol vale como acordo permanente, até ser retirada; só há horas entre o nascer e o pôr do sol; o preço de 4 e os 10 segundos por oitavo, que vieram da proposta; e um Gnômon pode medir a sombra na hora aonde o sol foi levado, porque ela foi paga.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | No céu, quando alguém do servidor a usa, com o nome de quem foi. Também na lição *Levar o sol a uma hora* e no manual |
| 2. Tradição, e para quê | Medidores: quem mede a hora também a escolhe. É só um ponto de vista |
| 3. Como quebra | Um teto sobre o Gnômon, ou um lado diferente do outro. A ruína do Gnômon já ensina os dois |
| 4. O que o lugar muda | Precisa de céu aberto e de um sol que ande |
| 5. O que a acorda | Só a mão, porque muda o dia de todos |
| 6. Quem paga sem ninguém | Ninguém: sem uma pessoa, ela não acontece |
| 7. O que diz para fora | O sol correndo, o aviso a todos, e quantos concordam, na Âncora |
| 8. O que a limita | O acordo, o preço pelo caminho, uma corrida por vez, e o servidor pode desligá-la |
| 9. O que se edita | `sun.duration_per_eighth`, `sun.seconds_per_eighth`, `rituals/sun.json` e `hourOfDayNeeds` |

### O que ficou de fora

- Escolher a lua, a chuva ou uma hora da noite.
- Dobrar esta magia em uma Folha.

### Classes

- `ritual/SunHour` (o desenho e o caminho), `ritual/SunRule` (quantos concordam), `ritual/SunCourse` (a corrida, guardada com o mundo).
- Testes: `SunHourTest` e `SunCourseGameTests`. Capturas: grupo `sun`.

## Parte 3: o Disco, a Entropia e a Borra

Oito ferros brutos viram 16 lingotes sozinhos, e a desordem que saiu deles sobra como um item.

### Entropia

- É uma **medida** de 0 a 8: o quanto as coisas estão misturadas. Nada se paga com ela.
- É a entropia de Shannon, escalada para 8 coisas em partes iguais valerem 8. O número é cortado para baixo, e qualquer mistura vale ao menos 1.

| Mistura | Valor |
| --- | --- |
| uma coisa só | 0 |
| 7 e 1 | 1 |
| 4 e 4 | 2 |
| 4, 2 e 2 | 4 |
| 2, 2, 2 e 2 | 5 |
| oito iguais | 8 |

- No **pentágono** da rede ela entra no canto da medida, com Tudo ou uma Matéria. O valor vira Sinal, Recado ou Sinete, como os outros. Um baú de uma coisa só, que passe de 0, recebeu o que não devia.
- Um nome ou um arranhão no item não o torna outra matéria.

### O Disco

- Um círculo em volta da Âncora, cortado por linhas que saem do meio. Na ponta de cada raio, sobre o círculo, fica um símbolo.
- O **gomo** de um raio vai dele até o próximo, no sentido do relógio. O tamanho é a parte dele no todo.
- Os raios ficam em oitavos de volta. Dois raios opostos são uma linha só.
- O **meio** diz o verbo. *Partir* purifica, e *Juntar* mistura (quinta parte).

### Purificar

- *Partir* no meio, e dois raios: uma **Matéria** e a **Entropia**. A Matéria não leva pontos: quem diz quanto é o gomo.
- Fica na área de um Centro da rede aceso, em uma Âncora ou em uma Folha. Tudo sai do depósito e volta para ele.
- A cada `disc.seconds_per_batch`, uma **leva**: 8 brutos iguais, o Resto de uma só Cisterna, e calor.
- Rende o que a fornalha faria dos 8, e mais `disc.more_per_eighth` por oitavo de Entropia.

| Gomo de Entropia | 8 brutos viram | Resto |
| --- | --- | --- |
| 1 oitavo | 10 | 1 |
| 2 oitavos | 12 | 4 |
| 3 oitavos | 14 | 9 |
| 4 oitavos | 16 | 16 |

- O desenho lê até 7 oitavos, e `disc.most_entropy` diz até onde o servidor deixa. Um aprimoramento futuro pode subir esse número.
- **Calor:** um item de `mathmod:disc_fuel` do depósito. Sem ele, energia das baterias da rede.
- Em uma Folha, o Resto é multiplicado pelo preço das Folhas, como nas outras frases.
- Só entra o que tem a etiqueta `c:raw_materials`, sem nome nem outros dados. Pó, minério e barra já passaram por outra máquina.
- Com um grupo, a leva é da matéria que há mais.
- **Nada se perde:** antes de tirar algo, a rede confere o lugar de tudo que sai, a Borra também. Sem lugar, ela espera.
- A Âncora diz a conta e o que falta: matéria, uma leva inteira, Resto, calor ou lugar.

### A Borra

- Cada leva deixa uma. Ela vai para o depósito, como os lingotes.
- Usada em um bloco, ela o envelhece um passo e se gasta. O cobre oxida. Tijolos de pedra racham, ou criam musgo ao lado da água ou na chuva. O pedregulho só muda molhado.
- Não há receita para fazê-la.

### Escolhas nossas

A pessoa pode mudar qualquer uma: 10 segundos por leva; o Resto de uma leva sair de uma só Cisterna; o que a Borra faz com cada bloco; os números cortados para baixo; e o desenho do símbolo e do item.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na lição *Disco: purificar* e no manual. A forja de aldeia, com a Borra ao lado, fica para depois |
| 2. Tradição, e para quê | Guardiões do remanescente: o que sai de um lugar fica em outro. É só um ponto de vista |
| 3. Como quebra | Um raio apagado: a Âncora diz qual símbolo ficou sem linha |
| 4. O que o lugar muda | A chuva lava o giz, como nos outros desenhos, e molha o que a Borra envelhece |
| 5. O que a acorda | A batida da rede. O Quadro a desliga |
| 6. Quem paga sem ninguém | A Cisterna e o depósito |
| 7. O que diz para fora | A Âncora, o Quadro, a tela com o caminho dos itens, e a Entropia no pentágono |
| 8. O que a limita | O preço ao quadrado, o maior gomo, o tempo da leva, e o lugar para a Borra |
| 9. O que se edita | Os seis números `disc.*`, as duas etiquetas, o mapa da Borra e as receitas de fornalha |

### O que ficou de fora

- Fundir uma mistura, e os usos dela: a quinta parte começa isso.
- A forja de aldeia com um Disco riscado.
- A janela do giz não monta Discos, como não monta nenhum desenho da rede.

### Classes

- `drawing/Disc` (a leitura), `drawing/Entropy` (a conta), `errand/Refiner` (a leva), `item/DregsItem` (a Borra).
- Testes: `EntropyTest`, `NetworkReadingTest`, `NetworkGameTests` e `RefinerGameTests`. Capturas: grupo `disc`.

## Parte 4: energia

**Faísca vira Calor inteira. Calor só vira Faísca em parte.** Tudo aqui fica na área de um Centro aceso, e usa as baterias do depósito. A energia é o FE do NeoForge, a mesma das máquinas de outros mods.

### O Acumulador

- Um bloco que guarda `accumulator.capacity` de energia. Entra e sai por qualquer lado, e o comparador diz quanto há. Quebrá-lo perde o conteúdo, como na Cisterna.
- Para ser do depósito, encosta no Centro ou recebe uma Folha com *Tudo* e *Rede*, como um baú.

### O Motor de Carnot

- Um **hexágono** com *Faísca* no que sai e, no canto oposto, uma Matéria que queime ou *Resto*. Não precisa de *Aqui*: energia nunca entra, então só há uma leitura.
- **Rendimento:** 1 − frio ÷ quente. O quente vem do mapa `fuel_heat`, e `engine.usual_heat` vale para o resto. O frio é o menor número entre o ar e os blocos encostados, pelo mapa `engine_cold`. Desde 28/12/2026 o ar segue o bioma: 3 onde neva, 4 no comum, 5 no deserto e 6 no Nether. É a leitura *Calor*, que serve a qualquer círculo. O frio também pode estar na ponta de uma linha de queda (as duas em `docs/E5_CHALK_GLYPHS.md`).
- A energia do combustível é o tempo de queima dele vezes `engine.energy_per_burn_tick`.

| 1 carvão | Rende |
| --- | --- |
| Ao ar livre | 21.333 |
| Encostado em água | 32.000 |
| Encostado em gelo | 42.666 |
| Encostado em gelo azul | 53.333 |
| No Nether, sem nada frio | nada, e o carvão não é gasto |

- **Resto** rende `engine.energy_per_remainder`, sem perda. O caminho contrário continua proibido.
- Dá até `engine.energy_per_second`. O que um combustível grande rende a mais fica como brasa no Centro, e é salvo com ele.
- O canto depois da Faísca diz quanto por segundo, e o canto antes dela diz com quanta energia parar. Vazios: o máximo, e até encher.
- *Impulso* no meio dá mais por segundo, e gasta mais combustível pela mesma energia.
- Nada queima sem lugar para a energia. O que tem nome ou outros dados não é combustível. O balde da lava volta.

### O motor de altura

Feito em 29/12/2026 (`planos-queda`, parte 8). **O mesmo hexágono, com outra coisa que cai.** *Matéria* no canto oposto à Faísca queima. *Bloco* pesa.

- Pede outra Âncora embaixo da primeira, na mesma coluna, a até `engine.fall_blocks`. A segunda não precisa de desenho. Nada pode tapar o poço, nem um líquido, e o chão sob a Âncora também conta.
- **Cada bloco do depósito rende peso × altura × `engine.energy_per_weight_and_block`.** O peso é o do perfil físico, o mesmo dos empurrões. Altura não carrega desordem: nada se perde, em qualquer dimensão, e o frio não ajuda.
- **A queda gasta o bloco um passo,** pelo mapa `fall_wear`, e o que sobra volta ao depósito: pedra, pedregulho, cascalho, areia, nada. Sem linha no mapa, o bloco se perde. Um círculo no mapa também se perde.
- Pedra em 64 blocos rende 1.581 FE, e até sumir, uns 4.200 no total.
- O que tem nome ou conteúdo não cai. Ritmo, parada e *Impulso* são os do motor de calor.

**Por que 20, e não os 40 do plano.** A pedra pesa 1,235, e não 1. Com 40, ela renderia 3.161 FE em 64 blocos, e assar o pedregulho de volta no Nether custa 2.000: energia do nada. Com 20, cada volta perde pelo menos 419 FE. `noRingGivesMoreThanItTakes` confere isso com todas as receitas de fornalha e os pesos de verdade. Tijolos de pedra ficaram fora do mapa pelo mesmo motivo: somariam duas quedas por fornada.

### O forno ao contrário

- **Uma linha de queda de *Calor* encostada no quadrado do forno** puxa o calor do lugar. O forno paga só a subida até o fogo: 1 − lugar ÷ 8. Metade ao ar livre, um quarto no Nether ou ao lado do magma.
- Vale a ponta mais quente da linha, lida como em qualquer linha de queda. Acima de `heat.warmest_place` (6) não ajuda mais: calor de graça moveria um motor.
- Sem a linha, o forno paga tudo, como antes. A distância continua valendo.
- Calor nunca alimenta um motor. Só combustível, Resto ou altura.

### As perguntas, para os dois

1. **Onde se vê primeiro?** Na lição *Motor de altura* e nas páginas *A altura* e *O calor do lugar*.
2. **Quem ensina?** O manual e a Âncora, que diz a queda, o que cada bloco rende e no que ele se gasta.
3. **Como quebra?** Um bloco no poço para o motor, e a Âncora diz por quê.
4. **O que liga?** O que liga a rede: valores, Nomes, o quadro.
5. **O que alimenta?** Blocos do depósito, ou as baterias dele.
6. **O que se automatiza?** Um gerador de pedregulho com um poço dá energia fraca e constante.
7. **O que diz para fora?** O bloco se vê caindo e se ouve chegar no fundo. O Acumulador fala com o comparador.
8. **Com outros?** Vale para a energia e as fornalhas de outros mods.
9. **O que um pacote muda?** Os dois preços, a altura máxima, o lugar mais quente e o mapa `fall_wear`.

**Escolhas nossas, que a pessoa pode mudar:** os 20 FE; o bloco gasto volta sozinho ao depósito, em vez de cair como item no fundo do poço; o magma vale o mesmo que o Nether.

### Matéria e energia

Feito em 29/12/2026 (`planos-queda`, parte 9). **O mesmo hexágono, sob um sólido fechado com todos os nós preciosos e sem símbolos.** O sólido é qualquer um que o leitor aceite.

- **Desfazer:** *Faísca* em um canto e *Bloco* no oposto, como no motor de altura. Sob o sólido, o bloco não cai: vira peso × `matter.energy_per_weight`. Nada volta. Uma pedra rende uns 288 mil FE. A energia sai no ritmo do motor, e o resto fica como brasa.
- **De onde vem o número:** um empurrão custa peso × velocidade² ÷ 0,55, e a luz do mod anda 1 bloco por tick. E = 2 ÷ 0,55 × peso, em pontos de 64.000 FE: 233.000 por peso.
- **Condensar:** *Matéria* em um canto, *Aqui* dois cantos depois, *Faísca* no oposto. Junta a energia aos poucos, no ritmo do motor, e então cobra Resto de uma só Cisterna e põe um bloco no depósito. Se falta o Resto, a energia espera. O canto *até quanto* funciona; os outros dois ficam vazios.
- **O que se condensa** está no mapa `remake_order`: só blocos comuns. Sem linha, não.
- Só entra e sai o que não tem nome, conteúdo nem encantamento.

**As travas.** O Resto de um bloco é a raridade dele, mais todos os pontos de magia que ele poderia pagar, mais a energia que ele daria a mais que a sua. Conta tudo o que ele vira por receitas de um só ingrediente, em até 6 passos: o bloco de ferro conta como 9 lingotes. Assim, um servidor pode pôr qualquer bloco na lista sem abrir uma torneira. `noBlockGivesBackWhatItTook` refaz a conta por outro caminho, com todas as receitas.

**O que a trava não vê:** receitas de máquinas de outros mods, e as de vários ingredientes. Por isso o bloco de ametista custa 24, e não 8: em um triturador ele daria 4 estilhaços, que valem 16 de Resto.

1. **Onde se vê primeiro?** Na lição *Matéria e energia* e em duas páginas do *Motor de Carnot*.
2. **Quem ensina?** O manual e a Âncora, que diz a energia, o Resto e a magia que o bloco pagaria.
3. **Como quebra?** Quebrar o sólido ou pôr um símbolo nele. O motor volta a ser de altura, e condensar para. A energia juntada fica.
4. **O que liga?** O que liga a rede.
5. **O que alimenta?** Blocos do depósito, ou as baterias dele e uma Cisterna.
6. **O que se automatiza?** Os dois lados. Um gerador de pedregulho vira muita energia, até o ritmo do motor.
7. **O que diz para fora?** O Acumulador e a Cisterna falam com o comparador.
8. **Com outros?** Vale para blocos de outros mods com peso, e para a energia deles.
9. **O que um pacote muda?** `matter.energy_per_weight` e o mapa `remake_order`.

**Escolhas nossas, que a pessoa pode mudar:** refazer existe, e não só desfazer; o sólido inteiro de nós preciosos; a lista de 17 blocos; não há epifania própria.

### O forno e a radiação

- Um **quadrado** com *Calor* e *Aqui*. Serve às fornalhas encostadas ou, com um círculo, a todas dentro dele, até 16. Um bloco no lugar de *Aqui* escolhe só aquele tipo.
- Cada tick de fogo custa `heat.energy_per_burn_tick`, e o dobro no alto-forno e no defumador, que assam no dobro da velocidade.
- **O calor enfraquece com o quadrado da distância.** O forno emite o que a mais distante pede, até `heat.energy_per_second`, e as outras aproveitam o mesmo calor. A 3 blocos, uma fornalha custa 9 vezes mais.
- Só esquenta o que tem algo para assar, e lugar para o que sai. Sem número, dá só o que se gasta. Cada ponto no terceiro canto deixa calor de reserva para 1 item.
- Vale para fornalha, alto-forno e defumador, e para as de outros mods feitas a partir delas.

### O feixe

- Uma **linha** de *Faísca* a *Olhar*. Sai da Âncora para o lado do Olhar, e vai `beam.blocks_per_dot` blocos por ponto. Em uma Folha, sai reto da face.
- Atravessa `mathmod:beam_passes`. Um bloco de `mathmod:beam_turns` o vira para a direita, até `beam.turns` vezes.
- **Na primeira criatura:** até `beam.hearts_per_second` corações, por `beam.energy_per_heart` cada. É dano de fogo: quem não queima não é atingido, e o feixe segue atrás dele.
- **Nunca atinge** jogadores, bichos com dono, quem tem nome e suportes de armadura.
- **Em uma fornalha:** calor sem perda, a qualquer distância. **Em outros blocos:** nada.
- Sem nada no caminho, aparece e não gasta.

### Só quando chamado

- *Sinal* no meio de uma figura da rede a faz esperar (`Errand.waits`). Um toque, um gatilho de giz com redstone ou um recado de outra Âncora a chama, e ela trabalha `network.times_per_call` vezes, uma por batida. Vale para o feixe, o forno, a linha, o triângulo, o hexágono e o quadrado de estoque.
- Não vale onde alguém tem que começar com a mão (minerar e transformar blocos), no quadrado do depósito, no de *Ordem* e no Disco.
- Outro chamado recomeça a conta, e não soma. O chamado não é salvo: ao reabrir o mundo, a figura espera de novo.
- Uma Folha não tem gatilho. Ela trabalha enquanto a redstone chega nela.
- A rede bate uma vez por segundo, então o feixe acende até 1 segundo depois do passo.

### Escolhas nossas

A pessoa pode mudar qualquer uma: a receita e o nome do Acumulador; o forno gastar pela fornalha mais distante; a ametista virar sempre para a direita; o vidro deixar passar; a Folha lançar o feixe para fora da face; nunca ferir jogadores, sem opção do servidor; e poupar quem tem nome ou dono.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Nas três lições e no manual. O motor na aldeia da neve fica para depois |
| 2. Tradição, e para quê | Guardiões do remanescente: passar o inverno. É só um ponto de vista |
| 3. Como quebra | O gelo derrete e o motor rende menos; tirada a diferença, ele para e diz por quê |
| 4. O que o lugar muda | O frio perto decide o rendimento. No Nether até o ar é quente |
| 5. O que a acorda | A batida da rede. O Quadro a desliga, um nome no meio a segura, e um *Sinal* no meio a faz esperar um chamado |
| 6. Quem paga sem ninguém | O combustível do depósito, e depois a energia guardada |
| 7. O que diz para fora | O Acumulador brilha e fala com o comparador; o motor solta chama e estala; o feixe se vê |
| 8. O que a limita | O combustível, os números por segundo, a distância e a energia guardada |
| 9. O que se edita | Os números `engine.*`, `heat.*`, `beam.*` e `accumulator.*`, os dois mapas, as duas etiquetas e a receita |

### O que ficou de fora

- Calor para um Disco: ele já usa a energia da rede quando não há carvão.
- Derreter e cavar com o feixe: espera a base do terreno.
- O motor na aldeia da neve e a forja com um Disco.

### Classes

- `block/AccumulatorBlock` e `AccumulatorBlockEntity`, `errand/HeatEngine`, `errand/Heater`, `errand/Beam`.
- Testes: `NetworkReadingTest`, `SurvivalStartRecipeTest` e `NetworkGameTests`. Capturas: grupos `engine` e `heat`.

## Parte 5: ligas

### A ficha do material

- **O que diz:** densidade, resistência, fragilidade, elasticidade, calor, magia, uma cor e às vezes um aspecto. Ela não paga magia.
- **Quem tem:** o que está no mapa de dados `mathmod:material_sheet`, por item ou por etiqueta. Fora dele, toda barra ou gema (`c:ingots/x`, `c:gems/x`) que tenha um bloco `c:storage_blocks/x`: a dureza do bloco diz a resistência.
- **Onde se vê:** com Shift, na dica do item.

### O Disco de juntar

- *Juntar* no meio, e uma **Matéria** na ponta de cada raio. O gomo é a parte, em oitavos. Os outros erros de um Disco são os da terceira parte.
- **Não há lista de ligas.** Um grupo só serve se tudo nele for o mesmo material.
- **Cada qualidade** é a média das partes, puxada pela ligação na direção do melhor material. A ligação é 4·e·(1 − e)·`alloy.bond`, em que *e* é a Entropia dividida por 8. Densidade e fragilidade ficam na média.
- **Cristal:** o Disco fica igual depois de meia-volta. A ligação é `alloy.crystal_times` vezes mais forte. O resto é vidro.
- **Aspecto:** de quem tem 2 oitavos ou mais.
- Agachar e tocar a Âncora mostra as contas. Um Disco sozinho não funde nada: quem funde é o cadinho, na parte 6.

### Classes

- Sem Minecraft: `alloy/Sheet`, `alloy/Mixture`, `drawing/AlloyDisc`. Com ele: `alloy/Sheets` (o mapa), `alloy/AlloyWords`, `client/SheetTooltip`.
- Testes: `MixtureTest`, `NetworkReadingTest` e `AlloyGameTests`. Capturas: grupo `alloy`.

## Parte 6: fundir

### O cadinho

- **Onde:** um hexágono grande, com os lados traçados e um arco ou perfil em pé.
- **Cantos, no sentido do relógio:** *De quê* (o Disco de juntar), *Para onde* (Câmara, ou Âncora com um baú encostado), *Com que calor*, *Com que ordem* (Cisterna), *Quanto por vez* (0 a 8, a parte do cadinho) e *Até ter quantos*. Só os dois primeiros não podem faltar.
- **De onde sai:** os materiais saem do depósito *Para onde*, e a liga volta para ele.
- **Quanto cabe:** o volume da peça em pé dividido por `melt.blocks_per_ingot`, em grupos de 8.
- **Preço:** a cada 8 lingotes, calor (combustível ou energia) e Resto, `melt.remainder_for_glass` ou `melt.remainder_for_crystal`.
- **Vidro ou cristal:** um Disco com a ordem de um cristal só dá cristal se houver uma Cisterna no canto da ordem. Sem ela, qualquer Cisterna perto ou o altar paga por vidro.
- **Falta calor ou Resto:** espera `melt.seconds_until_cold` segundos e esfria. Os materiais voltam, e o que foi pago se perde.
- **Nada some:** com o baú cheio, a liga espera dentro. Apagar, quebrar a figura ou a Âncora devolve o que está dentro.
- **Sem meta,** funde uma fornada e se apaga. Com meta, continua aceso e repõe.

### O lingote

- Guarda os oitavos, a ficha e se é cristal. A cor é a da mistura. As contas são as que o Disco mostrou.
- Não é uma barra comum (`c:ingots`), e não entra em outra liga.
- *Partir*, no meio de um Disco, separa 8 lingotes nos 8 oitavos, menos um do material que mais há, que vira Borra.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na lição e no manual. Nenhuma ruína mostra ainda |
| 2. Tradição, e para quê | Construtores: fazer o material que a obra pede. É só um ponto de vista |
| 3. Como quebra | Esfria sem calor ou sem Resto, e diz o que falta |
| 4. O que o lugar muda | Nada por enquanto |
| 5. O que a acorda | A mão, a redstone ou a rede |
| 6. Quem paga sem ninguém | A Cisterna e o combustível, ou a energia, dos depósitos |
| 7. O que diz para fora | O comparador lê quanto já fundiu; o meio solta lava em gotas |
| 8. O que a limita | O tamanho da peça em pé e o tempo por 8 lingotes |
| 9. O que se edita | Os números `melt.*`, o mapa `mathmod:material_sheet`, a etiqueta `mathmod:disc_fuel` e o interruptor `melting` |

### Classes

- `ritual/GreatMelter` e `MeltPlan`, `alloy/AlloyContent`, `AlloyIngotItem` e `Alloys`, `errand/Burner`.
- Testes: `GreatReadingTest`, `GreatMelterGameTests` e `NetworkGameTests`. Capturas: grupo `melting`.

## Parte 7: o que se faz com uma liga

Cada qualidade da ficha muda uma coisa, e o Disco e o cadinho dizem todas antes de fundir. Uma ferramenta guarda as contas de quando foi feita.

| Qualidade | O que muda |
| --- | --- |
| Resistência | usos (ao quadrado), dano, o que cava, dureza do bloco, vidas no pedestal |
| Fragilidade | tira usos |
| Densidade | tira velocidade |
| Elasticidade | o bloco amortece a queda |
| Calor | a partir de 10, a lava não queima a ferramenta |
| Magia | encanto |
| Aspecto | um atributo do jogo, na mão |

- **Ferramentas:** picareta, machado, pá e espada, com as formas de sempre e lingotes da mesma liga. Só uma bigorna as conserta, com a mesma liga.
- **Bloco:** nove lingotes iguais, que voltam a ser nove. Tem a cor da liga e guarda o nome.
- **Nome:** quem joga dá o nome na bigorna. Se todos os lingotes tiverem o mesmo, ele passa para o que se faz.
- **Aspectos na mão:** aquático minera debaixo d'água; ígneo apaga o fogo mais cedo; vital dá um coração; espacial alcança um bloco a mais; umbral anda melhor agachado; cinético anda 10% mais rápido; sensorial alcança criaturas meio bloco mais longe; metamágico dá sorte.
- **Pedestal:** uma liga com 2 oitavos ou mais de um catalisador vale por ele. Quando um comum se gastaria, ela perde uma vida e fica. Um lingote gasto não entra em receita nem no Disco de partir.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na dica do lingote, no manual e na Âncora |
| 2. Tradição, e para quê | Construtores: a ferramenta certa para cada obra. É só um ponto de vista |
| 3. Como quebra | Gasta como toda ferramenta; no pedestal, perde vidas |
| 4. O que o lugar muda | Água, lava e escuro, pelo aspecto |
| 5. O que a acorda | A mão. No pedestal, a magia que usa o catalisador |
| 6. Quem paga sem ninguém | Nada a pagar |
| 7. O que diz para fora | A cor, a dica e as vidas |
| 8. O que a limita | Os usos e as vidas |
| 9. O que se edita | `alloy.*`, `alloy_tools.*`, `mathmod:aspect_in_hand` e as receitas |

### Classes

- `alloy/ToolFigures` (sem Minecraft), `AlloyTools`, `AlloyRecipe`, `Alloys`, `block/AlloyBlock` e `AlloyBlockEntity`.
- Testes: `ToolFiguresTest`, `AlloyGameTests` e `WitnessPedestalGameTests`. Capturas: grupo `melting`.
