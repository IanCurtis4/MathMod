# E11½, sexta parte: ruínas gigantes

Regras de origem: `INTEGRACAO-AO-JOGO.md`, na linha 6 da tabela das partes. As ruínas pequenas estão em `docs/E11M_RUINS.md`.

## O que é

Uma forma que se vê de longe, uma para cada tradição. No centro há uma Âncora, duas placas e um baú. O giz ali tem **um erro só**, e um gesto do giz o conserta. Tocar a Âncora antes do conserto diz o que falta e não gasta nada. A Ampulheta é a exceção: a Âncora do meio funciona sozinha, e o que falta é o recado chegar à outra.

| Ruína | Tradição e lugar | A forma | O erro | O gesto |
|---|---|---|---|---|
| Cúpula | Construtores de limites; taiga | Tambor e meia esfera, raio 28, 40 de altura, sem uma fatia | Um símbolo fora de qualquer figura | Agachar e usar o giz nele apaga |
| Meridianos | Medidores de horizonte; deserto | Doze arcos de uma casca de raio 64, alguns quebrados | O círculo empurra rumo a Vega, e o lugar não sabe mais onde fica | Giz branco no ar: "Valores deste lugar" |
| Soma | Coletores de médias; savana | Cubos de 32, 16, 8, 4, 2 e 1, um sobre o outro, 63 de altura | O triângulo tem dois cantos marcados | Giz no traço: "Canto" |
| Torres | Compositores de correspondências; planície | Duas torres ligadas andar por andar, 40 de altura, uma quebrada | O desenho se apagou | Giz branco na Âncora abre a janela, e a placa diz a função |
| Ampulheta | Guardiões do remanescente; neve | Dois cones de 44 de altura, raio 13 | A linha entre duas Âncoras tem um buraco | Giz branco no chão risca |

- **A Ampulheta fecha a conta:** o monte ao lado tem exatamente os blocos que faltam na metade de cima. Um teste conta.
- O giz é antigo, como nas ruínas pequenas, menos o símbolo a mais da Cúpula. Ele é giz comum, ou ninguém poderia apagá-lo. O teto da Cúpula fica fechado sobre ele, por causa da chuva.

## Epifania

Cada ruína tem a sua, e ela vem de fazer funcionar. Vale na ruína ou em casa, uma vez por pessoa. Nada fica trancado: os outros caminhos continuam.

| Epifania | Vem de | Ensina |
|---|---|---|
| Dentro e fora | Contar o que está dentro de um círculo e dar o sinal | O octógono e o dodecágono no compasso |
| Um ponto com nome | Empurrar rumo a um ponto com nome | Elemento Cíclico, Rotação Y e o teorema Quarto de volta |
| Tão perto quanto se queira | A Varredura da figura | Seno, Cosseno e o teorema Passo harmônico |
| Cada um com o seu par | Empurrar a si mesmo com o Passo | O plano e o teorema do Vínculo |
| O que sai daqui chega ali | Uma Âncora que avisa outra | O plano e o teorema da Conservação |

O que cada uma ensina é uma proposta.

## Onde aparecem

- **Só em terreno novo**, em chão seco. No centro o terreno varia até 3 blocos. Na borda, de 10 a 16, conforme a ruína.
- A 10 chunks ou mais de uma aldeia. Uma tentativa em cada quadrado de 20 chunks.
- A fundação desce até 16 blocos. Além disso, a parede pode ficar no ar.
- As ruínas pequenas dão lugar a elas. Peças de outras estruturas ficam como estão, e a parede da ruína gigante para ali.
- Cada chunk faz só a sua parte, e a forma é a mesma em qualquer ordem.

- **Raridade:** em três mundos medidos (sementes 2, 3 e 4) havia 46 a 48 ruínas em 10.240 × 10.240 blocos, perto de uma a cada 2,2 km². As pequenas são umas duas vezes mais comuns. Por tipo, somando os três mundos: 52 Torres, 44 Ampulhetas, 21 Somas, 16 Cúpulas e 7 Meridianos. **Os Meridianos são os mais raros:** pedem um deserto seco e sem morros em 64 blocos de raio. Em um dos três mundos não havia nenhum nessa área.
- **Peso no servidor:** um chunk com parte de uma ruína leva 1,3 ms a mais, na média de 149 chunks. O primeiro, com o jogo ainda frio, levou até 48 ms; fora ele, até 22 ms. Procurar um lugar leva uns 4 a 5 ms por quadrado de 400 chunks, perto de 0,01 ms por chunk novo. Uma busca isolada, com o terreno ainda por calcular, chegou a 129 ms.

## Mudar por datapack

| Arquivo | O que diz |
|---|---|
| `data/mathmod/mathmod/great_ruins/<ruína>.json` | Raio, altura, espessura, quanto está de pé, blocos, baú e o que a epifania ensina |
| `worldgen/structure_set/great_ruins.json` | A raridade, o peso de cada uma e a distância das aldeias |
| `worldgen/structure/great_ruin_*.json` | Os degraus do terreno: `steepest_ground` no centro, `steepest_around` na borda |
| `tags/worldgen/biome/has_structure/great_ruin_*.json` | Os biomas |
| `loot_table/chests/great_ruin/*.json` | O que há no baú |

Os nomes das ruínas são `dome`, `meridians`, `sum`, `towers` e `hourglass`. Todos os números são **de equilíbrio**, pontos de partida.

