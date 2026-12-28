# Verbos (27/12/2026)

A magia tem cinco verbos: **Ler**, **Escrever**, **Levar**, **Transformar** e **Avisar**. Este documento diz como cada parte da etapa funciona. A proposta está em `entrega/propostas/VERBOS-primitivos.md`.

## Primeira parte: propriedades

Uma **propriedade** é algo que a magia lê e escreve em uma criatura ou em um bloco: quanto fogo, quanto ar, que idade. Cada uma é um arquivo de dados. Um arquivo novo basta para a magia ganhar uma propriedade nova, sem código.

**Verbos:** Ler e Escrever.

### As do mod

| Propriedade | Ler, de 0 a 8 | Escrever, com 8 pontos | Preço |
| --- | --- | --- | --- |
| Ferimento | quanta vida falta | tira 8 de vida | 1 de Vitalidade a cada 2 de vida |
| Fogo | quanto ainda vai queimar | queima por 15 s | 1 de Energia a cada 5 s |
| Fôlego | quanto ar tem | devolve 15 s de ar | 1 de Vitalidade a cada 5 s |
| Crescimento | quanto já cresceu; um adulto vale 8 | dá a um filhote a infância inteira, 20 minutos: ele vira adulto na hora | 1 de Vitalidade, até os 20 min |
| Plantação | quanto a planta já cresceu | só se lê | |

### Onde entram

1. **No quadrado,** o que dá um estado: a propriedade ocupa o canto do estado. Use giz nele e abra *Propriedades*. Na janela do giz, elas vêm depois dos estados.
   - O canto do nível diz **quanto**, no que acontece de uma vez: Ferimento, Fôlego e Crescimento. Num efeito, diz o nível.
   - O canto do tempo diz **por quanto tempo**, em Fogo e nos efeitos. No que acontece de uma vez, ele não conta.
   - Um altar mantém só o que dura.
2. **Na linha de uma lista** de criaturas: dali em diante, cada uma vale o quanto tem daquilo, e não mais a vida.
3. **Na rede,** para blocos: *Trabalhando* lê a propriedade do bloco, se houver uma. Se o arquivo deixar, a rede também muda o bloco.

Uma Cifra guarda o identificador da propriedade. Se o servidor a tirar, a Cifra continua guardada, não age, não cobra, e diz o que falta. Ela volta quando a propriedade voltar.

### Travas, no código

Um pacote não passa destas:

- **Nada que fere alcança pessoas:** nem quem lança, nem quem assinou o Rol. Um efeito que o Minecraft chama de prejudicial fere sempre, mesmo que o arquivo diga que não.
- **Tetos:** 40 de vida, 120 s para o que fere, 600 s para o resto, 20 minutos de idade e nível 5.
- **Nada é de graça:** a propriedade sem preço é recusada, e todo ato custa pelo menos 1 ponto.
- **Confere antes, cobra depois:** se ninguém mudaria, a Âncora diz isso e nada se gasta.
- **A rede muda blocos sem cobrar,** então só mexe em chaves: aberto, aceso, ligado, nota, atraso e parecidas. Fazer uma planta crescer não é uma chave.
- **Um atributo só se lê.** Mudá-lo por um tempo pede guardar quando ele acaba.

### Escolhas nossas

A pessoa pode mudar qualquer uma.

- *Ferimento* lê a vida que falta, e não a que resta: assim ler e escrever andam para o mesmo lado. A vida já é o valor comum de cada criatura em uma lista.
- *Crescimento* nunca passa de adulto e não faz ninguém voltar a ser filhote.
- Ferir pessoas não existe. A opção do servidor fica para outra parte.
- *Plantação* só se lê. Fazer crescer, pagando, vem com Levar e Transformar.
- Os preços são palpites até alguém jogar.

### O que se edita

O arquivo fica em `data/<pacote>/mathmod/properties/<nome>.json`. Os campos estão em `docs/KUBEJS.md`, em "Propriedades em arquivo".

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na paleta do giz, ao lado dos estados, e na lição *Escrever uma propriedade*. Nenhuma ruína mostra isso ainda |
| 2. Tradição, e para quê | Ler é a língua que a proposta dá aos Medidores, e pagar pelo que muda é a dos Guardiões. Servia para saber quem precisa de ajuda antes de ajudar. É só um ponto de vista, e não tranca nada |
| 3. Como quebra | Como todo círculo: um traço que falta. Se o servidor tirar a propriedade, a Âncora diz qual |
| 4. O que o lugar muda | O preço, pelas constantes da dimensão. Na chuva, o fogo se apaga |
| 5. O que a acorda | O mesmo de um círculo: mão, passo, redstone, rede ou outra magia. Ler, na rede, acontece a cada segundo |
| 6. Quem paga sem ninguém | A oferta no chão ou a Cisterna. Ler na rede é grátis |
| 7. O que diz para fora | Quanto dá e a quem, antes de agir; e quando ninguém mudaria. Na lista, o valor sai como sinal ou nome |
| 8. O que a limita | As travas acima, 8 criaturas por vez, o Rol e a opção do servidor sobre magia automática |
| 9. O que se edita | Tudo, menos as travas: criar, mudar e desligar propriedades, por pacote de dados ou pelo KubeJS |

