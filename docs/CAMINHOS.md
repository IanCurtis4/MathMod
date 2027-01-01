# Magias que seguem caminhos

Um círculo age também ao longo de uma linha de giz que sai dele: os empurrões, os estados de um altar, e dois pedidos da rede. Quem age continua sendo o círculo: a linha muda só o *onde*. O plano, com as contas e as simulações, foi aprovado em 30/12/2026.

## Como se escreve

1. Um círculo, com o círculo de fora. O raio dele é quanto a faixa alcança para cada lado.
2. Uma linha de blocos de giz que sai do círculo de fora. Ela encosta nele, ou começa um bloco depois.
3. *Aqui* em um bloco da linha, a até 8 blocos da Âncora: a magia se repete em cada nó.
4. *Refinar* em outro bloco: a magia vale na linha inteira. O sentido vai de *Aqui* para *Refinar*.

Nenhum símbolo é novo. *Aqui* já era um símbolo da rede, então o leitor (`path/PathSigns`) só trata como caminho uma linha cujos símbolos são um *Aqui* e, se houver, um *Refinar*. Nenhum desenho da rede que funciona tem isso. O resto do desenho é lido como se os dois não estivessem ali.

## A força

- **Cada bloco de giz perde a mesma parte:** metade a cada 4 blocos (`path.blocks_until_half`). Abaixo de meio ponto acabou, então 8 pontos vão a 16 blocos.
- **Vale a maior força que chega**, em laços e em encontros. É o caminho mais leve a partir do nó (`path/PathLine`, sem Minecraft).
- **Um nó** é giz por cima de um Nó de giz ou de um bloco de gemas. Ali a força volta a ser a do círculo. O que chega por um lado sai por todos os outros.
- **O giz mineral leva mais longe** (seção abaixo). O teto de um trecho segue em 128 blocos.
- **Bifurcação sem nó:** os ramos levam o que chegou ali.
- O próprio círculo é a primeira cópia, com a força inteira, e vale antes da linha.
- **Empurrões não se somam**, e jogadores não são empurrados, como no empurrão contínuo da E12.

## Para onde

- *Para longe* afasta do ponto da linha mais perto. Quem está bem em cima dela vai para a direita da linha.
- *Corda* mira a linha três blocos adiante (`path.blocks_ahead`), a partir do lugar de cada um. Copiar só a direção da linha perde as criaturas na curva. No fim da linha, segue em frente. Para a Âncora, termina nela.
- **Com *Corda*, um nó com vários ramos manda uma criatura para cada saída, em rodízio.** Cada uma fica no ramo que tomou. Uma divisão sem nó é recusada, com o lugar.
- Os outros sentidos (norte, para cima, lugar de coordenada) são os do círculo.
- Os símbolos *Eu* e *Olhar* não seguem a linha, porque precisam de alguém na Âncora.

## Desvios

- **Um símbolo de *quem* em um bloco da linha** (*Hostis*, *Criaturas* ou *Eu*) diz que dali em diante ela só vale para eles, até o fim e depois dos nós. Pede *Refinar* na mesma linha.
- **Em um nó com *Corda*,** cada um toma a saída com o símbolo que melhor o descreve: *Hostis* antes de *Criaturas*. A saída sem símbolo fica para os outros. Com duas iguais, vale o rodízio.
- Quem não tem saída espera no nó. Quem já está em um ramo que não é seu não é movido.
- *Eu* só separa pessoas em um estado de altar, e elas continuam precisando de um Rol. Empurrões não movem jogadores.
- O símbolo fica a até 8 blocos da Âncora. Um desvio mais longe é outro círculo, que começa ali.

## Giz mineral

**Um giz inteiro mais um bloco do material** fazem um giz mineral (receita `mathmod:mineral_chalk`). Serve todo lingote ou gema com ficha (`docs/E14_SOLIDOS.md` e as ligas), de qualquer mod, e o bloco de uma liga inventada.

