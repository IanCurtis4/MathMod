# Curvas com o barbante (01/01/2027)

Uma curva é um traço de verdade, guardado pela regra que a faz, e não por pedaços retos. Lados retos continuam a ser lidos como lados retos.

## Parte 1: a elipse

**O barbante** é um instrumento novo, e não se gasta. São três usos no chão:

1. um prego;
2. o outro prego;
3. um ponto por onde o giz passa. Ele diz o tamanho do barbante.

- **A regra:** do giz aos dois pregos, a soma é sempre o barbante inteiro.
- **Os pregos** são pontos do desenho, como o centro do compasso. Usar de novo no primeiro prego levanta o instrumento.
- **Cor, guia e preço** são os do compasso: giz colorido na outra mão, agachar para uma guia, e 1 giz a cada 8 blocos.
- **Cruzamentos** da curva com qualquer traço viram pontos.

### Até onde

Uma curva em volta da Âncora vale onde um círculo vale. Em cada direção, a magia vai até ela. A curva de fora diz o fim, e a de dentro, o começo. Círculos e curvas podem se misturar.

- Para cima e para baixo, o alcance é o mesmo da direção no chão. Com um círculo, isso daria a esfera de sempre.
- **Só serve a curva que cada reta da Âncora cruza uma vez.** As outras são só caminho. A regra está em um lugar só: `CurveTrace.angles()`.
- Um círculo fora do meio e um polígono continuam sem dizer até onde, como antes.

### Por onde

A *Corda* aceita uma curva, em qualquer lugar do desenho. Com *Vão* e *Refinar*, cada um segue a curva a partir do ponto dela mais perto de si.

- Cada um mira 1 bloco adiante na curva (`Chord.AHEAD`), e por isso volta a ela quando sai.
- Se a curva do caminho é também a borda, a magia vai 1 bloco além dela (`Outline.BESIDE`). Sem isso, quem andasse nela sairia do alcance no primeiro desvio.

### O que ainda não sabe de curvas

- **A janela do giz e as Cifras** não abrem um desenho que depende de uma curva. Elas só guardam tamanhos, e a curva se perderia.
- **A rede de itens, a fatia de uma Matriz e o julgamento** leem só círculos.

## Parte 2: a parábola e a hipérbole

O mesmo barbante faz as duas. Nada se escolhe em uma lista: muda onde ele está preso.

- **Parábola:** um prego, uma linha reta no lugar do segundo prego, e até onde ir. Cada lugar dela está tão longe do prego quanto da linha.
- **Hipérbole:** a régua na outra mão, dois pregos e um ponto por onde o giz passa. Vale a diferença entre os dois caminhos. O lado traçado é o do prego mais perto do ponto.
- **Até onde ir:** as duas vão até o ponto escolhido, e o mesmo tanto do outro lado. Um ponto bem em frente ao prego não diz isso, e a curva vai até o fim do desenho.
- **A linha reta** se escolhe longe de um ponto do desenho, porque um ponto seria o segundo prego. Ela acende quando a mira está nela.
- **Cor:** a régua ocupa a mão do giz colorido, e por isso a hipérbole sai branca.
- **Curvas abertas** nunca dizem até onde. Servem de caminho, e quem chega ao fim para ali.

A lição *Parábola* acha cinco lugares com anéis e linhas, à mesma distância da Âncora e da parede, e só depois passa o barbante por eles.

## As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na receita do barbante, que abre com o primeiro giz, nas lições *Elipse* e *Andar na curva*, e em três páginas do manual |
| 2. Tradição, e para quê | Medidores de horizonte. Cercar um lugar comprido sem gastar alcance nos lados, e fazer uma pista que volta ao começo |
| 3. Como quebra | Como qualquer traço: apagado, lavado pela chuva ou sem chão |
| 4. O que o lugar muda | Nada além do que muda em um círculo |
| 5. O que a acorda | O mesmo de um círculo: mão, passo, redstone, rede ou outra magia |
| 6. Quem paga sem ninguém | A oferta no chão ou a Cisterna |
| 7. O que diz para fora | A Âncora diz a curva, e se ela é só caminho. O comparador e a tela do ritual seguem iguais |
| 8. O que a limita | 8 blocos da Âncora, 48 traços, e os limites de alcance e de empurrão que já existem |
| 9. O que se edita por KubeJS ou datapack | A receita, o preço da runa `curve_region`, e os alcances em `ranges.json`. A leitura da curva fica fechada |