### O que ficou de fora

- Escrever um atributo por um tempo.
- Uma propriedade em um item ou em um lugar.
- Uma propriedade no pentágono que mede: hoje ela se lê na lista.

### Classes

- `tables/Property` (um arquivo, sem Minecraft), `PropertyTable` (o que vale agora) e `PropertyReloadListener` (a leitura); `network/PropertiesPayload` (a lista que o jogador recebe).
- `program/PropertyWork`: lê e escreve em uma criatura. `errand/BlockProperties`: em um bloco. `errand/PropertyWords`: as frases.
- `drawing/Phrase.Given`: o estado ou a propriedade de um quadrado. `drawing/Listing.Stage.Reads`: a leitura na linha.
- A runa `mathmod:write_property_plan` é o que uma prova usa para escrever.
- Testes: `PropertyTest`, `PropertyGameTests`, `BlockPropertyGameTests`, e um em `ListStepsGameTests` e outro em `RitualGameTests`. Capturas: grupo `properties`.

## Segunda parte: magias prontas, rituais e ruínas em arquivo

Um pacote acrescenta uma magia pronta, tira uma da lista, desliga um ritual ou troca os blocos de uma ruína pequena, sem código. É a parte 4 do KubeJS. Os campos estão em `docs/KUBEJS.md`, em "Magias prontas, rituais e ruínas em arquivo".

**Verbos:** nenhum novo. Uma magia pronta usa os verbos das runas dela.

### Escolhas nossas

A pessoa pode mudar qualquer uma.

- **Cada ritual tem um arquivo só para o interruptor.** A proposta o punha na estrutura. Os cinco grandes não têm estrutura, e desligar pediria copiar o arquivo inteiro.
- **Desligar não apaga nada:** o que está aceso espera, e uma Câmara com itens ainda abre.
- **Tirar uma magia da lista não a tira de quem já a tem.** Proibir é desligar a runa.
- **A ruína de um ritual desligado não aparece,** porque ensinaria algo que não funciona. O santuário de aldeia aparece, porque é parte da aldeia.
- O programa se copia do jogo, com `/mathmod theorem`, e nunca se digita.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na lista de magias da Mesa e do giz, e nas ruínas |
| 2. Tradição, e para quê | A que o arquivo disser. É só um ponto de vista, e não tranca nada |
| 3. Como quebra | Um ritual desligado para onde está, e a Âncora diz qual |
| 4. O que o lugar muda | Nada além do que já mudava |
| 5. O que a acorda | O mesmo de antes. Um ritual desligado não acorda com nada |
| 6. Quem paga sem ninguém | O mesmo de antes. Um ritual desligado não cobra |
| 7. O que diz para fora | O aviso na Âncora, na tela do ritual e na lição |
| 8. O que a limita | O exame das runas, 256 magias em arquivo e 512 KB |
| 9. O que se edita | Tudo o que está acima |

### Classes

- `tables/TheoremEdit` (um arquivo), `TheoremTable` (a lista em vigor), `TheoremReloadListener` e `TheoremCommand`; `program/ProgramText` (a frase); `network/TheoremsPayload`.
- `tables/RitualSwitch` e `RitualReloadListener`; `network/RitualsPayload`.
- `ruin/SmallRuinRule` e `SmallRuins`.
- Testes: `TheoremTest`, `TheoremGameTests`, `SmallRuinFileGameTests`, e um "turned off" em cada ritual. Capturas: grupo `variants`.

## Terceira parte: levar blocos

Uma linha ou um triângulo de giz tira blocos do chão e põe o que eles dão em um baú ou na rede. É a frase de levar itens, com o símbolo de **Bloco** no canto *o quê*. O *Minerador* da proposta é isto: cada minério perto, ao baú, com pedra no lugar.

**Verbo:** Levar.

### O desenho