- **Metade a cada** 4 × *magia* blocos, até 32. **A barra dura** 8 × *resistência* blocos. Ametista: 32 e 32. Diamante: 16 e 144. Cobre: 8 e 40. Netherita: 20 e 160.
- **O giz guarda as contas** de quando foi feito, como uma liga.
- **Nem a chuva nem a água o tiram,** e só um giz na mão o apaga.
- **Fora de um caminho vale como giz branco,** e um símbolo gasta 8 blocos dele também. Quando ele acaba, só outro do mesmo material toma o lugar. Ele não entra no Estojo.

## Paredes, teto e degraus

- **Clique no lado ou embaixo de um bloco,** com qualquer giz branco: onde não há chão, o traço fica na parede ou no teto (bloco `surface_chalk`).
- **Um bloco do mundo guarda um traço só.** Ao pé de uma parede ele fica no chão, e a linha segue na parede um bloco acima.
- **A linha dobra** em cantos, quinas e degraus de um bloco. Cada bloco de giz conta um, na superfície que for. O alcance vale para todos os lados.
- **Com *Corda*, ela ergue** cada um só até a altura da linha três blocos adiante, e depois empurra por cima da quina. Na descida, a queda é lenta e não fere. Quem recebe pouca força não vence o próprio peso.
- **Um nó na parede** é um Nó de giz, ou um bloco de gemas, atrás do traço.
- O traço na parede só leva caminhos. Ele não é canto, gatilho nem fio da rede.

## Barras no caminho

- **Quando a ponta de um traço fica em cima de uma Barra de giz,** o caminho segue pela fileira de barras, no ar ou dentro do piso. Um traço que só passa por cima não desce.
- **Para voltar,** outro traço começa em cima da última barra.
- **A régua, de um nó ao outro,** mostra o lugar de cada barra (fim de `docs/E12_METAMAGIA.md`).
- **Um nó na fileira** é um Nó de giz ou um bloco de gemas. Cada barra perde o mesmo que um bloco de giz comum.
- **Barra de giz mineral:** um giz mineral na bancada com até 8 barras em volta (receita `mathmod:mineral_bar`). Cada barra gasta 1 bloco de traço dele, e o que sobra do giz fica. Ela guarda as contas do giz e perde força no mesmo ritmo que ele.
- Duas barras em diagonal só se tocam quando nada leva em volta. Assim um canto não vira bifurcação.
- Quem segue uma fileira anda por cima dela.

## Estados: a estrada rápida

- **Um Altar da Correspondência leva a sua linha junto.** Ela acende e apaga com ele, e o círculo é o mesmo.
- **Na área do altar, quem serve é o altar.** O trecho paga só pelos blocos fora dela, e rende o mesmo tempo que um pagamento do altar.
- **A força é o nível do estado,** ou a duração, quando ele não tem nível. Sem pontos são 4, e a linha comum vai a 12 blocos. O nível cai com ela, e não some antes do fim.
- **O raio do círculo vale como está escrito,** sem o aumento que o altar dá em volta de si.
- **Longe do altar, *Eu* só vale para quem assinou** um Rol ligado à Âncora por um traço. Quem anda ali não vê o altar, e um estado pode fazer mal. A opção `automaticMagicOnPeople` do servidor continua mandando. As assinaturas valem como estavam da última vez que a Âncora esteve carregada.

## A rede: contar e recolher

- **A linha muda o que é *aqui*** para dois pedidos: contar criaturas ou pessoas aqui, e apanhar do chão. O pedido precisa do círculo de fora.
- Não há força nem preço da linha: cada trecho vai até onde 8 pontos iriam, e apanhar gasta o de sempre.
- As regras de `docs/E9_NETWORK.md` ficam: 5 segundos no chão, assinatura de quem jogou, e nada do que é oferenda de outra Âncora.
- Com só *Aqui* na linha, aqui é a Âncora e cada nó.

## Contar sem a rede

