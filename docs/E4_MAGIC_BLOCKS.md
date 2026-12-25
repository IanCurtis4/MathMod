# E4: blocos mágicos

Regras de origem: `docs/W0_WORLD_LAYER_DECISIONS.md`, seções 1 e 3.

## Mesa de demonstração (`mathmod:demonstration_table`)

- **Usar com um talismã** em qualquer mão abre a Mesa de Prova, mesmo com uma prova já inscrita. Sem talismã, a mesa avisa o que falta.
- **Tiers:** na mão, o talismã só recebe provas de Tier I. As demais são inscritas na mesa. O servidor confere em todos os caminhos: teorema pronto, fórmula da Mesa de Prova e Laboratório.
- **O que não muda:** lançar continua livre em qualquer lugar, e talismãs já inscritos seguem valendo. A mesa não dispensa estudo nem itens.
- **Livro-Razão:** na mesa, passar o mouse em um custo mostra quais runas pedem aquilo e por quê. O medidor de runas mostra o peso de cada uma.
- **Alcance:** a tela fecha se a mesa for quebrada ou se o jogador se afastar.
- **Nível da mesa:** sozinha, ela inscreve até o Tier II. Os Tiers III e IV pedem um altar em volta. Regras em `docs/E6_STRUCTURES.md`.

Dos 34 teoremas, 11 são de Tier I: hop, dash, arc_leap, recoil, right_angle, planar_dash, oblique_leap, orthogonal_step, blink, ray_marker e factored_leap. Os outros 23 precisam da mesa, e 8 deles também do altar.

## Pedestal de testemunho (`mathmod:witness_pedestal`)

- **Receita:** ardósia bruta, giz rúnico e ardósia bruta em cima; ardósia bruta no centro; 3 ardósias brutas embaixo.
- **Usar com um catalisador** coloca uma unidade. Usar de novo devolve o item. Testemunhos que a magia gasta são recusados.
- **Quando serve:** o conjurador está a até 4 blocos do pedestal, e há uma Mesa de demonstração ou Âncora rúnica a até 4 blocos dele. A distância é a mesma da Cisterna: 8 no Nether e 2 no End.
- **O que muda:** o catalisador no pedestal vale como se estivesse no inventário e se desgasta pela metade, uma unidade a cada 128 usos. No inventário continua valendo, com 64 usos.
- **Desgaste:** a conta fica no jogador, por material. Tirar, trocar ou quebrar o pedestal não perdoa nada.
- **Ordem:** o pedestal é usado antes do inventário. Se a prova pede 3 unidades e há 1 no pedestal, as outras 2 vêm do inventário.
- **Livro-Razão:** a unidade servida aparece como modificador `pedestal`.
- **Comparador:** 15 com um item, 0 vazio. Funis não alcançam o item.

## Ciclo do Resto

Esta parte fecha um ciclo inteiro na sobrevivência: o Gnômon gera Resto, a Cisterna guarda e a Âncora gasta.

O Resto é um número guardado na Cisterna. Não é item, então funis e canos de itens não o movem.

## Gnômon (`mathmod:gnomon`)

- **Receita:** relógio em cima; ametista, giz rúnico e ametista no meio; 3 ardósias profundas brutas embaixo.
- **Ritmo:** de 2,5 a 10 unidades por hora, conforme a força da ressonância no lugar. O sinal do campo não importa. O ritmo não muda com a hora do dia.
- **Comparador:** lê a força do campo, de 0 a 15.
- **Mão vazia:** mostra o ritmo, a próxima unidade e se achou uma Cisterna.

## Prensa de testemunhos (`mathmod:witness_press`)

- **Receita:** ferro, pistão e ferro em cima; giz rúnico no meio; 3 ardósias profundas brutas embaixo.
- **Uso:** clicar com um item prensa uma unidade. Segurar o botão prensa a pilha. O que não cabe no inventário cai no chão.
- **O que sai:** um testemunho pronto por ponto de atributo do item. Uma ametista vira 2 de energia, 1 de precisão e 1 de estabilidade. O valor total é o mesmo, e a Prensa não cobra nada.
- **O que ela recusa:** catalisadores, testemunhos já prontos e materiais de packs com um atributo fora das 8 grandezas, que perderiam parte do valor.
- **Testemunho pronto:** 8 itens, `mathmod:<grandeza>_witness`. Cada um paga 1 ponto, é gasto no lançamento, conta como Tier I e não aumenta o orçamento de runas. Por isso as provas maiores ainda pedem alguns materiais inteiros.
- **Preparar:** cada item que a receita gastaria é trocado, inteiro ou nada, pelos testemunhos que pagam o mesmo pedido sem sobra. Catalisadores e o que o tier ou o orçamento exigem ficam. Só entram testemunhos que o jogador carrega. Sem eles, as receitas das 34 provas não mudam.
- **Quando acabam:** a preparação guardada no talismã continua pedindo testemunhos. **Preparar** acende de novo e volta para os itens comuns.
- **Troca:** quem paga com testemunhos não deixa sobra, então não ganha Resto. Quem paga com o item inteiro perde metade da sobra, mas a outra metade vira Resto.