- **O quê:** um bloco, ou um grupo de blocos, como todos os minérios.
- **Para onde:** *Aqui*, o que encosta na Âncora, ou *Rede*, o depósito do Centro que alcança a Âncora.
- **Quantos,** só no triângulo: pontos, de 1 a 8. São oitavos de 16 blocos por segundo. A linha vai na pressa toda.
- **Até onde:** o círculo em volta da Âncora, 4 blocos para cada bloco do raio, até 16. Sem círculo, 4 blocos.
- **O que fica no lugar:** uma segunda linha, de um item para um tipo de bloco. O item sai do mesmo depósito, e tem de ser um bloco simples.
- Um desenho que leva blocos não aceita outra frase além dessa segunda linha. A Âncora diz o motivo.

### O que acontece

1. O primeiro toque só mostra: brilho em cada bloco, visto só por quem tocou, e no chat quantos são, o preço, o destino e um aviso.
2. O segundo toque começa. Outro para, e qualquer pessoa pode parar.
3. A cada segundo saem até 16 blocos, os mais próximos primeiro. Um bloco é um passo inteiro: pago, tirado e guardado.
4. Ao fim da lista ele olha de novo. O que apareceu atrás conta. Quando não há mais nada, diz quantos levou e para.

### Escolhas nossas

A pessoa pode mudar qualquer uma.

- **Só o que alguém poderia ver** de algum lado. A magia nunca diz que há minério escondido, nem no número.
- **Sem a segunda linha, o veio é seguido até o fim. Com ela, só sai a casca,** porque a pedra tapa o que está atrás. Quem quer o veio inteiro sem buracos usa a broca.
- **Só a mão começa,** e quem começou precisa estar no jogo e na mesma dimensão. É o nome dessa pessoa que os mods de proteção conferem. Por isso não cabe em uma Folha, e redstone não o acorda.
- **Mudar o desenho para o trabalho,** menos os pontos da pressa. Ninguém viu o que o desenho novo faria.
- **O chão embaixo do próprio desenho fica.**
- **Baús, máquinas, portas e líquidos ficam,** como na base de terreno. O Selo será a única exceção, por outro caminho.
- **Preço:** 1 de Resto a cada 64 blocos, como a broca de Arquimedes. Com algo no lugar, 5. São palpites.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na lição *Levar blocos* do guia e no manual. Nenhuma ruína ensina isto ainda |
| 2. Tradição, e para quê | Coletores de médias: recolher muitos e guardar em um. É só um ponto de vista, e não tranca nada |
| 3. Como quebra | Espera e diz por quê: baú cheio, sem baú, sem pagamento, sem pedra. Desenho mudado para tudo |
| 4. O que o lugar muda | O alcance segue a dimensão. O que há em volta decide tudo |
| 5. O que a acorda | Só a mão |
| 6. Quem paga sem ninguém | A Cisterna, mas quem começou precisa estar no jogo |
| 7. O que diz para fora | A Âncora brilha, a tela conta os blocos, e o Acervo mostra o estado |
| 8. O que a limita | 16 blocos por segundo, 16 blocos de alcance, dureza 5, o preço, o depósito e a proteção |
| 9. O que se edita | Preço, alcance, pressa e dureza em arquivo, e um interruptor: `block_haul` |

### O que ficou de fora

- Seguir o veio e tapar ao mesmo tempo.
- Uma ruína que ensine isto, e o comparador dizendo quanto falta.
- Servidor com duas pessoas, mods de proteção de verdade e minérios de outros mods.

### Classes

- `drawing/NetworkReading` e `Errand` (a leitura), `ritual/GroundWork` (os dois toques, a espera e o que se salva, comum às partes 3 e 4), `ritual/BlockHaul` (o trabalho, guardado pela Âncora), `terrain/LongDig` e `Harvest` (cada bloco), `errand/BlockPlaces` (a busca).
- Testes: `NetworkReadingTest` e `BlockHaulGameTests`. Capturas: grupo `haul`.

## Quarta parte: transformar blocos no lugar

Um hexágono fabrica com itens. Com o símbolo de **Bloco** no canto do que entra, ele trabalha no que já está de pé: a parede de pedra vira tijolos de pedra sem ninguém a desmontar. Quem sabe a receita é uma bancada do jogo.

**Verbo:** Transformar.

### O desenho

Os cantos são os mesmos do hexágono de itens, no sentido do relógio:

- **O que sai:** o item do bloco novo.
- **A pressa:** pontos, de 1 a 8. São oitavos de 16 blocos por segundo. Vazio, vai na pressa toda.
- **Onde:** vazio ou *Aqui*, uma bancada encostada na Âncora. Com *Bloco*, qualquer uma daquele tipo dentro do círculo.
- **O que entra:** *Bloco*, com um tipo ou um grupo. É ele que separa esta frase da de itens.
- Os dois últimos cantos, *quantos de cada* e *até quanto*, ficam vazios.
- **Até onde:** o círculo em volta da Âncora, como ao levar blocos.
- Um hexágono de blocos não aceita outra frase na mesma Âncora.

