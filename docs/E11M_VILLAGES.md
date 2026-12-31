# E11½, quinta parte: aldeias

Regras de origem: `INTEGRACAO-AO-JOGO.md`, na linha 5 da tabela das partes: "Casa com morador, cinco santuários e o mapa". Fica pronta quando "uma aldeia nova mostra um ritual funcionando". As ruínas estão em `docs/E11M_RUINS.md`.

## O que é

Algumas aldeias novas têm a casa do matemágico: Mesa de demonstração, duas camas, um baú e um morador que já tem o ofício. Ao lado da casa, visto da rua, fica o santuário: um ritual da tradição daquela terra, **inteiro e funcionando**. Duas placas na parede da casa dizem o que ele é e como se usa.

| Aldeia | Tradição | Santuário | Como quem visita o encontra |
|---|---|---|---|
| Planície | Compositores | Altar de Correspondência, sob um telhado | Aceso, com os 20 minutos de um pagamento |
| Deserto | Medidores | Gnômon de Eratóstenes | As duas horas já medidas |
| Savana | Coletores | Coro Harmônico | Afinado |
| Taiga | Construtores | Torno de Cavalieri | Molde pronto, uma fatia feita e outra por fazer, com 64 tábuas no baú |
| Neve | Guardiões | Centro da rede e Cisterna, sob um telhado | Aceso, com 12 de Resto na Cisterna. A casa usa a rede: `E11M_HOUSE.md` |

- **A Triangulação não aparece em aldeia.** Ela é de duas tradições e fica entre elas. O mapa do deserto e o da taiga podem levar à ruína dela.
- **Quem usa paga o preço normal.** A exceção é o primeiro pagamento do Altar. O tempo dele só corre quando há alguém por perto.
- **O santuário não ensina sozinho.** Nenhuma epifania vem dele. Ela vem de fazer o seu, ou de consertar uma ruína. Se alguém redesenha o santuário com giz comum, ele passa a ser um ritual como outro qualquer.

## O mapa da ruína

A partir do **nível 3**, o matemágico vende um mapa por **12 esmeraldas e uma bússola**. O X vermelho marca a ruína mais próxima da tradição da terra dele.

- **Cada mapa leva a uma ruína que nenhum outro mapa aponta.** O documento diz só "a ruína mais próxima da tradição dele". O jogo não sabe, por pessoa, o que cada uma já consertou: as trocas são do aldeão, iguais para todos.
- **Sem ruína ao alcance, não há mapa.** O alcance é de 3.072 blocos. Quem fala com ele lê o porquê. Se o servidor aumentar o alcance, ele procura outra vez.
- **O mapa não leva a um lugar vazio.** Antes de vender, a busca confere se a ruína cedeu o lugar a outra estrutura.
- Um aldeão de selva ou de pântano, que não tem tradição, conhece os seis tipos.

### A busca não trava o servidor

A busca do próprio jogo, a do mapa do cartógrafo, para o servidor até terminar. Medida aqui, levou até 5 segundos. Por isso `RuinSearch` faz um lugar de cada vez, em vários ticks, e o jogo calcula cada um em segundo plano. Um aldeão procura por vez.

Medido com 150 buscas em um mundo novo, de pontos ao acaso: o pior tick gastou 6,8 ms, e a média foi abaixo de 0,1 ms. A resposta veio em até 2,5 segundos. Das 150, 136 acharam uma ruína. As 14 sem ruína foram 5 de 25 na tradição da savana e 9 de 25 na da neve.

## Como a casa entra na aldeia

