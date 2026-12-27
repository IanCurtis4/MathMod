# E11½, quarta parte: ruínas pequenas

Regras de origem: `INTEGRACAO-AO-JOGO.md`, na linha 4 da tabela das partes: "Giz antigo, seis ruínas e a epifania do lugar". Fica pronta quando "alguém aprende um ritual sem abrir o manual". As outras partes da E11½ já feitas estão em `docs/E5_CHALK_GLYPHS.md` (redstone e correntes) e em `docs/E9_NETWORK.md` (sentir e recolher).

## O que é

Um ritual que parou por **um erro só**, no meio do mundo. Tem até 17 blocos de lado, uma placa que diz o que era e o que quebrou, outra que diz o próximo passo, e um baú com o que falta. Tocar a Âncora aponta o erro e não gasta nada. Na Triangulação é preciso tocar as três antes.

| Ruína | Tradição e lugar | O erro | O conserto |
|---|---|---|---|
| Altar de Correspondência | Compositores de correspondências; planície e campina | Um dos quatro testemunhos é um tijolo | Pôr o quartzo do baú, jogar ametista e tocar |
| Coro Harmônico | Coletores de médias; savana | A voz a sudeste está dois toques abaixo do acorde | Dois toques no bloco musical, ametista e tocar |
| Gnômon de Eratóstenes | Medidores de horizonte; deserto | Um teto esconde o sol da haste | Quebrar a laje sobre a haste, esperar as duas horas e tocar |
| Torno de Cavalieri | Construtores de limites; taiga | O molde do sul tem um bloco a mais que o do norte, e o anel parou no fim | Tirar o bloco, jogar ametista e tocar. As tábuas já estão no barril |
| Centro da rede | Guardiões do remanescente; neve | O canto sudeste caiu | Refazer os cinco blocos do canto com os do baú, e tocar |
| Triangulação | Medidores e Construtores; todos os lugares acima, menos a neve | Um canto fecha um ângulo de 21°, e o mínimo é 30° | Levar o portal do meio 4 blocos ao sul, traçar a linha de novo e tocar os três |

O desenho e a estrutura são os do manual (`Lessons`), nos blocos de cada tradição. **As cores e os blocos são uma proposta:** o documento dá o nome e o lugar de cada tradição, mas não a aparência. Estão todos em `Ruin`.

| Tradição | Blocos |
|---|---|
| Compositores | Tijolo de pedra, com musgo, e carvalho |
| Coletores | Tijolo de barro e acácia |
| Medidores | Arenito e terracota laranja |
| Construtores | Pedregulho com musgo e pinheiro |
| Guardiões | Pedra-negra polida e terracota azul-clara, sob um telhado que segura a neve |
| Medidores e Construtores, juntos | Tufo e bétula |

## Giz antigo

- O giz de uma ruína é cor de osso. A chuva não o lava e o giz não o apaga.
- Ele é lido como qualquer outro. Vai embora com o chão embaixo dele, ou com a Âncora: quem leva a Âncora leva uma comum.
- O que alguém traça por cima ou ao lado é giz comum.

## Epifania do lugar

- **Quando:** na primeira vez que uma pessoa faz funcionar cada um dos seis rituais, na ruína ou em casa. Quem nunca achar uma ruína não perde nada.
- **Uma vez por pessoa.** Quem chega depois toca o ritual já consertado e tem a sua. O Altar e o Centro se apagam e acendem de novo, sem perder o que foi pago. No Coro, a segunda pessoa precisa pagar outra vez, e o baú tem para duas.
- **O que abre:**

| Ritual | O que ensina |
|---|---|
| Altar de Correspondência | O mesmo que o manuscrito *A medida vinculada* |
| Centro da rede | O mesmo que *O caderno dos remanescentes* |
| Gnômon e Triangulação | O mesmo que *O horizonte rotacionado* |
| Coro Harmônico | O mesmo que a epifania *Correspondência harmônica* |
| Triangulação, também | O triângulo no compasso |
| Torno de Cavalieri | O quadrado e o hexágono no compasso |

- Os Construtores não têm runas nem teoremas próprios. Por isso ensinam figuras.
- Nenhum ritual fica trancado. Os manuscritos continuam sendo o outro caminho.
- O Gnômon ensinava antes de pagar a viagem, e continua assim.

## Textos

Os cinco manuscritos dos rituais tinham uma frase. Agora têm três páginas, e a terceira diz o conserto. Há um novo, *A parede que caiu*, para o Centro: *O caderno dos remanescentes* já dá o conhecimento a quem lê, e a epifania vem de fazer funcionar.

## Onde aparecem

