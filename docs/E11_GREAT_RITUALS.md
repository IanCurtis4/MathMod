# E11: os grandes rituais

Adotada em 24/12/2026, com a Proteção primeiro. Regras de origem: a E11 do `PLANO_MUNDO_MAGICO.md`. Uma figura no chão diz o que a magia faz, e cada canto dela é um desenho inteiro. Um perfil de giz em pé vai dizer onde ela vale (E11.2).

## Primeira parte: a figura grande

### Regras

- **O meio** é uma Âncora sem teorema e sem giz. Enquanto tem uma figura grande, ela recusa desenho pequeno e teorema.
- **O tamanho** é a distância até a Âncora do primeiro canto: de 12 a 24 blocos, em linha reta, na mesma altura. Os outros cantos seguem os ponteiros do relógio. O bloco de cada canto é o mais perto do lugar exato.
- **A figura** é uma que o jogador já aprendeu, escolhida no compasso. Compasso na Âncora do meio e depois na do canto: nasce uma guia dourada, de graça. Enquanto a mira está na segunda Âncora, a figura aparece antes de ser feita. Caixas douradas marcam os cantos sem Âncora, até a figura fechar. Depois, só para quem tem giz ou um instrumento na mão, porque um canto pode ficar vazio.
- **Os lados** se traçam um a um, com a régua de canto a canto (com ou sem Âncora no canto) ou com giz na guia. Só giz branco, 1 a cada 8 blocos, como em qualquer traço. Agachado, o giz devolve um lado à guia. Sem nenhum lado em giz, apaga a figura.
- **O chão** tem que ser firme em todo o lado, fora os blocos das Âncoras. Onde falta, um brilho mostra o lugar. Se o chão cai depois, só aquele lado volta a ser guia. A chuva não lava estes lados, porque ninguém cobre uma figura deste tamanho.
- **O canto é de quem desenha nele.** Os lados param meio bloco antes do giz que há em volta da Âncora do canto.

### O que a figura diz

`GreatReading` não olha como os desenhos dos cantos são feitos, só o que cada um entrega (`Gives`).

| Figura | Verbo | Perguntas, no sentido do relógio |
|---|---|---|
| Quadrado | Proteção | quem (pessoas), qual estado (uma ação), em que nível (um valor), por quanto tempo (Resto) |

- As perguntas giram até combinar com o que já está nos cantos. Quem pesa mais que as outras juntas. Sem nada nos cantos, a primeira pergunta fica no canto do compasso.
- **Canto vazio** é um lugar sem Âncora ou uma Âncora sem giz. Vale o de costume, e só *quem* não pode faltar.
- **Canto errado** entrega outra coisa, ou tem giz que não diz nada. A Âncora do meio diz o que pediu e o que recebeu.
- **O Resto** vem de uma Cisterna no próprio canto, sem Âncora.
- **Um nível só.** Uma figura grande no canto de outra é recusada, e nem chega a ser lida.
- As outras figuras ainda não têm verbo. O triângulo é das brocas (E11.6 e E11.7).

Com tudo certo, o toque responde que falta o perfil em pé. Quem entrega pessoas é o Rol, da E11.3.

### Na tela

- A mesma tela dos rituais, com a figura toda na maquete. O símbolo de cada desenho flutua sobre o canto. Dourado: falta. Vermelho: não serve.
- A fórmula mostra as quatro perguntas. Um canto não se muda pela tela: a ligação embaixo dele entra no desenho que está lá, e a seta volta. De dentro de um canto, há o caminho para a figura grande.
- *Como função*: `cada (proteger estado nível tempo) quem`, com o nome de cada desenho entre parênteses.
- O Acervo lista a figura grande com a etiqueta própria.
- Com mais de 2000 blocos, a maquete vai inteira para a placa de vídeo (`WorldMesh`), em vez de bloco a bloco.

### Classes

`great`: `GreatFigure` (a geometria), `GreatVerb` e `GreatReading` (o que diz), sem Minecraft; `GreatFigures` (o mundo) e `GreatWords` (as frases). `item.GreatDrawing` (compasso, régua e giz), `client.GreatFloor` (o chão), `RitualScene.Great` (a tela). Um verbo novo é um valor de `GreatVerb` e os seus textos `great.mathmod.*`, `figure.great.*` e `code.great.*`. Testes: `GreatFigureTest`, `GreatReadingTest`, `DrawnPixelsTest`, `GreatFigureGameTests` e o grupo `great` da verificação visual.
