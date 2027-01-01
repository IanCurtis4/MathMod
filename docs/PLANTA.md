# Planta: a forma de uma obra em uma Folha

Um agilizador, aprovado por João em 01/01/2027. *Planta* é nome provisório. Quem já ergueu uma obra de magia não precisa contar tudo de novo para erguer a mesma em outro lugar.

João decidiu que ela só copia obras de magia: "Só magia. Acho que ficaria muita "várzea" caso pudéssemos copiar qualquer coisa."

## Como se usa

1. Faça a obra funcionar uma vez.
2. Use uma Folha ritual em branco em uma parte dela: uma barra ou um nó da peça no ar, ou um bloco do arco em pé. A Folha vira uma Planta.
3. Use a Planta em outra Âncora. A guia aparece. Use de novo ali, e ela gira um quarto de volta.
4. Agache e use para o próximo tamanho. Use no ar para recolher a guia.
5. Ponha os blocos à mão. Depois, o prumo ou o giz branco, como sempre.

## O que ela guarda

- **Peça no ar:** o lugar dos nós e quais se ligam. As fileiras de barras são contadas de novo em cada volta e tamanho, pela conta do leitor (`solid.Node.between`), e o leitor confere que a peça é a mesma.
- **Arco em pé:** o contorno e o movimento dele. Com uma figura grande no chão, também a forma e o tamanho dela, sem o giz.
- **Nada mais:** nem blocos, nem itens, nem conteúdo, nem símbolos, nem o que há em cada canto. A dica da Folha e o manual dizem isso.

Não há lista de formas. Uma que a pessoa inventou é guardada do mesmo jeito. Uma casa não tem Âncora com peça nem arco, e por isso não há o que guardar.

## Quem pode guardar

Duas condições, conferidas no servidor:

- a obra funcionou **na forma que tem agora**. A Âncora lembra (`piece_worked`, `arc_worked`) e esquece quando a forma muda ou se desfaz. Mudar um símbolo não a faz esquecer;
- a pessoa já fez funcionar uma obra que **faz o mesmo**: passagem, levar, baixio, mundo, coro, reescrita, Câmara, Proteção, Nexus, cada broca, cadinho. O tipo vem do que a obra faz, e nunca do desenho (`item.WorkKinds`).

Um ensaio não conta, nem uma máquina. Quem recebe uma Planta pode usá-la sem nenhuma das duas.

## A guia

- **Peça:** quem leva a Planta vê caixas: marfim é lugar de nó, dourado é de barra, vermelho está ocupado. Com barras ou nós na mão, ela continua, se a Planta estiver na mochila. A linha diz quantos faltam.
- **Arco e figura:** a guia é a mesma que o compasso deixa na Âncora, de graça. As recusas também são as dele: um arco de pé, lados já em giz, uma Âncora em uso. O arco de uma Câmara pede o desenho dela no chão antes.
- **Maior:** 2, 3 ou 4 vezes. Valem os limites de cada obra (24 blocos para o lado e 48 de altura em uma peça, 8 de raio e 16 de altura em um arco, 24 do meio ao canto em uma figura), e a Planta diz qual deles passou. Um mastro de broca só tem um tamanho.

Um Plotter ergue o que ela mostra: `docs/PLOTTER.md`. Uma Mão do construtor preenche a guia, trecho por trecho: `docs/MAO.md`.

Classes: `structure.Blueprint` (a forma), `item.BlueprintSheets` (os gestos), `item.BlueprintGuide` (como ela se mostra), `item.BlueprintPlace` (o que falta), `item.WorkKinds` (quem já fez o quê) e `client.BlueprintView`. Testes: `BlueprintTest` e `BlueprintGameTests`. Capturas: grupo `plans`.

## Escolhas nossas

- **O gesto é na obra, e não na Âncora dela.** Na Âncora, uma Folha em branco já dobra a magia, copia a Cifra e reescreve pelo hexágono. Em uma parte da peça ela só dava um aviso, e em um arco abria a janela da Folha.
- Uma passagem aberta sozinha, à espera do outro lado, conta como obra que funcionou. Sem isso ninguém faria a segunda pela Planta.
- Obras que já existiam precisam de mais um toque, porque os mundos antigos não lembram quem as fez.
- Só tamanhos inteiros. Com figura grande, a figura e o arco crescem juntos.
- A guia de uma peça é salva com a Folha, porque uma peça grande leva mais de uma sessão.
- Uma peça que trabalha sozinha e nunca é tocada, como a que faz matéria, só pode ser guardada se a mesma forma já tiver agido de outro jeito.
- Uma Planta gasta uma Folha, e é usada quantas vezes se quiser.

## As perguntas

1. **Onde se vê primeiro:** na dica da Folha em branco, na lição da passagem e no manual, *Plantas*.
2. **Que tradição:** proposta, os Construtores.
3. **Quando quebra:** sem a Âncora, a guia some. Uma obra que se desfez precisa funcionar de novo para ser guardada.
4. **O lugar:** só o que já está carregado. Uma guia que passaria do alto do mundo é recusada.
5. **O que acorda, quem paga:** a mão, e o preço é a Folha.
6. **O que diz para fora:** a guia de uma peça só quem leva a Planta vê. A de um arco todos veem, como a do compasso.
7. **O que limita:** os limites de cada obra e `instruments.blueprint_times`.
8. **Explicado no jogo, número legível, peça que serve a outro ritual:** a lista de materiais está na dica, e a Planta serve a toda peça e a todo arco.
9. **KubeJS:** `instruments.blueprint_times`, em `ranges.json`.
