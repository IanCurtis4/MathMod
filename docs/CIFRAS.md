# Cifras (27/12/2026)

É a parte 4 da proposta das Cifras. Uma **Cifra** é um símbolo que vale por um círculo inteiro. Este documento cobre o primeiro pacote: **criar e escrever**. O segundo é o de encaixar.

O nome *Cifra* é provisório.

## Criar

1. O círculo de uma Âncora precisa ter **funcionado uma vez** como está. A Âncora lembra disso e esquece quando o desenho muda. O servidor confere.
2. Giz branco na Âncora, botão *Cifras*, *Guardar como Cifra*.
3. Escolher o jeito, dar um nome de até 18 letras e guardar. É grátis.

| Jeito | Aparência | Quem entende |
|---|---|---|
| **Desenhada** | 7 por 7 pixels, pintados na tela. O do meio é a Âncora | Só quem a conhece. Os outros veem o símbolo, e a Âncora não diz o que ele faz |
| **Construída** | O próprio círculo, em miniatura | Todos, como qualquer círculo |

- **Os dois jeitos são uma escolha de projeto nossa, não uma decisão da pessoa,** e se desfazem sem mexer no resto.
- **Um desenho é recusado** se tem menos de 8 pixels, se tem menos de 4 pixels de diferença de outra Cifra sua, ou se o giz já o lê como uma figura ou um círculo em volta da Âncora.
- **Ficam no Caderno de campo,** na aba *Cifras*, e continuam depois da morte. Lá se muda o nome e o desenho, ou se esquece. Esquecer pede um segundo clique.
- **O que não vira Cifra:** redes, listas, Rol, Câmara, figuras grandes, teoremas inscritos e círculos que a janela do giz não consegue riscar de novo.
- **O bônus da mão não entra na Cifra.** Ele é do lugar em que se desenha.

## Escrever

| Tamanho | Onde | Preço |
|---|---|---|
| Pequena | Em cima da Âncora | 1 giz |
| Grande, desenhada | No chão, 7 por 7 blocos em volta da Âncora, com o norte no alto | 1 giz por pixel. O do meio é a Âncora e não custa |
| Grande, construída | É o próprio círculo no chão, no tamanho em que foi guardado | O giz do círculo |

- **Pela janela:** o botão *Cifras* mostra as que a pessoa conhece, com *Pequena* e *Grande*. Tudo ou nada.
- **À mão:** a grande também se risca bloco a bloco, com giz branco. Quando os traços ficam iguais a uma Cifra de quem risca, a Âncora a lê, e os traços viram pixels cheios. A força ou o tempo ganha o bônus da mão, que já existia.
- **Se faltar pouco** (1 a 3 pixels), o giz diz qual está errado, só para quem conhece a Cifra. Para os outros, são só traços.
- **A Âncora precisa estar livre:** sem desenho, teorema, figura grande nem outra Cifra. Com uma Cifra nela, os outros instrumentos recusam e dizem como apagar.
- **Apagar:** agachado, giz na Âncora apaga a Cifra toda. Agachado em um pixel, só ele. Quebrar a Âncora leva os pixels junto.

## O que ela faz

- **O mesmo que o círculo,** pelo mesmo preço, com os mesmos gatilhos: mão, passo, redstone, rede ou outra magia. Um traço de gatilho pode encostar em qualquer pixel da grande.
- **Um pixel apagado para a magia.** Ela não cobra nada, diz qual falta e brilha no lugar. Um giz ali conserta.
- **A Âncora guarda a cópia de quem a riscou.** Mudar ou esquecer a sua não muda as que já estão no mundo.
- **O segredo é do servidor.** O jogo dos outros só recebe os pixels: nem o nome, nem o autor, nem o conteúdo. Quem não a conhece também não a vê por dentro na tela do ritual, no Acervo nem no ensaio. O efeito e o preço, claro, qualquer um que a toque vê.
- **Reconhecer pelas proporções:** quem toca, agachado e de mão vazia, em um círculo igual a uma Cifra construída sua, em qualquer tamanho, lê *Este círculo é a sua Cifra*. É só o nome. O círculo continua fazendo o que o giz diz, e nenhum círculo que já existe muda. Também é escolha nossa.
- **Rumo a um ponto** só funciona onde o lugar conhece um ponto com aquele nome, como em um círculo.