| Campo de `great_ruins` | Valores |
|---|---|
| `enabled` | `false`: ela não aparece em terreno novo, nem nos mapas |
| `radius` | Cúpula: 16 até a altura menos 6. Meridianos: 24 a 80. Soma: só 16. Torres: 18 a 32. Ampulheta: 13 a 24 |
| `height` | 16 a 80; na Cúpula, a partir de 22. Nos Meridianos e na Soma vem do raio, e o campo é recusado. Na Ampulheta, pelo menos três raios |
| `thickness` | 1 a 4 |
| `standing` | 50 a 100, em centésimos |
| `blocks` | `wall`, `worn`, `cracked`, `accent`, `floor`: blocos inteiros, firmes, que não caem nem guardam itens. `sign`: uma placa de chão. `light`: um bloco que dá luz, para os quatro pontos em volta do giz |
| `chest` | O nome de uma tabela de itens |
| `teaches` | `grants`, lista de `kind` (`rune`, `theorem`…) e `id`; `figures`, como `8_1` |

- Um campo que falta fica com o valor do mod. Um campo desconhecido recusa o arquivo.
- **Arquivo com erro:** se havia um válido, ele continua. Se não havia, vale a regra do mod. O aviso no registro diz qual dos dois.
- **Um arquivo com outro nome** fica de fora, com aviso: as formas são só cinco.
- Uma ruína que já começou a nascer guarda a regra que tinha.
- **De segurança, no código:** alcance de 80 blocos, altura de 80, espessura de 4, 12.000 blocos por chunk (`GreatRuinShape.MOST_IN_CHUNK`) e fundação de 16 (`GreatRuinPlan.FOUNDATION`). O alcance é 80 porque uma ruína pequena olha 6 chunks em volta.

## Escolhas

- **O baú** só tem giz, ametista e o manuscrito. As Torres têm 24 de giz, porque o desenho é inteiro.
- **"Vega"** é o mesmo nome nas duas línguas, porque está gravado no desenho.
- **Os cinco manuscritos** falam a língua de cada tradição: conjuntos, ângulos, séries, funções e conservação. Os textos estão nos arquivos de `lang`.
- **Uma pessoa sozinha basta.** A Cúpula conta minério, e há três blocos de carvão no piso. Na Soma, o teorema lança tudo menos pessoas, e um suporte de armadura espera no triângulo. Na Ampulheta, a segunda Âncora ainda guarda 8 ametistas, porque o que se joga perto da primeira não chega a ela.
- **Sem mapa:** o matemágico vende só mapas das ruínas pequenas.

### Quando a mudança vale

Testado com o KubeJS em um servidor dedicado, em 26/12/2026. Só muda terreno que ainda não nasceu.

| O que muda | Quando vale |
|---|---|
| Raridade (`structure_set`) | Ao reabrir o mundo. O `/reload` não basta |
| Biomas, blocos, tamanho, baú e a regra da epifania | Com `/reload` |

Blocos, tamanho, baú e biomas foram testados nas Torres. **Não verificado:** alguém recebendo a epifania mudada, e as outras quatro ruínas.

## As nove perguntas

1. **Onde se vê primeiro:** de longe, andando em terreno novo.
2. **Que tradição, que problema:** a tabela do começo.
3. **Como quebra:** um erro só, na linguagem e não na construção.
4. **O que o lugar muda:** o bioma escolhe a tradição.
5. **O que a acorda:** uma pessoa que toca a Âncora.
6. **Quem paga:** quem conserta, com o que está no baú.
7. **O que ela diz:** as placas, a mensagem da Âncora e a epifania.
8. **O que a impede:** nada age sozinho, e nenhum desenho fere.
9. **Um modpack consegue mudar isto sem mexer no código?** Sim, pelos arquivos acima. Ficam fechados os limites de segurança, as cinco formas e o desenho do centro.

## Limites conhecidos

- **Um arquivo ruim em `worldgen/structure_set` ou `worldgen/structure` impede o servidor de abrir.** O `/reload` não avisa: o erro só aparece na próxima partida. O mundo não é alterado e volta a abrir depois da correção. É assim com todo arquivo desse tipo no jogo. Por isso quase tudo está em `great_ruins`.
- **Uma etiqueta de bioma com um nome que não existe:** o servidor abre, com aviso, e aquela ruína para de nascer até a correção e um `/reload`.
- As quatro lanternas só iluminam o centro. No resto da Cúpula, da Soma e das Torres há sombra, e monstros podem nascer ali.
- Árvores crescem depois da ruína e podem atravessar uma parede.
- Uma ruína não é protegida: qualquer pessoa pode levar os blocos.
- O baú é de quem abre primeiro.

## Classes

`ruin.GreatRuin` (as cinco e a regra do mod), `ruin.GreatRuinRule` (o arquivo), `ruin.GreatRuins` e `ruin.GreatRuinReloadListener` (a regra em vigor), `ruin.GreatRuinShape` (as formas), `ruin.GreatRuinPlan` (os blocos e o centro), `worldgen.GreatRuinStructure` e `worldgen.GreatRuinPiece`, `ritual.GreatRuinEpiphany`. Testes: `GreatRuinRuleTest`, `GreatRuinShapeTest`, `GreatRuinAssetTest`, `GreatRuinFileGameTests` e `GreatRuinGameTests`. Capturas: grupo `giants`, em terreno plano e em um mundo com terreno.
