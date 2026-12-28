# Matéria, energia e tempo ("E15")

Uma parte por seção. A proposta é `entrega/propostas/E15-materia-energia-e-tempo.md`.

## Parte 1: a Folha dobrada

Uma Folha ritual em branco, usada na Âncora de uma magia pronta, guarda essa magia para ser lançada uma vez, em qualquer lugar.

### Dobrar

- O lugar confere tudo o que conferiria para agir, e não age. Ele paga `rituals.folded_times` vezes o preço do ritual. Uma recusa não gasta nada.
- Em uma Âncora com Cifra, o uso comum **copia** a Cifra, como antes. Agachado, **dobra**. Só dobra quem conhece a Cifra.
- A conta usa os valores do lugar no momento de dobrar. O bônus da mão livre fica no chão, como em qualquer cópia.

| O que se dobra | O que a Folha faz | Preço antes de multiplicar |
| --- | --- | --- |
| Círculo comum | O mesmo efeito, com quem lança no centro | o do círculo |
| Altar de Correspondência | Dá o estado, pelo tempo escrito, a quem estiver a até `folded.altar_reach` blocos | acender uma vez |
| Coro Harmônico | A onda, com a força do acorde de quando foi dobrada | o do círculo |
| Triangulação, com o triângulo fechado | Volta ao canto onde foi dobrada, até onde a linha alcança. O canto precisa estar de pé, na mesma dimensão | uma viagem |
| Gnômon, com as duas horas medidas | A viagem longa, para onde se olha. A Folha só se gasta na chegada | uma viagem |
| Torno, até `folded.solid_blocks` blocos | Ergue a peça inteira no bloco olhado, com blocos do inventário. É tudo ou nada, e só preenche o vazio | os pagamentos da peça |

### O que não se dobra

- O que trabalha sempre no mesmo lugar: rede, figuras grandes, Rol, Câmaras e um teorema inscrito.
- O que fala do lugar: contas, sinais, recados e pontos com nome.
- Selar blocos, e levar blocos selados.
- Um ritual incompleto, ou desligado pelo servidor.

### Lançar

- A Folha se gasta só quando a magia acontece. No criativo, não se gasta.
- O descanso é o do talismã, e os dois o dividem.
- Valem as constantes da dimensão de quem lança. Um ritual ou uma runa que o servidor desligou depois é recusado, e a Folha fica.
- Em uma Âncora, uma Folha dobrada não se abre, para ninguém gastá-la por engano.
- Uma Folha de uma versão mais nova fica como está, com um aviso.

### Escolhas nossas

A pessoa pode mudar qualquer uma: agachar para dobrar uma Cifra; a venda pelo matemágico, por 3 esmeraldas, de Cifras já dobradas; o alcance do altar contado de quem lança; e o preço em dobro, que veio da proposta.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Nas trocas do matemágico aprendiz, ao lado da Cifra que ele ensina. Também na lição *Dobrar uma magia* e no manual |
| 2. Tradição, e para quê | Coletores: levar o trabalho junto. É só um ponto de vista, e não tranca nada |
| 3. Como quebra | A que volta a um canto deixa de funcionar quando o canto cai. Nenhuma ruína ensina isto ainda |
| 4. O que o lugar muda | Onde se dobra: a força do Coro, o canto, o molde. Onde se lança: o alcance da dimensão, e o sol, para a viagem longa |
| 5. O que a acorda | Só a mão |
| 6. Quem paga sem ninguém | Já foi paga ao dobrar |
| 7. O que diz para fora | O ícone de carta, a dica com tudo o que ela faz, e o motivo de cada recusa |
| 8. O que a limita | Um uso, o preço maior, o descanso, e as mesmas permissões de quem lança com a mão |
| 9. O que se edita | `rituals.folded_times`, `folded.altar_reach`, `folded.solid_blocks` e `sold_folded` em cada Cifra do mundo |

### O que ficou de fora

- Mais de um uso por Folha. É uma melhoria para depois.
- Uma ruína que ensine a dobrar.

### Classes

- `fold/`: `FoldedMagic` (o que a Folha guarda, no formato das Cifras), `Folding` (dobrar e lançar), `FoldedWords` (a dica).
- `drawing/Foldable` (o que fala do lugar), `ritual/FoldedSolid` (a peça), `ritual/FoldedTrips` (a viagem que espera), e um método em cada ritual.
- Testes: `FoldedMagicGameTests`, e um em cada teste de Triangulação, Gnômon, Torno, Cifras e matemágico. Capturas: grupo `folded`.