## Cisterna do Resto (`mathmod:remainder_cistern`)

- **Receita:** cobre, vidro e cobre em cima; vidro, giz rúnico e vidro no meio; 3 ardósias profundas brutas embaixo.
- **Capacidade:** 64. Os lados mostram o nível em 5 estágios, e o comparador lê de 0 a 15.
- **Quebrar:** devolve o bloco vazio. O conteúdo se perde.

## Âncora Rúnica

Se a prova pede ametista e não há oferenda no chão, a Âncora tira 4 de Resto por fragmento. O valor sai de uma única Cisterna ao alcance, tudo ou nada. Uma oferenda no chão é usada primeiro. Se um pack troca o sacrifício por um item que não aceita ametista, o Resto não o substitui.

## Sobra de um lançamento

Os itens costumam pagar mais atributos do que a prova pede. Parte dessa sobra vira Resto.

- **Quanto:** metade da sobra, arredondada para baixo. A sobra conta só até o total que a prova pede. Assim, empilhar itens baratos em uma prova pequena não rende mais.
- **O que conta:** só itens gastos. Catalisadores ficam com o jogador e não deixam sobra. Itens devolvidos pela Conservação também não. No criativo não há sobra.
- **Parcimônia:** a prova pede menos, então a sobra dos mesmos itens pode crescer.
- **Onde fica:** na Cisterna com espaço mais próxima do ponto onde o jogador estava ao lançar, na mesma distância das Âncoras. O que não cabe nela se perde. Sem Cisterna, a sobra se perde, como antes.
- **Quando:** só em lançamentos que dão certo.
- **Na tela de magias:** a Cisterna aparece no fim da receita com `+N`, acesa se há uma por perto e apagada se não há. O Livro-Razão dos recursos mostra a mesma conta. A tela não sabe se a Cisterna está cheia; a mensagem do lançamento diz quanto entrou de fato.

Das 34 provas prontas, 23 deixam sobra: 18 deixam 1, 4 deixam 2 e o Manto Alquímico deixa 4. Quatro lançamentos de Dash gastam 4 ametistas e devolvem 4 de Resto, o preço de 1 ametista na Âncora.

## Distância

A Cisterna precisa estar a até 4 blocos em cada eixo. O valor segue o `range_scale` da dimensão: 8 no Nether e 2 no End, com teto de 8. O Gnômon só procura no próprio chunk. A Âncora pode achar uma Cisterna em chunk vizinho, se ele já estiver carregado.

## Por que o ritmo não se burla

O trabalho feito fica no chunk, em `mathmod:gnomon_clock`, e segue o tempo do mundo.

| Tentativa | Resultado |
| --- | --- |
| Quebrar e recolocar | O progresso continua de onde estava. |
| Vários Gnômons no chunk | Dividem o mesmo tempo. O total não passa de 10 por hora. |
| Acelerar o bloco com outro mod | Ticks no mesmo instante não contam. |
| Funis | O Resto não é item. |
| Deixar o chunk descarregado | O tempo parado não conta. Cada passo vale no máximo 1 segundo. |
| Ficar sem Cisterna para acumular | Só 1 unidade pronta espera. |

Um Gnômon em cada chunk vizinho rende em cada um deles, porque o limite é por chunk. Cada um precisa da própria Cisterna. Acelerar o tempo do mundo inteiro, com `/tick`, também acelera o Gnômon.

## Quanto rende

Uma prova de Âncora com sacrifício custa 4 de Resto, o mesmo que 1 ametista.

| Força do campo | Resto por hora | Provas de Âncora por hora | Cisterna cheia em |
| --- | --- | --- | --- |
| 0 | 2,5 | 0,6 | 25,6 h |
| 15 (máximo) | 10 | 2,5 | 6,4 h |

A Cisterna cheia paga 16 provas. Com Faísca de Oferenda, o máximo é 2,5 pós de pedra luminosa por hora por chunk, e o jogador precisa ativar a Âncora a cada vez.

## Trabalho do servidor

Cada Gnômon trabalha uma vez por segundo. A busca por Cisterna só acontece com uma unidade pronta, no máximo a cada 5 segundos, em até 8 blocos por eixo, e nunca carrega chunks. A ressonância é lida de novo só quando os dados do ambiente recarregam ou o bloco é carregado.

## Aldeão matemágico