### O que acontece

1. O primeiro toque só mostra: quantos blocos, o que viram, quem tem a receita, o preço, o fogo que há, o que sobra e um aviso.
2. O segundo toque começa. Outro para, e qualquer pessoa pode parar.
3. Cada bloco é um passo inteiro: pago, queimado, trocado e a sobra guardada. Se falta uma dessas coisas, nada muda.
4. Ela faz os blocos que estavam à vista quando começou, e acaba. Vidro deixa ver mais areia, e ninguém pediu essa.

### As bancadas

| Bancada | O que vale |
| --- | --- |
| Bancada de trabalho | receitas de uma coisa só, como tronco em tábuas |
| Cortador de pedras | todas as dele |
| Fornalha, alto-forno e defumador | as deles, com o combustível que está neles |

- **Fogo:** o mesmo que a fornalha gastaria com itens. Um carvão faz 8 blocos. O que sobra de um carvão fica guardado para os próximos.
- **Sobra:** um bloco fica no lugar, e o resto vai a um baú encostado na Âncora, ou à rede. Um tronco dá 4 tábuas: 1 de pé e 3 guardadas. A sobra nunca vai para uma fornalha.
- **Posição:** o que os dois blocos têm em comum continua, como o lado de uma escada ou de um pilar.

### Escolhas nossas

A pessoa pode mudar qualquer uma.

- **Só receitas do jogo.** Nada nasce de graça, e um pacote de receitas vale aqui sem nada a mais.
- **Só receitas de uma coisa só,** porque um bloco de pé é uma coisa só. As de 4 ou 9 iguais ficaram de fora.
- **Só o que alguém poderia ver, só a mão começa, e não há Folha,** pelos motivos da terceira parte.
- **Não há como desfazer.** O primeiro toque avisa.
- **Nada de experiência,** ao contrário da fornalha.
- **Uma laje dupla é recusada** quando uma das duas se perderia.
- **Preço:** 4 de Resto a cada 64 blocos. É um palpite.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na lição *Transformar blocos* do guia e no manual. Nenhuma ruína ensina isto ainda |
| 2. Tradição, e para quê | Compositores de correspondências: cada bloco tem o seu par. É só um ponto de vista, e não tranca nada |
| 3. Como quebra | Espera e diz por quê: sem bancada, sem combustível, sem baú, baú cheio, sem pagamento. Desenho mudado para tudo |
| 4. O que o lugar muda | O alcance segue a dimensão. A bancada decide o que é possível |
| 5. O que a acorda | Só a mão |
| 6. Quem paga sem ninguém | A Cisterna e a fornalha, mas quem começou precisa estar no jogo |
| 7. O que diz para fora | A Âncora brilha, a tela conta os blocos, e o Acervo mostra o estado |
| 8. O que a limita | 16 blocos por segundo, 16 blocos de alcance, dureza 5, a receita, o fogo, o preço e a proteção |
| 9. O que se edita | Receitas, preço, alcance, pressa e dureza em arquivo, e um interruptor: `block_turn` |

### O que ficou de fora

- Receitas de várias coisas, e máquinas de outros mods como bancada.
- Plantas, água e gelo: não têm receita.
- Uma ruína que ensine isto.
- Servidor com duas pessoas, mods de proteção de verdade e receitas de outros mods.

### Classes

- `drawing/NetworkReading.turning` (a leitura), `ritual/BlockTurn` (o trabalho) sobre `ritual/GroundWork`, `errand/BlockBench` (a bancada, a receita e o fogo), `terrain/LongDig` (`Filling.turned` e `Toll`).
- Testes: `NetworkReadingTest` e `BlockTurnGameTests`. Capturas: grupo `turn`.

## Quinta parte: selar e carregar

O Selo é a única exceção à regra de não mover o que guarda algo. Ele é o verbo *Levar* em um caminho separado: a base comum de terreno, as brocas e a linha que leva blocos continuam recusando baús e máquinas. A proposta é `entrega/propostas/SELO.md`. Esta é a primeira das três partes dela; a segunda está na sexta parte deste documento.

### O que acontece