- Ao abrir o servidor, antes do primeiro chunk, o mod **acrescenta** a casa à lista de casas de cada tipo de aldeia. Nada sai da lista. É [o método que outros mods usam](https://gist.github.com/TelepathicGrunt/4fdbc445ebcbcbeb43ac748f4b18f342), agora testado na 1.21.1. Um datapack só consegue trocar a lista inteira, e isso apagaria as casas dos outros mods.
- O método abre dois campos internos do jogo. Se uma versão nova mudar os nomes, as aldeias nascem sem a casa e o mundo abre do mesmo jeito, com um aviso no registro.
- O terreno tem 15 blocos ao longo da rua e 9 de fundo. Com 18 de fundo ele nunca cabia: as aldeias do jogo deixam no máximo 17 atrás de uma rua, e quase nunca mais de 10.
- A casa encosta na rua como as outras e gira com ela. O santuário não gira: o Gnômon segue o sol.
- **Aldeia que já existe não muda.** Nela, ponha uma Mesa de demonstração perto de um aldeão sem profissão, e ele vira matemágico. O manual diz isso.
- O morador é sempre da gente daquela tradição, mesmo quando a aldeia entra em outro bioma. Assim o mapa dele leva à ruína certa.
- Aldeias abandonadas não têm a casa: o jogo usa outra lista.

### Em quantas aldeias, e o que muda nelas

Medido na geração de 1.050 aldeias de três mundos (sementes 3, 4 e 5), as mesmas com e sem a casa:

| Aldeia | Peso | Com a casa | Com duas ou mais | Camas (sem → com) | Locais de trabalho | Trechos de rua |
|---|---|---|---|---|---|---|
| Planície | 16 | 40% | 7% | 8,5 → 9,5 | 6,3 → 6,5 | 54,5 → 55,1 |
| Deserto | 50 | 31% | 6% | 9,9 → 9,8 | 5,6 → 5,5 | 38,6 → 39,0 |
| Savana | 90 | 38% | 11% | 5,1 → 6,0 | 7,2 → 7,3 | 49,3 → 51,8 |
| Taiga | 14 | 38% | 9% | 8,6 → 9,0 | 6,8 → 6,8 | 45,2 → 44,3 |
| Neve | 12 | 38% | 7% | 10,2 → 10,2 | 7,8 → 8,4 | 47,3 → 46,1 |
| **Todas** | | **38%** | **8%** | 8,2 → 8,7 | 6,7 → 6,9 | 48,0 → 48,4 |

São médias por aldeia. **No total, nada se perde.** Por terra, as maiores quedas são de 0,1 cama e 0,1 local de trabalho no deserto, e de 2% a 3% dos trechos de rua na taiga e na neve, dentro do que o sorteio já varia de um mundo para outro. Uma aldeia em particular nasce diferente do que seria: onde a casa entra, outra deixa de entrar, e o sorteio das seguintes muda.

**A casa cede o lugar a uma rua.** As ruas do jogo seguem o chão, e às vezes uma passa por cima de uma casa. Na savana, algumas levam uma horta inteira. Quando isso cairia sobre a casa do matemágico, ela não é construída, nem o morador: foi assim com 46 de 542 casas sorteadas (8%). As porcentagens já descontam essas; as médias de camas e de trabalho são de antes do desconto, que tira cerca de 0,1 de cada uma.

Os pesos são diferentes porque as ruas de cada terra deixam espaços diferentes.

## O que acontece com o santuário

- **Aldeões não o quebram.** Eles não tiram blocos, e o piso não é terra de plantar. A chuva não lava o giz antigo. Quem visita pode quebrar, como qualquer casa.
- **Desmontar é permitido.** Os blocos são comuns, a Âncora vem vazia e o giz antigo não vem junto. O que se leva é o que se leva de qualquer casa de aldeia, mais uma Âncora, e no máximo 64 tábuas ou 12 de Resto.
- **Não fere ninguém.** O Altar dá velocidade. O Coro só lança quem toca e paga, e segura a queda de volta. O Gnômon leva só quem toca e paga. A opção do servidor sobre magia em pessoas vale para o Altar.
- O Torno tem um cortador de pedras, que é parte da estrutura dele. Um aldeão sem profissão pode virar pedreiro ali.

## Economia

- As trocas antigas continuam as mesmas. O matemágico já existia; mudou só o mapa e o fato de ele poder nascer na aldeia.
- Nenhum aldeão compra mapas, então não há ciclo que gere esmeraldas.
- O mapa existe a partir do nível 3, que pede trocas antes. O que ele poupa é a procura, e não o conserto.

## Mudar por datapack ou pela configuração

| Onde | O que diz | De |
|---|---|---|
| `worldgen/template_pool/village/*/houses.json` | `weight`: quanto a casa pesa na lista de cada aldeia | equilíbrio |
| `mathmod/ruin_map.json` | Nível, esmeraldas, usos, experiência e alcance do mapa | equilíbrio |
| `mathmod/world_ciphers/*.json` | A Cifra que o matemágico vende: nível, esmeraldas, usos e experiência (`docs/CIFRAS.md`) | equilíbrio |
| `loot_table/chests/mathemagician_house.json` | O baú da casa | equilíbrio |
| `loot_table/chests/mathemagician_house_supplies.json` | O barril da casa da neve | equilíbrio |
| `loot_table/chests/mathemagician_house_sealed.json` | O baú selado da casa da neve (`VERBOS.md`, quinta parte) | equilíbrio |
| `mathemagicianInVillages`, no arquivo do servidor | Desliga a casa nas aldeias novas | escolha do servidor |
| `RuinSearch.NANOS_PER_TICK` | 2 ms por tick para a busca | segurança, no código |
| `RuinMapSettings.MAX_SEARCH` | O alcance nunca passa de 4.096 blocos | segurança, no código |
| `SanctuaryPlan.FOUNDATION` | Até 8 blocos de fundação | segurança, no código |

O peso novo vale quando o mundo abre outra vez, e só para aldeias ainda não geradas.

## Escolhas

- **O santuário é um exemplo para olhar e copiar.** Se ele desse a epifania, a ruína perderia a razão.
- **O giz do santuário é o antigo**, cor de osso, para a chuva não o lavar.
- **O Altar e o Centro têm telhado.** O documento pede para o Altar. O Centro fica na neve, que cobriria o giz.
- **O desenho do Coro é menor que o da lição**, para caber entre os blocos musicais e longe da casa.
- **O Quadro e a fornalha que se alimenta**, que o documento cita para esta casa, estão na da neve, desde a parte 7. A porta que obedece ficou na casa-prova (`docs/E11M_HOUSE.md`).
- **O morador não lança magias nem entrega epifanias.** O documento diz isso.
- **A casa avulsa antiga** (`mathemagicianHouseEnabled`) continua como era, desligada.

## As oito perguntas

1. **Onde se vê primeiro:** em uma aldeia nova.
2. **Que tradição, que problema:** a tabela do começo.
3. **Como quebra:** à mão, como qualquer casa. A ruína é o ritual quebrado; o santuário é o inteiro.
4. **O que o lugar muda:** a aldeia escolhe a tradição e os blocos. O mapa leva à ruína da mesma tradição.
5. **O que o acorda:** o Altar e o Centro já estão acesos. Os outros esperam um toque.
6. **Quem paga:** quem usa, menos o primeiro pagamento do Altar.
7. **O que ele diz:** as placas, a Âncora acesa e a mensagem do toque.
8. **O que o impede:** a opção do servidor sobre magia em pessoas, a falta de pagamento, ou alguém que levou um bloco.

## Limites conhecidos

- Aldeias de outros mods não ganham a casa. Um datapack pode usar o elemento `mathmod:mathemagician_house` nelas.
- O mapa mostra a água e deixa a terra em branco até alguém andar ali com ele.
- Uma ruína já visitada, mas sem mapa, ainda pode ser vendida em um mapa.

## Classes

`ruin.SanctuaryPlan` (cada bloco), `worldgen.MathemagicianVillageElement` e `worldgen.VillageHouses` (a casa na aldeia), `worldgen.RuinSearch` (a busca), `acquisition.RuinMaps` e `acquisition.RuinMapSettings` (o mapa). Testes: `SanctuaryGameTests`, `RuinMapGameTests`, `RuinMapSettingsTest` e `VillageAssetTest`. Capturas: grupo `village`, em um mundo com terreno.
