# E11½, sétima parte: a casa-prova

Regras de origem: `INTEGRACAO-AO-JOGO.md`, na linha 7 da tabela das partes: "A casa inteira, só com magia, menos a horta". Fica pronta depois de "um dia de jogo sem tocar em nada".

## O que é

Uma casa em que só a magia trabalha: nenhum bloco de redstone, funil ou máquina. **Ela não traz nenhuma magia nova.** Tudo o que faz já existia, e quase tudo já era uma lição do guia.

| O que a casa faz | Com qual magia | Onde está a regra |
|---|---|---|
| Guarda e acha | Centro da rede, baús com a Folha "tudo, na rede", Quadro na parede | `E9_NETWORK.md` |
| Funde | Três Folhas na fornalha: minério em cima, 8 de carvão ao lado, o que sai embaixo | `E9_NETWORK.md` |
| Fabrica | Quatro hexágonos na bancada: pão, tábuas, gravetos e tochas, sempre 8 | `E9_NETWORK.md` |
| Apanha do chão | Um círculo de raio 3. Só leva o que caiu sozinho ou o que alguém do Rol jogou | `E9_NETWORK.md`, oitava parte |
| Abre a porta | Porta de ferro com uma Folha que sente quem assinou o Rol | a mesma |
| Acende à noite | Quatro lâmpadas de cobre, cada uma com a Folha da noite | a mesma |
| Defende | A rede sente um hostil a até 4 blocos e acorda uma Âncora, que joga os hostis para cima | a mesma, e `E5_CHALK_GLYPHS.md` |
| Dá conforto | Altar de Correspondência com pressa, só enquanto há alguém | `E7_RITUALS.md` |
| Paga a si mesma | Um Gnômon enche a Cisterna do piso, e a rede leva Resto às Cisternas do Altar e da guarda | `E4_MAGIC_BLOCKS.md` |

## Onde ela aparece

- **Na aldeia da neve.** A casa do matemágico de lá já tinha um Centro aceso no quintal. Agora ela usa esse Centro: Quadro na parede, um barril com minério e carvão, uma fornalha que se alimenta e uma lâmpada que conhece a noite. A placa diz o que fazer. **Atrás dela, desde 30/12/2026,** há uma forja e um motor, sob o beiral.
- **No manual,** em *Uma casa só com magia*, com a lista do que montar e quem paga.
- **No teste.** A casa inteira (`ProofHouse`) existe no código para o teste e para as capturas. Nenhum mundo nasce com ela.

A porta da casa da aldeia continua comum. Ela obedeceria a um Rol, e ninguém assinou um ali: a casa ficaria trancada para o morador e para quem visita.

## A forja e o motor, atrás da casa da neve

- **A forja:** uma Folha com um Disco, sobre um bloco de cobre. Um oitavo é *Entropia*, e o resto é cobre bruto. Cada 8 viram 10 lingotes, por 2 de Resto (uma Folha custa o dobro). O barril já tem 16.
- **A Borra ao lado:** o cobre velho encostado na forja mostra o que ela faz com um bloco, e há uma no barril para tentar.
- **O motor:** uma Folha com o hexágono sobre gelo compactado, e um Acumulador do lado. Queima carvão do barril até o Acumulador ter dois oitavos. É o frio da neve que dá o rendimento.
- **A fornalha continua com carvão.** Esquentá-la com a energia do motor gastaria mais carvão, e a casa não ensina a gastar.
- **A fornalha da casa agora só leva ferro,** para o cobre ficar com o Disco.
- **A Cisterna nasce com 12 de Resto,** e não 8, por causa das duas levas de cobre.
- Aldeias que já nasceram não mudam.

## Um conserto na aldeia da neve

A Cisterna do santuário ficava na frente da casa, a 9 blocos do Centro. Uma Âncora só alcança uma Cisterna a até 4 blocos. A placa dizia que ela pagava, e ela nunca pagava: nenhum pedido feito ali andava. Agora ela fica no piso do quintal, a 4 blocos do Centro. Aldeias que já nasceram não mudam; nelas, basta pôr uma Cisterna perto do Centro.