1. A magia pronta *Selo* fecha o bloco que a pessoa olha, a até 5 blocos. Ele vira um **bloco selado**, com a forma do que era e duas cintas de giz.
2. Um golpe o tira do lugar, com qualquer coisa na mão, e ele cai como um item.
3. O item vai ao chão em outro lugar, em qualquer dimensão. A mão vazia abre, e a frente se vira para quem abriu.
4. Uma fornalha no meio do cozimento continua de onde parou.

- **Parado de verdade.** Funis, redes, redstone e o tempo não alcançam o que está dentro.
- **Baú duplo:** só a metade que foi olhada é selada. A outra vira um baú simples, com as coisas dela.
- **Baú de ruína:** vai sem ser sorteado, e o item diz que ninguém abriu.
- **O item** não queima, não some com o tempo, não explode e não entra em baús nem em caixas.

### Um de cada

O conteúdo não fica no bloco nem no item. Ele fica em um **cofre** do mundo (`data/mathmod_seals.dat`), sob um número, e o bloco e o item só têm o número. Copiar o item, ou o bloco com um comando, não copia nada: quem abre primeiro leva tudo, e a cópia fica vazia.

- A ordem é sempre a mesma: guardar uma cópia, esvaziar, trocar o bloco e gravar o cofre em disco.
- O que foi aberto ainda fica 20 minutos no cofre. Se o jogo cair, o bloco selado pode estar de volta no lugar, e então abre outra vez.
- `/mathmod seal list` mostra o que espera, e `/mathmod seal give <número>` devolve um item perdido. Os dois são de administrador.
- Um bloco selado que veio com o mundo, como o da casa da neve, só ganha número quando alguém o toca.

### O que ele recusa

| Recusa | Por quê |
| --- | --- |
| O que não guarda nada | Não há o que selar |
| Trancado com nome de chave | Tirar do lugar passaria pela tranca |
| Portas, camas, placas, geradores de monstros, baú do Ender, blocos de comando | Metade de um bloco, ou algo que não é de quem o leva |
| Peças do MathMod | Âncoras e Cisternas têm as próprias regras |
| Canos e cabos | Fazem parte de uma rede do outro mod |
| Mods na lista do servidor | `ae2`, `create`, `immersiveengineering` e `refinedstorage`, de início |
| O que já tem um selo dentro | Um dentro do outro cresceria sem fim |
| Mais de 1 MB de dados | Protege o servidor |
| Lugares protegidos | As mesmas perguntas da base de terreno |

Quando recusa, nada muda, e nada é gasto. Ele não diz o que há dentro.

### Escolhas nossas

A pessoa pode mudar qualquer uma.

- **Preço fixo:** Espaço 2 e Estabilidade 4, cheio ou vazio. Um preço que muda contaria o que há dentro. É um palpite.
- **Quebrar, carregar e abrir são de graça.**
- **Qualquer pessoa abre,** como um baú comum.
- **Um só por espaço** no inventário.
- **O que é de outro mod vai junto,** mas nenhum mod foi testado. Uma máquina que guarda a própria posição ou o dono pode se confundir.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Um baú selado entre as camas da casa do matemágico, na aldeia da neve, e no manual |
| 2. Tradição, e para quê | Guardiões do remanescente: mudar de casa no inverno sem perder nada |
| 3. Como quebra | Diz por quê e não cobra. Um item perdido volta pelo número |
| 4. O que o lugar muda | O alcance do olhar: o dobro no Nether, a metade no End |
| 5. O que a acorda | Só o talismã |
| 6. Quem paga sem ninguém | Ninguém: ela pede uma pessoa |
| 7. O que diz para fora | O que foi selado, ou o motivo da recusa e onde |
| 8. O que a limita | Um bloco por vez, o alcance, o preço, as recusas e a proteção |
| 9. O que se edita | Preço em arquivo; duas etiquetas, `seal_refused` e `seal_allowed`; a lista de mods e "só o permitido" no servidor; o baú da casa |

### O que ficou de fora

- Selar vários de uma vez está na sétima parte, e levar por ritual, na sexta.
- Mods de máquinas e de proteção de verdade, e duas pessoas com o mesmo baú aberto em um servidor dedicado.
- Um sino selado mostra só a armação, porque o resto dele não é um modelo.

### Classes

- `seal/SealWork` (selar e abrir), `seal/SealVault` (o cofre), `seal/SealRules` (as recusas), `seal/SealedContent`, `seal/SealedBlock`, `SealedBlockEntity` e `SealedBlockItem`, `seal/SealCommand`, `client/SealedBlockRenderer`, runa `mathmod:seal_block`.
- Testes: `SealGameTests` e `sanctuaryOfTheCenter`. Capturas: grupo `seal`.

## Sexta parte: levar blocos selados pelo giz

