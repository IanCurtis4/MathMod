# Plotter e a epifania Escala

Três fileiras de barras e uma Âncora erguem o que uma Planta mostra (`docs/PLANTA.md`), com blocos de um depósito. Ele poupa as mãos, e não a cabeça: a forma, o lugar, os limites, os símbolos e a ativação continuam da pessoa.

## Escala

A mesma forma que funcionou em dois tamanhos ensina **Escala**: a forma é uma coisa, o tamanho e a matéria são outras.

- Usa as experiências que já existem (`experiences/scale.json`): muda `size`, vê-se `blocks`.
- Vale para uma peça no ar e para um arco em pé, quando a obra funciona pela mão de alguém. Uma máquina ou um ensaio não contam.
- Forma igual é a que tem cada medida multiplicada pelo mesmo número (`structure.Likeness`). Girar, mudar a altura sobre a Âncora, trocar os blocos ou a magia não muda a forma.

## As fileiras

- Uma Âncora **vazia**, com três fileiras de *Barras de giz* encostadas nela: uma para leste ou oeste, uma para norte ou sul, e uma para cima. Cada uma tem de 3 a 64 barras.
- Uma quarta fileira, giz, uma inscrição ou um arco nessa Âncora fazem dela outra coisa.
- O comprimento é até onde ele ergue naquela direção. A obra fica a 2 blocos ou mais das fileiras do chão.

As barras dessas fileiras não são lidas como peça no ar nem como caminho (`Plotter.isRow`), nem pela Âncora da obra, nem por outra.

## A obra

1. Outra Âncora, dentro das fileiras, recebe a guia da Planta, como sempre.
2. A mesma Planta, usada na Âncora do Plotter, faz ele ler a forma e o lugar. A Folha fica na mão. Girou ou aumentou a guia: use a Planta nele de novo.
3. Essa leitura já é o **ensaio**, de graça: os lugares brilham, e a conversa diz as fileiras, o que falta pôr, o que há no depósito e o preço. Agachar e tocar repete.
4. Um toque começa. Outro para.

Recusa antes de começar: falta a obra, barra curta (qual, quantas tem e quantas pede), lado errado, a guia da Âncora mudou, a obra já está de pé, falta o pagamento, falta o primeiro bloco no depósito, ou o servidor não deixa.

## Como ele ergue

- De baixo para cima, até 16 blocos por segundo (`plotter.blocks_per_second`), 1 ametista ou 4 de Resto a cada 64 (`plotter.*` em `prices.json`).
- Os blocos saem de um baú encostado na Âncora dele. Sem nenhum, do depósito da rede que a alcança. Cada um sai no momento em que é posto.
- Barra é *Barra de giz*. Nó é o primeiro que servir no depósito, de giz ou gema. Arco é o primeiro bloco inteiro e firme.
- Põe como o Torno, com as mesmas funções dele: em nome de quem começou, com os eventos de proteção, sem carregar terreno.
- **Espera e diz o motivo:** falta bloco, falta pagamento, há outra coisa no lugar, há alguém no caminho, está longe. Tenta de novo a cada 5 segundos. Se quem começou sai do jogo ou da dimensão, espera calado.
- Só preenche o vazio. Nunca quebra nem troca. Mato baixo, neve fina e o que mais a mão de um jogador cobriria contam como vazio, como no Torno.
- O que foi pago e não usado fica na Âncora, também depois de parar e de fechar o mundo.

De uma **figura grande** ele ergue o arco. Os lados e os círculos no chão são giz e ficam para a mão: ele avisa no ensaio e no fim.

Ele não escreve símbolos, não usa o prumo, não passa giz e não acende.

## A opção do servidor

`helpers.helpersWork`, em `mathmod-server.toml`, vale para todos os facilitadores (`knowledge.Helpers`):

| Valor | O que faz |
| --- | --- |
| `EARNED` (padrão) | Conquistado: só para quem tem a epifania que o facilitador pede. O Plotter pede Escala |
| `NEVER` | Nunca: para ninguém. Guia e Planta continuam, com blocos postos à mão |
| `FREE` | Livre: para todos, desde o começo |

Mudar a opção não apaga o que alguém aprendeu. O servidor confere ao começar e enquanto ele ergue.

`rituals/plotter.json` desliga só o Plotter.

Quem termina uma obra com ele ganha a *Mão do construtor*: `docs/MAO.md`.

Classes: `ritual.Plotter`, `structure.AxisRows`, `structure.Likeness`, `acquisition.HelperRule` e `knowledge.Helpers`. Testes: `LikenessTest` e `PlotterGameTests`. Capturas: grupo `plotter`.

## Escolhas nossas

- **A obra tem a própria Âncora,** entre as fileiras. Com a obra na Âncora do Plotter, a fileira de cima atravessaria a peça.
- **A Planta não fica guardada nele.** Ele copia a forma, e por isso não há Folha para perder nem duplicar.
- **Figura grande: só o arco,** porque o giz dos lados e dos círculos não cabe de forma simples.
- O baú encostado vence o depósito da rede; os dois não se somam.
- Em criativo, ergue sem depósito e sem preço, com nós e barras de giz, e pedra no arco.
- Redstone e rede não o começam, porque os blocos são postos em nome de uma pessoa. Uma rede que manda parar o para.
- O nome *Plotter*, provisório.

## As perguntas

1. **Onde se vê primeiro:** na lei da epifania Escala, na lição *Plotter* e no manual.
2. **Que tradição:** proposta, os Construtores.
3. **Quando quebra:** sem uma fileira ou uma das duas Âncoras, ele para e diz. O que subiu fica.
4. **O lugar:** só o que está carregado, e só onde quem começou poderia construir.
5. **O que acorda, quem paga:** a mão. Oferendas ou Cisterna perto da Âncora dele.
6. **O que diz para fora:** a Âncora brilha enquanto ergue, e o comparador distingue erguer de esperar.
7. **O que limita:** as barras, 16 blocos por segundo, e os limites de cada obra.
8. **Explicado no jogo, número legível, peça que serve a outro ritual:** o ensaio diz cada conta, as barras são as das peças, e Escala vale para toda obra.
9. **KubeJS:** `prices.json`, `ranges.json`, `rituals/plotter.json`, `experiences/scale.json` e a opção do servidor.