- **Só em terreno novo.** Um mundo antigo ganha ruínas onde ninguém foi ainda. O manual diz isso.
- Em chão seco e quase plano: no máximo 3 blocos de diferença entre cinco pontos. Nunca na água.
- Longe de aldeias: 8 chunks. Se outra estrutura, do jogo ou de outro mod, tiver uma peça a até 4 blocos, a ruína inteira não aparece.
- O chão desce até encontrar terra firme, e nada flutua.
- A Triangulação lê uma fila de blocos além do piso, a leste e a oeste. Ali a terra vira tufo, para nenhuma árvore nascer: a Âncora contaria o tronco como parte da estrutura.
- **Raridade:** uma tentativa em cada quadrado de 16 chunks. Em três mundos medidos (sementes 2, 3 e 4) havia 20 a 36 ruínas em 5.120 × 5.120 blocos, perto de 1 por km². De um ponto qualquer, a mais próxima fica, na metade dos casos, a menos de 380 a 540 blocos, e em 9 de cada 10 a menos de 700 a 950. Quem não sabe a direção anda bem mais: pela conta, 5 a 9 km em linha reta entre uma e outra, vendo 80 blocos para cada lado. Um mundo pode ter uma tradição longe do começo.
- **Peso no servidor:** com o jogo já aquecido, até 0,13 ms a mais por chunk novo, na média, de uns 60 a 75 ms que o jogo já gasta. A primeira leva, ainda fria, teve 0,6 ms. Um chunk que tem parte de uma ruína leva perto de 2 ms a mais.

### Mudar por datapack

| Arquivo | O que diz |
|---|---|
| `data/mathmod/mathmod/small_ruins/<ruína>.json` | Os blocos, a placa, o baú e se ela aparece (`enabled`). Os campos estão em `docs/KUBEJS.md` |
| `worldgen/structure_set/small_ruins.json` | `spacing` e `separation` (distância, em chunks), o peso de cada ruína, e a distância das aldeias |
| `worldgen/structure/small_ruin_*.json` | O degrau máximo do terreno (`steepest_ground`, de 0 a 6) |
| `tags/worldgen/biome/has_structure/small_ruin_*.json` | Os biomas de cada uma |
| `loot_table/chests/small_ruin/*.json` | O que há no baú |

Todos esses números são **de equilíbrio**, pontos de partida. **De segurança**, no código: a altura máxima do degrau (`SmallRuinStructure.STEEPEST`), a fundação de até 12 blocos (`RuinPlan.FOUNDATION`), e a distância das outras estruturas (`SmallRuinPiece.APART`).

## O Gnômon e a chuva

O documento pedia: "A medida deveria olhar a chuva do lugar." Agora ela olha. No deserto o Gnômon mede mesmo quando chove no resto do mundo. Onde chove ou neva de verdade, ele espera.

## Escolhas

- **As placas** têm quatro linhas cada e estão enceradas, para ninguém apagar por engano.
- **Os baús** só têm o conserto, o pagamento de uma ou duas vezes e o manuscrito. O item mais raro é uma pérola do Ender, na Triangulação, porque o ritual a consome.
- **A Triangulação** não aparece na neve: a neve cobria o giz.
- **Os três cantos** cabem em 17 blocos porque a linha de cada um é curta, com 4 blocos.
- **O desenho com um lado a menos**, que o documento cita como possível, ficou de fora: cada ruína tem um erro só.
- **Mapas, aldeias e colossos** são das partes 5 e 6.

## As oito perguntas

1. **Onde se vê primeiro:** andando em terreno novo.
2. **Que tradição, que problema:** a tabela do começo.
3. **Como quebra:** cada ruína é a resposta de um ritual.
4. **O que o lugar muda:** o bioma escolhe a tradição. O Gnômon olha o céu e a chuva dali. O ritual consertado fica, e serve a quem mora perto.
5. **O que a acorda:** uma pessoa que toca a Âncora. O Gnômon mede sozinho.
6. **Quem paga:** quem conserta, com o que está no baú. Uma ruína quebrada não gasta nada.
7. **O que ela diz:** as placas, a mensagem da Âncora, a luz dela depois do conserto, e a epifania.
8. **O que a impede:** nada age sozinho. Nenhuma fere quem chega; o Coro levanta e segura a queda.

## Limites conhecidos

- Árvores crescem depois da ruína, e folhas podem entrar pela borda. Um galho torto de acácia pode, em teoria, chegar a um bloco que a Âncora lê. Ela diz onde, e basta cortá-lo. Não apareceu nos mundos medidos.
- Uma ruína não é protegida: qualquer pessoa pode levar os blocos.
- `/locate structure mathmod:small_ruin_choir` pode apontar um lugar que a ruína cedeu a outra estrutura.
- O baú é de quem abre primeiro. Quem chega depois tem a epifania, mas não o manuscrito.

## Classes

`ruin.Ruin` (tradições e blocos), `ruin.RuinPlan` (cada bloco de cada ruína), `worldgen.SmallRuinStructure` e `worldgen.SmallRuinPiece`, `ritual.RitualEpiphany`. Testes: `RuinAssetTest` e `RuinGameTests`, que conserta cada ruína à mão só com o que há nela. Capturas: grupo `ruins`, e grupo `land` em um mundo com terreno.