O talismã sela e carrega um bloco por vez. O giz leva vários: a linha que já leva uma pessoa passa a levar os blocos selados. É a segunda das três partes de `entrega/propostas/SELO.md`.

**Verbo:** Levar.

### O desenho

- **Uma linha**, com *Selo* em uma ponta e *Olhar* na outra. *Selo* está na paleta, entre os estados. Em um quadrado, ele é o da sétima parte.
- **Quão longe:** 2 blocos para cada ponto no *Olhar*, até 16. Sem pontos, 8.
- **Quais vão:** os que estão dentro do círculo em volta da Âncora. Sem um círculo, os que estão a até 4 blocos dela. Um segundo círculo, menor, deixa de fora os de dentro.

### O que acontece

1. Usar a Âncora com a mão, ou pisar no gatilho dela, leva todos de uma vez. O mais perto da Âncora vai para onde a pessoa olha, e os outros ficam em volta dele, como estavam. Quem toca a Âncora está mirando nela, então o olhar atravessa a Âncora e segue até o que está atrás.
2. Eles chegam ainda selados. Quem abre é a mão, como na quinta parte.
3. **Vão todos, ou nenhum.** Um lugar ocupado, protegido ou riscado de giz recusa a viagem inteira, diz onde, e nada é gasto.
4. A Âncora diz antes quantos blocos iriam e o preço. O *Efeito*, na tela dela, mostra quais são.

### De canto a canto

Na estação de uma Triangulação (`docs/E7_RITUALS.md`), a mesma linha leva os blocos ao canto para onde a pessoa olha, a até 256 blocos. Cada um chega ao mesmo lugar em volta da outra Âncora, e a pessoa fica.

- Os cantos são da mesma rede: um pode levar pessoas, e o outro, blocos.
- Um bloco selado **não conta** na estrutura de uma estação nem de um altar. Sem isso, um baú à espera quebraria a meia-volta igual que a própria estação pede. Um baú aberto ali volta a contar, e o manual avisa.
- Um lugar ocupado do outro lado recusa. Uma pessoa pode ser posta ao lado; um baú, não, porque ninguém saberia onde ele foi parar.

### Preço

| O que | Quanto |
| --- | --- |
| A linha | Precisão 1 e Espaço 2, mais o que o alcance pede |
| Cada bloco | Espaço 1 a mais |
| Sozinha | também uma Pérola de Ender por vez |
| Em uma Triangulação | a pérola só ao marcar o canto, uma vez por Âncora |

### Escolhas nossas

A pessoa pode mudar qualquer uma.

- **16 blocos por vez,** os mais perto primeiro. O servidor pode baixar ou subir, até 64.
- **Só uma pessoa os leva.** Redstone, um altar e uma rede não, porque a proteção de um terreno pergunta quem é. Isso segue a regra da base de terreno.
- **O preço conta os blocos,** e não o que há dentro: contar o conteúdo diria o que alguém guardou.
- **Nada cai sobre giz.** Um bloco inteiro apagaria o desenho.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na lição *Linha: levar selados* do guia e em duas páginas do manual. Nenhuma ruína ensina isto ainda |
| 2. Tradição, e para quê | Guardiões do remanescente: mudar uma casa inteira sem abrir uma caixa. É só um ponto de vista, e não tranca nada |
| 3. Como quebra | Diz por quê e onde, e não cobra. Se algo falha no meio, todos voltam ao lugar |
| 4. O que o lugar muda | O alcance da linha e o lado do triângulo seguem a dimensão |
| 5. O que a acorda | A mão, ou o passo de alguém no gatilho |
| 6. Quem paga sem ninguém | Ninguém: ela pede uma pessoa. A Cisterna pode pagar por ela |
| 7. O que diz para fora | Quantos iriam, o preço, um clarão nas duas pontas e o motivo da recusa |
| 8. O que a limita | 16 blocos por vez, 16 de alcance ou 256 entre cantos, o preço, os lugares livres e a proteção |
| 9. O que se edita | `seal.space_per_carried_block` e `blocks.sealed_carried_at_once` em arquivo, e a runa `mathmod:carry_sealed`, que se desliga |

### O que ficou de fora

- Selar vários de uma vez, que está na sétima parte.
- Uma ruína que ensine isto.
- Mods de proteção de verdade, e duas pessoas de verdade no mesmo triângulo.

### Classes

