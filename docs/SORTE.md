# Sorte

Uma magia que age só de vez em quando, e uma magia que escolhe entre duas. Aprovada por João em 31/12/2026: "E podemos adicionar a Sorte ao jogo."

## A frase

- **Uma linha reta com o símbolo *Sorte* nas duas pontas, com pontos nas duas.** As leituras a tiram do desenho antes de tudo, então o resto da magia diz o mesmo com ou sem ela.
- **Encosta em uma figura, ou em um círculo em volta da Âncora:** os pontos menores são as vezes, e os maiores são em quantas. 1 e 4 dizem *1 em 4*. Na figura vale para ela, e no círculo vale para tudo. Com uma só figura, tanto faz.
- **Cruza duas figuras:** só uma age. Os pontos de cada ponta são o peso da figura desse lado: 5 e 3 dizem 5 em 8 e 3 em 8. Três figuras pedem duas linhas.
- **Várias linhas multiplicam:** 1 em 8 duas vezes é 1 em 64. Cabem até 6.
- **Não é o *Talvez*.** Talvez é não ter resposta. A Sorte sabe a resposta e escolhe a vez.

O nome das duas quantidades vem da pessoa que desenha: são pontos no chão, e não uma porcentagem pronta.

## Quando se sorteia

- **Só ao agir, no servidor, e depois de pagar.** A Âncora, a janela, a maquete e o ensaio mostram a chance, e nunca o resultado.
- **Não vir é um resultado, e não uma recusa.** A Âncora diz que a Sorte não veio, com a chance. Um traço *e depois* não é avisado, e nenhuma epifania conta.

| Onde | Um sorteio por |
|---|---|
| Círculo tocado, gatilho, Folha dobrada, Coro, linha de viagem, selo, sol | vez |
| Cifra que age em cada alvo, magia ampliada, onda de um altar | alvo |
| Altar que guarda um estado, faixa de um caminho com estado | criatura, enquanto o estado dura |
| Empurrão mantido, e o de um caminho | segundo |
| Rede | segundo, para o desenho inteiro |

Na rede, todas as frases de um desenho veem o mesmo sorteio, e por isso uma linha pode escolher entre duas. Ele sai da semente do mundo, do lugar e da contagem de batidas.

## O preço

**O preço é o que a magia custaria na média:** a soma de cada resultado vezes a chance dele, arredondada para cima, e nunca menos de 1 ponto. Paga-se sempre, venha a Sorte ou não. Itens inteiros que uma runa consome só saem quando ela age. Marcar um vértice da Triangulação custa o preço inteiro, porque ali nada fica para a Sorte.

## O que recusa, e diz por quê

- **Rede:** depósito, contagem, julgamento, lista, Disco, liga, colher e transformar blocos, manter calor ou Ordem, e o feixe. São coisas que valem o tempo todo.
- **Proteção e cantos de uma figura grande:** a casca é contínua, e um canto é uma resposta.
- **Talismã:** o traço está no chão, e o talismã só leva a prova.
- **Desenho:** o símbolo fora das duas pontas de um traço; um traço que não encosta em nada; um que cruza três figuras; dois que escolhem entre as mesmas; mais de 6.

## Na janela do giz

- *Com que chance?*, depois da última figura: *Sempre*, ou uma de nove.
- *As duas, ou uma delas?*, entre uma figura e a seguinte: *as duas*, ou nove pares de pesos.
- Outros números se riscam à mão, e a janela os guarda. Ela acha um lugar livre para a linha, e deixa onde está a que já serve.
- Como todo símbolo, a Sorte só aparece ali para quem já a usou no chão.

## As perguntas

1. **Onde se vê primeiro:** na paleta do giz, no grupo *Pontas*, ao lado de *Refinar*.
2. **Que tradição:** proposta, os Coletores, que juntam muitos casos em um número.
3. **Como se aprende:** a lição *Sorte*, uma página do manual com seis partes, e a conta de cada figura na Âncora.
4. **O lugar:** nada muda com ele.
5. **O que acorda:** toque, redstone, gatilho, nota e batida, como sem ela.
6. **Quem paga:** os mesmos, pela média.
7. **O que diz para fora:** a frase da Âncora. O estado de uma frase de rede diz quando a Sorte não veio.
8. **O que limita:** 6 linhas, e um só sorteio por vez, qualquer que seja o número de linhas.
9. **KubeJS:** nenhuma tabela nova. O preço sai de `prices.json` vezes a chance, e as medidas, de `ranges.json`.

## Fora do exemplo

Uma plantação que cresce devagar, uma rede que alterna ferro e cobre de 3 para 5, um gatilho que ninguém decora, e uma lista em que cada criatura tem a sua vez.

## Código

`drawing/Luck` lê, desenha e conta, sem Minecraft. `CircleReading` e `NetworkReading` a levam, `ChalkFunction` a oferece, `cipher/FunctionCodec` a guarda. `CirclePrice` faz a média, e `CirclePayment.draw` é o único lugar em que um círculo sorteia uma vez; estados e empurrões mantidos guardam o que saiu (`KeptStates`, `MovedPush`, `PathRun`), e a rede usa `NetworkCenter.drawn`.