## Como se guarda

Uma Cifra guarda `version`, `id`, `name`, `author`, `look`, `gaps` e `function`.

- `function` é uma árvore com um `type` em cada nó. Cada pergunta (*quem*, *para onde*, *quanto*) guarda a própria resposta, e não só o resultado pronto. Assim, uma resposta pode virar outra coisa depois: um Vão, um valor ou *Eu mesma*.
- `gaps` é a lista dos Vãos, cada um com nome e tipo. O tipo é uma árvore (`RuneTypeExpression`), que já aceita uma função. Neste pacote a lista está sempre vazia.
- **O que esta versão não conhece fica como está.** Uma Cifra de uma versão mais nova continua no Caderno e na Âncora, sem agir, e diz por quê.

## O que se edita

`data/mathmod/mathmod/ciphers.json`:

| Campo | Valor inicial | O que é |
|---|---|---|
| `fewest_pixels` | 8 | O mínimo de pixels de um desenho, com o do meio |
| `least_difference` | 4 | A diferença mínima entre duas Cifras da mesma pessoa |
| `most_known` | 64 | Quantas uma pessoa conhece. O teto do servidor é 128 |
| `chalk_per_pixel` | 1 | O giz de cada pixel da grande |
| `chalk_small` | 1 | O giz da pequena |

Um arquivo com erro é recusado com aviso, e os últimos valores válidos continuam. O servidor conta os valores ao cliente. São pontos de partida, até alguém jogar.

## As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | No botão *Cifras* da janela do giz. Depois, no quintal de quem riscou uma: um símbolo que o visitante não sabe ler |
| 2. Tradição, e para quê | Todas. Guardar uma magia que deu certo e levá-la para outro lugar sem refazer a figura |
| 3. Como quebra | Um pixel apagado. A Âncora diz qual |
| 4. O que o lugar muda | O chão firme decide se a grande cabe. A chuva lava a pequena e os pixels, como lava o giz |
| 5. O que a acorda | O mesmo de um círculo: mão, passo, redstone, rede ou outra magia |
| 6. Quem paga sem ninguém | O mesmo de um círculo: a oferta no chão ou a Cisterna. Riscar pede uma pessoa com giz |
| 7. O que diz para fora | O comparador, e a tela do ritual para quem a conhece |
| 8. O que a limita | Três etapas por círculo, 64 Cifras por pessoa, 7 por 7 blocos e o que está carregado |
| 9. O que se edita por KubeJS ou datapack | `ciphers.json`, acima |

## O que ficou de fora

- Vãos, Cifra em um canto, Cifra dentro de Cifra, em listas e no talismã: são o segundo pacote.
- *Talvez*, *Eu mesma* e ensinar por uma Folha: partes 5 em diante.
- Uma rede de itens como Cifra.

## Classes

- `cipher/`: `Cipher`, `CipherPixels`, `CipherBook`, `CipherLimits`, `KeptCipher`, `WrittenCipher` e `FunctionCodec`, sem Minecraft; `CipherFloor`, `CipherLook` e `CipherReloadListener`, com ele.
- `item/CipherScribe`: o servidor confere, guarda, escreve e apaga.
- `block/CipherPixelBlock`: um pixel no chão.
- `client/screen/`: `CiphersScreen`, `KeepCipherScreen`, `CipherRow` e `CipherIcons`.
- Testes: `CipherTest` (formato e regras do desenho) e `CipherGameTests` (no jogo). Capturas: grupo `ciphers`.