- `seal/SealHaul` (quais vão, para onde, as recusas e a viagem), `drawing/CircleReading` e `Phrase.carriesSealed` (a leitura), `program/CircleProgram` e `ProgramExecutor` (a runa `mathmod:carry_sealed`), `ritual/TriangulationCorner` (de canto a canto), `ritual/RitualEffects` (o efeito na tela).
- Testes: `CircleReadingTest`, `CircleProgramTest`, `SealHaulGameTests` e `sealedChestsGoFromCornerToCorner`. Capturas: grupo `sealline`.

## Sétima parte: selar vários de uma vez

O talismã fecha um bloco por vez. Um quadrado de giz fecha todos os de um tipo em volta da Âncora, com um toque. É a última das três partes de `entrega/propostas/SELO.md`.

**Verbo:** Escrever. O bloco fica onde está, e só muda como ele está.

### O desenho

- **Um quadrado,** lido a partir do canto do norte: *Bloco*, *Selo*, vazio, vazio. *Bloco* diz qual, como o barril, ou um grupo, como todos os baús.
- **Os dois últimos cantos ficam vazios.** O quarto está guardado para um *por quanto tempo* no futuro.
- **Até onde:** o círculo em volta, até 8 blocos. Sem um círculo, 4. Um segundo círculo, menor, deixa de fora os de dentro.
- *Bloco* é um símbolo das redes. Com *Selo* na figura, o desenho passa a ser de um círculo comum. Sem *Selo*, nada mudou.
- O quadrado ocupa a Âncora inteira: nenhuma outra figura age com ele. Um *Recado* no meio ainda avisa as próximas Âncoras.

### O que acontece

1. Usar a Âncora com a mão, ou pisar no gatilho dela, fecha até 8 blocos, os mais perto primeiro. Um novo toque fecha os seguintes.
2. Cada um vira um bloco selado da quinta parte, com o próprio número. As duas metades de um baú duplo se fecham em dois selos.
3. **Fecham todos, ou nenhum.** Um bloco trancado, protegido ou recusado para o conjunto inteiro, a Âncora diz qual e por quê, e nada é gasto.
4. A Âncora diz antes quantos fecharia e o preço. O *Efeito*, na tela dela, mostra quais são.

### Preço

Espaço 2 e Estabilidade 4 por bloco, cheio ou vazio: o mesmo que o talismã pede. Oito blocos pedem 48 de qualquer pagamento da Âncora. Giz violeta aceita o que paga Espaço, e giz verde, o que paga Estabilidade, como em todo círculo.

### Escolhas nossas

A pessoa pode mudar qualquer uma.

- **8 blocos por vez,** como a proposta diz. O servidor pode mudar, de 1 a 64.
- **Selar vários não dá desconto.** O giz poupa toques, e não preço.
- **Só uma pessoa os sela.** Redstone, um altar e uma rede não, pelo motivo da sexta parte.
- **Um grupo que inclui algo recusado recusa tudo.** Com *todos os baús*, um baú do Ender dentro do círculo impede os outros. Assim ninguém acha que fechou o que não fechou. Um círculo menor, ou um bloco só, resolve.
- **Uma Cifra com este quadrado não entra em um talismã,** e agora a da linha da sexta parte também não. As duas mexem em blocos em volta de uma Âncora, e o talismã diz isso ao copiar.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na lição *Quadrado: selar vários* do guia e em uma página do manual. Nenhuma ruína ensina isto ainda |
| 2. Tradição, e para quê | Guardiões do remanescente: guardar um depósito inteiro antes de uma mudança. É só um ponto de vista, e não tranca nada |
| 3. Como quebra | Diz por quê e onde, e não cobra. Se um deles falha no meio, os que já fecharam se abrem como estavam |
| 4. O que o lugar muda | O alcance do círculo segue a dimensão |
| 5. O que a acorda | A mão, ou o passo de alguém no gatilho |
| 6. Quem paga sem ninguém | Ninguém: ela pede uma pessoa. A Cisterna pode pagar por ela |
| 7. O que diz para fora | Quantos fecharia, o preço, o giz que se fecha em cada um e o motivo da recusa |
| 8. O que a limita | 8 blocos por vez, 8 de alcance, o preço, o que o Selo aceita e a proteção |
| 9. O que se edita | `seal.space_per_block`, `seal.stability_per_block` e `blocks.sealed_at_once` em arquivo, as etiquetas do que o Selo aceita, e a runa `mathmod:seal_blocks`, que se desliga |

### O que ficou de fora

- *Por quanto tempo*, no quarto canto.
- Uma ruína que ensine isto.
- Mods de proteção e máquinas de outros mods, de verdade.

### Classes