## Quanto ela gasta

Medido no teste de um dia inteiro (24.000 ticks), com 64 de Resto guardado e alguém em casa quase o tempo todo:

| O quê | Resto |
|---|---|
| Altar, por pagamento. Foram dois no dia | 4 |
| Guarda, por monstro jogado | 18 |
| Rede, com fusão, fabricação, colheita do chão e entregas | perto de 1 |
| Sobrou, somando as três Cisternas | 39 de 64 |

O Gnômon faz de 0,8 a 3,3 por dia, conforme o chunk (`E4_MAGIC_BLOCKS.md`). Pela conta, fez perto de 2 nesse dia; a produção dele não foi medida à parte. **A casa sem Altar e sem guarda se paga. Com o Altar aceso, ela precisa de mais de um Gnômon, e cada monstro custa uma semana de um.** São preços de magias que já existiam, e palpites até alguém jogar.

## Escolhas

- **A Cisterna fica no piso.** O Centro e o Altar olham 4 blocos para cada lado, do piso para cima, e uma Cisterna ali estragaria a simetria.
- **O Gnômon e a Cisterna estão no mesmo chunk.** É a regra do Gnômon. Quem monta a casa precisa olhar isso.
- **O Altar e a guarda têm Cisternas próprias,** porque a do Centro está longe deles. A rede as mantém com 8 e 24 de Resto.
- **A fornalha fica no alto,** com um bloco livre embaixo: a Folha que recolhe fica ali.
- **A guarda joga para cima.** Assim o monstro sai do alcance de 4 blocos, e a volta dele conta como nova chegada.

## O que a casa não faz, e onde entra

| Falta | Onde entra no plano |
|---|---|
| Plantar e colher (a horta) | Verbos: Transformar e Escrever, sobre a base do P14 |
| Receber quem não assinou, como o morador da aldeia, sem abrir para monstros | Verbos: Ler, com uma lista de quem pode |

## As nove perguntas

1. **Onde se vê primeiro:** na aldeia da neve, em algumas casas do matemágico.
2. **Que tradição, que problema:** Guardiões. Uma casa que trabalha enquanto a pessoa está fora.
3. **Como quebra:** tirar o Centro para tudo. Sem Resto, só param as coisas que carregam; porta e luz são grátis e continuam.
4. **O que o lugar muda:** a ressonância do chunk decide quanto o Gnômon faz. Sem céu, no Nether e no End, a Folha da noite não funciona.
5. **O que a acorda:** a chegada de alguém do Rol, a noite, um monstro, um item no chão ou um baú com minério.
6. **Quem paga:** a Cisterna, que o Gnômon enche.
7. **O que ela diz:** o Quadro mostra cada frase e como vai. Um toque na Folha diz o mesmo.
8. **O que a impede:** falta de Resto, uma peça do altar fora do lugar, uma Folha sem o seu bloco, ou alguém que não assinou.
9. **O que se edita por KubeJS ou datapack:** o barril da casa (`loot_table/chests/mathemagician_house_supplies.json`), o baú, o peso da casa nas aldeias, os preços da rede e do Gnômon (`mathmod/remainder.json`) e a lista do que obedece à rede (`tags/block/network_obeys.json`). A planta da casa fica no código, como as dos outros santuários.

## Limites conhecidos

- O Centro alcança 16 blocos. Uma casa maior pede dois Centros ligados, ou um Nexus.
- A porta sente quem está a até 4 blocos, dos dois lados. Quem fica parado perto dela a mantém aberta.
- A guarda age uma vez por chegada. Um monstro que não sai do lugar não é jogado de novo.

## Classes

`ruin.ProofHouse` (cada bloco da casa inteira), `ruin.HouseDrawings` (o que dizem as Folhas) e `ruin.SanctuaryPlan` (a casa da neve). Testes: `HouseGameTests` (um dia inteiro), `SanctuaryGameTests.sanctuaryOfTheCenter` e `HouseDrawingsTest`. Capturas: grupos `house` e `village/snowy`.