- Um pentágono que mede *Quantos* ou *Velocidade* de criaturas ou hostis, e vira *Sinal* ou *Recado*, também segue a linha (`PathBook.counts`). Cada toque ou gatilho conta uma vez, pelo preço do círculo, sem custo pela linha.
- O raio é o do círculo de fora, com a escala da dimensão. *Até quantos* continua sendo o máximo que ele conta.

## O preço

- **Cada 16 blocos de linha com a força inteira custam um círculo** (`path.blocks_per_circle`), e onde a força cai o preço cai junto. O trecho do começo paga também o próprio círculo. Só com *Aqui*, é um círculo por nó.
- **Só paga o trecho com alguém**, e um pagamento rende `rituals.moved_seconds`, contados só com alguém nele.
- **Quem paga:** a Cisterna a até 4 blocos do nó do trecho, depois a do nó anterior, até a Âncora, que paga como sempre.

## Por que não pesa

O caminho fica em um arquivo do mundo, um por dimensão (`ritual/PathBook`), e não na Âncora. Um trecho distante trabalha com a Âncora fora do que está carregado, e o mod não carrega terreno por ele.

| Trecho | Trabalho |
|---|---|
| Com alguém | um empurrão a cada 5 tiques, até 8 criaturas por frase |
| Vazio | uma olhada por segundo, cada um em seu tique |
| Não carregado | nada |
| Com um bloco mudado | só ele é lido de novo |

Uma estrada de 3000 blocos com 94 trechos levou 0,06 ms por tique no teste, com ou sem um porco nela. Um tique tem 50 ms. O teto é de 128 nós por Âncora e 128 blocos por trecho, e um pacote só os baixa.

## O que a Âncora e a linha dizem

- **Agachar e tocar a Âncora:** o alcance, os trechos, os blocos, o preço em círculos, quem espera pagamento e por que uma linha não leva a lugar nenhum.
- **Mão vazia na linha:** quantos pontos chegam ali, a quantos blocos, e de que nó.

## Escolhas, que podem mudar

- Um altar que não é o da Correspondência não deixa a magia seguir a linha.
- Uma peça no ar só aceita barras comuns. As minerais servem só a caminhos.
- Um círculo que conta com um círculo de dentro (*de*) não segue a linha, e uma *Marca* também não: a média dos lugares é um ponto só.
- Um laço com *Corda* pede um nó onde ele se fecha. Os dois lados levam criaturas até o meio dele, e ali elas se encontram.
- O rodízio não é salvo: ao reabrir o mundo, quem está perto de um nó pode tomar outra saída.
- A janela do giz não desenha o caminho: ele é riscado à mão. A maquete mostra só o círculo.

## As perguntas

1. **Onde se vê primeiro:** nas dicas de *Aqui*, *Refinar* e *Corda*, e no que a Âncora diz quando a linha não encosta ou não tem sentido.
2. **Que tradição:** proposta, os Coletores, porque a faixa é a soma de cópias cada vez mais juntas.
3. **Quando quebra:** a força para no buraco, e a mão vazia mostra onde.
4. **O lugar:** o alcance muda com a dimensão, e a chuva lava o giz comum.
5. **O que acorda:** o toque, a redstone, um gatilho e a nota de outra Âncora. Depois ele fica aceso.
6. **Quem paga:** a Cisterna do nó, sem ninguém por perto.
7. **O que diz para fora:** a luz da Âncora, o comparador e as frases acima.
8. **O que limita:** só trechos com alguém trabalham, 8 criaturas por vez, 128 nós, e nunca jogadores.
9. **KubeJS:** `path` em `ranges.json` e em `prices.json`; `chalk.mineral_blocks_per_strength`; a receita, com outro giz e outra quantidade; a da barra mineral, com outra barra e outro gasto (`blocks`); e o mapa de dados `mathmod:chalk_powder`, que diz de que material é um bloco sem marca `c:storage_blocks`.