- **Como surge:** um aldeão sem profissão que chega a uma Mesa de demonstração livre assume o ofício. A mesa está na tag `minecraft:acquirable_job_site`; sem ela os aldeões ignoravam o bloco. Mesas já colocadas em mundos antigos também servem.
- **Ofertas:** cada nível tem uma troca própria e, a partir do 2, um manuscrito daquele nível, se houver.

| Nível | Troca | Usos até repor |
| --- | --- | --- |
| 1 | Compra 24 papéis por 1 esmeralda | 16 |
| 1 | Vende 2 gizes rúnicos por 1 esmeralda | 12 |
| 2 | Compra 10 fragmentos de ametista por 1 esmeralda | 12 |
| 3 | Vende 4 testemunhos prontos por 1 esmeralda, de uma grandeza sorteada para cada aldeão | 12 |
| 4 | Vende 1 sal vital, elixir mercurial ou pó umbral por 2 esmeraldas, sorteado para cada aldeão | 12 |
| 5 | Vende 1 lente noctiluzente por 14 esmeraldas | 3 |

- **O que ele não vende:** Resto, blocos e materiais acima do Tier II. O caminho do Tier III em diante continua sendo a fabricação.
- **Aldeões antigos:** as ofertas são sorteadas quando o nível é alcançado. Quem já tem um nível não ganha a troca nova dele.
- **Configuração:** com `mathemagicianTradesEnabled` desligado, só a compra de papel fica. Com `mathemagicianProfessionEnabled` desligado, ninguém assume o ofício e quem ainda não trocou o perde. Um aldeão sem profissão ainda pode ir até a mesa e deixá-la ocupada; ao religar a opção, basta quebrá-la e colocá-la de novo.

## Números em arquivo de dados

Ritmo, capacidade e preço ficam em `data/mathmod/mathmod/remainder.json`. Um datapack muda os valores com um arquivo no mesmo caminho.

```json
{
  "schema_version": 1,
  "gnomon_units_per_hour": { "weakest": 2.5, "strongest": 10.0 },
  "cistern_capacity": 64,
  "anchor_price_per_amethyst": 4,
  "network_items_per_unit": 512,
  "ward_radius_for_one_per_hour": 25.0,
  "chamber_items_per_block": 1728,
  "chamber_kinds_per_slice": 8,
  "chamber_surface_for_one_per_hour": 50.0
}
```

| Campo | Valor |
| --- | --- |
| `schema_version` | obrigatório, `1` |
| `gnomon_units_per_hour` | por chunk e por hora, de 0 a 60: `weakest` sem ressonância, `strongest` com força 15. As forças entre as duas são proporcionais, em passos de 0,1. `weakest` não pode passar de `strongest`. |
| `cistern_capacity` | inteiro de 1 a 1024 |
| `anchor_price_per_amethyst` | inteiro de 1 até a capacidade da Cisterna, já que uma só paga tudo |
| `network_items_per_unit` | itens que 1 Resto leva na rede (`docs/E9_NETWORK.md`), inteiro de 1 a 1000000. Uma Folha gasta o dobro. |
| `ward_radius_for_one_per_hour` | raio da casca, em blocos, que custa 1 Resto por hora na Proteção (`docs/E11_GREAT_RITUALS.md`), de 1 a 1000. O preço cresce com o quadrado do raio. |
| `chamber_items_per_block` | itens que cabem em cada bloco de volume de uma Câmara, inteiro de 1 a 10000 |
| `chamber_kinds_per_slice` | tipos de item para cada bloco de altura de uma Câmara, inteiro de 1 a 64 |
| `chamber_surface_for_one_per_hour` | blocos de superfície de uma Câmara que custam 1 Resto por hora, de 1 a 100000 |

- **Campo que falta:** usa o valor do exemplo acima.
- **Campo desconhecido ou valor inválido:** o arquivo inteiro é recusado, com erro no log que diz o pack e o motivo. Valem os últimos números aceitos desde que o servidor abriu, ou os do exemplo.
- **Recarregar:** `/reload` aplica os números novos na hora. Os lados e o comparador de uma Cisterna parada se acertam quando o conteúdo dela muda.
- **Capacidade menor que o conteúdo:** nada se perde. A Cisterna só volta a receber quando houver espaço.
- **O que não muda por aqui:** os tetos, um só ritmo por chunk e a conta da sobra de um lançamento. O alcance segue a dimensão (`docs/E3_DIMENSION_CONSTANTS.md`).
- **Manual do jogo:** cita os números do exemplo. As mensagens do Gnômon e da Cisterna mostram os que valem no mundo.

## Falta na E4

- Ressonância conforme a hora do dia (E4.5). O Resto para rituais (E4.4) começou no Altar de Correspondência (`docs/E7_RITUALS.md`).
- Âncoras ainda não têm Livro-Razão; a mensagem da Âncora mostra o gasto de Resto.