- `seal/SealWork` (todos ou nenhum, e a volta), `seal/SealCircle` (quais são e o preço), `drawing/CircleReading` e `Phrase.sealsBlocks` (a leitura), `drawing/NetworkReading` (deixa o desenho para o círculo), `drawing/ChalkFunction` (a janela), `program/CircleProgram` e `ProgramExecutor` (a runa `mathmod:seal_blocks`), `ritual/RitualEffects` (o efeito na tela).
- Testes: `CircleReadingTest`, `ChalkFunctionTest`, `FreehandTest`, `CircleProgramTest` e `SealSquareGameTests`. Capturas: grupo `sealsquare`.

## Oitava parte: avisar

Uma rede já sente, conta e julga. Agora ela também conta a alguém. Um símbolo novo, *Aviso*, diz que uma medida sai do chão e chega a quem assinou.

**Verbo:** Avisar.

### O desenho

- *Aviso* fica entre os símbolos de "vira", ao lado de *Sinal* e *Recado*. Ele vai na Âncora, no meio de uma contagem, de um Juízo ou de uma lista, na área de um Centro aceso.
- O exemplo da lição: um pentágono com *Rol* no canto norte e *Aqui* dois cantos depois, e *Aviso* na Âncora. Ele avisa que alguém do Rol chegou a até 4 blocos.
- O valor de um *Aviso* também segue pelo fio de giz da Âncora, como o do *Sinal*.
- Em uma Folha, e no meio de um círculo comum, ele não vale.

### O que acontece

1. **Quando o valor sai do zero,** um sino toca na Âncora, para quem estiver perto, seja quem for.
2. Quem assinou um Rol da área do Centro lê uma frase, com um som baixo, onde estiver, também em outra dimensão: *Aviso da Âncora em 12, 64, -30: alguém do Rol chegou.*
3. Depois o sino descansa 10 segundos. O que acontece nesse tempo não é avisado depois.
4. Sem Rol na área, só o sino toca.

### O que ele nunca faz

- **Nunca diz quem chegou, nem quantos.** Vale o que `docs/E9_NETWORK.md` já promete.
- **Nunca se passa pelo servidor.** A frase sempre começa pelo lugar da Âncora, e ninguém escreve o texto.
- **Nunca fala com quem não assinou.** O Rol diz isso a quem vai assinar.
- **Não toca ao acender o Centro** nem ao terminar o desenho: o que já estava lá não é novidade.

Só quem é dono de um Rol apaga um nome. Por isso, quem assinou pode deixar de ler com `/mathmod calls off`, e voltar com `/mathmod calls on`. Um clique na frase já escreve o comando. Os outros comandos do mod continuam só para administradores.

### Escolhas nossas

A pessoa pode mudar qualquer uma.

- **É grátis,** como sentir e contar.
- **Quem lê é quem assinou,** e não quem riscou. Quem chega também lê, porque deixar uma pessoa de fora diria às outras quem foi.
- **Descanso de 10 segundos** por Âncora. O servidor pode mudar, de 1 a 3600.
- **Uma pessoa lê no máximo um aviso por segundo,** e até 5 esperam. É segurança, e não muda em arquivo.
- **O Rol de outro Centro da rede não conta:** só o da própria área.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na lição *Um sino que avisa* e em uma página do manual. Nenhuma ruína ensina isto ainda |
| 2. Tradição, e para quê | Compositores de correspondências: saber de casa sem estar nela. É só um ponto de vista, e não tranca nada |
| 3. Como quebra | Sem o Centro, ou sem um símbolo, ele se cala |
| 4. O que o lugar muda | O céu, quando é ele que se mede. O aviso atravessa dimensões |
| 5. O que a acorda | A rede, uma vez por segundo |
| 6. Quem paga sem ninguém | Ninguém: é grátis. O Centro é que precisa estar aceso |
| 7. O que diz para fora | O sino, a frase, e o valor na tela, no fio e no Quadro da Rede |
| 8. O que a limita | O descanso, um aviso por segundo para cada pessoa, a assinatura e o comando |
| 9. O que se edita | `network.call_pause_seconds` em arquivo |

### O que ficou de fora

- *Aviso* no meio de um círculo comum, para dizer que uma magia agiu.
- Um título grande na tela, e uma ruína que ensine isto.
- Duas pessoas de verdade em um servidor dedicado.

### Classes

- `ritual/NetworkCalls` (o sino, a frase, a espera e o comando), `ritual/NetworkCenter.think` (quando o valor sai do zero), `errand/Beads.signers`, `errand/NetworkWords.called`, `drawing/Errand.Result.Call`.
- Testes: `NetworkReadingTest` e `theBellTellsThoseWhoSigned`. Capturas: grupo `calls`.
