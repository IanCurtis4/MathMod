# E9: matemagia como lógica

Adotada em 24/12/2026, com o transporte antes da lógica. Regras de origem: a E9 do `PLANO_MUNDO_MAGICO.md` e `docs/E5_CHALK_GLYPHS.md`. A rede guarda, leva, conta e fabrica itens, e quem manda nela é o giz.

## Primeira parte: ler os desenhos

`NetworkReading` lê um desenho que fala de matéria. Ele não muda nada no mundo: o que cada frase faz vem nas partes seguintes. A paleta só oferece os símbolos do que a rede já faz (`Sign.offered`).

### Quem lê o quê

- Um desenho com um símbolo de rede é da rede, mesmo quando não dá para ler. `CircleReading` continua com todos os outros, e as regras dele não mudam.
- Uma medida de criaturas não aceita o Recado: uma prova vira marca ou sinal.

### Símbolos

| Pergunta | Símbolos |
|---|---|
| O quê | Matéria, Tudo, Líquido, Faísca, Resto |
| Onde | Aqui, Rede |
| Medida | Cheio, Trabalhando |
| Vira | Recado |

**Matéria** guarda qual é o item, ou o grupo dele, com `#` na frente.

### Frases

Começam no canto de dois anéis, que diz o quê, e seguem o relógio.

| Figura | Perguntas, em ordem |
|---|---|
| Linha | o quê, para onde |
| Triângulo | o quê, para onde, quantos |
| Quadrado | o quê, onde, quantos, de quanto em quanto tempo |
| Pentágono | o quê, qual medida, onde, até quantos, vezes quanto |
| Hexágono | o que sai, quantos por vez, onde, do quê, quantos de cada, até ter quantos |

- **Canto vazio:** Rede para a linha, o triângulo e o pentágono, e Aqui para o quadrado e o hexágono. Uma quantidade vale 4 pontos. No hexágono, "do quê" vazio é a receita que o jogo conhece.
- **Quantidades:** só os pontos são oitavos de pilha. Quantos são pilhas. Cheio são oitavos do que cabe no lugar.
- **Depósito:** o quadrado de Tudo é o lugar que a rede guarda. Ele não tem número nem prazo.
- **Trabalhando** só mede Tudo, e só Aqui.
- **Um valor no lugar de uma quantidade:** um Sinete, ou um pentágono menor, nos cantos "quantos", "quantos por vez" e "até ter quantos".
- **Hexágono com dois itens:** eles ficam em cantos opostos, e a leitura poderia começar em qualquer um. O símbolo Aqui, dois cantos depois do que sai, resolve. Sem ele, o desenho é recusado.
- **Juntar:** até 3 frases. Pentágonos dividem o símbolo do meio, então só se juntam a outros pentágonos.
- **Figuras vazias** não dizem nada, porque matéria não tem direção para girar.

### Sinete

Uma estrela com um símbolo no meio é um nome. Dois iguais são o mesmo valor. Contam a estrela e o símbolo, e não o tamanho, o giro nem os pontos.

### Juízo

Até três círculos fora do meio, sem nenhuma linha reta além das estrelas dos sinetes. Cada círculo é uma condição. O lugar do resultado diz a operação.

- **O resultado** é um Sinal, um Recado ou um Sinete.
- **Valor:** de 0 a 8. Dentro de um círculo conta o valor dele, e fora conta o que falta para 8. Vale o menor. O mesmo resultado em vários lugares vale o maior.
- **De onde vem o valor de um círculo**, pelo que está no centro dele: nada é o fio que encosta nele; um Sinete é o valor com aquele nome; uma matéria é o que a rede tem dela.
- **Pontos em volta da matéria** são pilhas, e a meta é essa. Sem pontos, basta uma unidade.
- **Arredondamento:** para baixo. O valor só chega a 8 com a meta cumprida, então o que falta nunca some.
- **Fora de todos os círculos**, o resultado precisa estar dentro de um círculo em volta da Âncora, que diz onde o desenho acaba.
- **Em cima da linha**, a menos de um quarto de bloco, não vale: ninguém saberia o lado.
- **Onde pôr:** em um Juízo, um símbolo pode ficar em qualquer ponto do desenho, mesmo sem giz.
- **Memória:** um Recado que volta para um dos círculos traz o valor da batida anterior.

### Classes

`Errand` (a frase), `Judgement` (os círculos e a conta), `Seal` (o nome) e `NetworkReading` (a leitura e os motivos de recusa). São Java puro, sem o jogo. Testes: `NetworkReadingTest`.

## Segunda parte: levar itens

### O Centro

- **Forma:** a do Altar de Correspondência (`structures/network.json`), com quatro pedestais iguais, de qualquer Tier. A Âncora não tem teorema, e o quadrado dela diz Tudo e Rede.
- **Tocar** acende ou apaga. Um gatilho de giz só acende. Acender é grátis.
- **Apaga sozinho** quando a estrutura, as testemunhas ou o desenho mudam. O que já foi pago fica.
- **Área:** 4 blocos por bloco do círculo de fora, vezes `range_scale`, até 64. Sem círculo, 32.
- **Mais de um Centro:** cada Folha e cada desenho é do Centro aceso mais perto que o alcança.

### O depósito

Os inventários que encostam na Âncora do Centro, e os que têm uma Folha com a cópia do quadrado dele. São no máximo 128, os mais próximos primeiro. As duas metades de um baú grande são um só.

### As frases

Só trabalham na área de um Centro aceso. O Centro faz todas elas uma vez por segundo, espalhadas nos 20 ticks, e no máximo 64.

| Figura | O que faz |
|---|---|
| Linha | leva até 64 itens por segundo |
| Triângulo | leva a quantidade escrita por segundo, até 64 |
| Quadrado | completa até a quantidade escrita e nunca tira o que sobra. Os pontos do último canto são os segundos entre duas conferências |

- **Aqui:** em uma Âncora, todo inventário que encosta nela. Em uma Folha, só a face em que está colada.
- **Destino:** é perguntado antes de o item sair, então nada fica no caminho. Um lugar cheio espera.
- **Primeiro** completa as pilhas que já existem.
- **Ainda não trabalham:** o pentágono, o hexágono, o Juízo, os Sinetes, e as frases de Líquido, Faísca e Resto. A Âncora diz isso.

### A Folha ritual

- Copia uma frase de uma Âncora, e pode copiar de novo por cima.
- Escrita, ela se cola antes de o bloco abrir a tela dele. Agachado, o uso é do bloco.
- Cai quando o bloco dela some, e guarda a cópia.
- Receita: 2 papéis, 1 giz e 1 fragmento de ametista dão 2 Folhas.

### O preço

1 Resto leva 512 itens dos desenhos no chão, ou 256 das Folhas (`network_items_per_unit` em `remainder.json`). Sai de uma Cisterna a até 4 blocos do Centro. Quem acende no modo criativo não paga.

### Classes

`NetworkCenter` (o que a Âncora lembra, a batida e o pagamento), `NetworkCenters` (os Centros acesos), `ErrandPost` (uma frase no mundo), `ItemPlace`, `ItemStore`, `Carrier` (o movimento), `ErrandReport` e `NetworkWords` (o que se diz ao jogador), `RitualSheetBlock` e `RitualSheetItem`. Testes: `NetworkGameTests`.
