# P14: a base segura do terreno

**Estado: experimental.** Fica assim até os testes em servidor dedicado e com pessoas, no convite do fim da E11.

Decisão de João Pedro em 25/12/2026: o P14 tem duas partes. A **P14-A** tira, troca e desfaz blocos, sem entregar itens. A **P14-B**, no fim deste documento, traz a colheita e os trabalhos longos. A broca de Arquimedes (E11.6) só vem depois da P14-B.

## Uma contradição registrada

Documentos de agosto de 2026 bloqueiam o P14 até o fim do P12 (testes em servidor dedicado e testes manuais): `DELIVERY_BOARD.md`, `P12_FOUNDATION_BETA_COMPLETION_CONTRACT.md`, `P12_TM_01_FINAL_GATE_ACCEPTANCE.md`, `PRIORITY_ASSESSMENT.md` e `P12_MULTIPLAYER_EVIDENCE_DEFERRAL.md`. O plano do mundo mágico põe o P14 antes da E11.6. Vale a decisão acima. O texto antigo ficou como estava, e os testes que ele pede continuam devidos. A porta automática que ele exigia, de GT-01 a GT-04, foi aceita em 30/07/2026.

## O que muda para quem joga

A **Broca de Euclides** é um talismã de Tier III. Ela desfaz um túnel redondo, de até 3 blocos de largura e 6 de fundo, a partir do bloco que você olha, a até 8 blocos.

- **Nada cai.** Os blocos somem, e o minério some com eles. Isso está na descrição da magia, na maquete, na mensagem do lançamento e no manual.
- **Tudo ou nada.** Se um só bloco não puder sair, nenhum sai, nada é gasto, e a mensagem diz qual e onde.
- **A Mesa de Prova mostra antes:** quantos blocos somem, o túnel aberto, ou o motivo da recusa. O preço também aparece antes.

### O que ela recusa

| Motivo | Exemplos |
| --- | --- |
| líquidos | água, lava, blocos cheios de água |
| guarda algo, ou é máquina | baús, fornalhas, funis, pistões, trilhos, redstone, bancadas, e todo bloco do MathMod |
| não se quebra | rocha-mãe, portais |
| preso a um vizinho, ou feito de mais de um bloco | tochas, portas, escadas de mão, capim alto |
| duro demais | acima da constante `hardest`: 3 na Broca, nunca mais de 5 |
| lugar | protegido, não carregado, fora do mundo |
| tamanho | mais de 128 blocos |

Um pacote de mods acrescenta blocos à lista pela etiqueta `mathmod:terrain_refused`. A etiqueta comum `c:relocation_not_supported` também vale.

**A exceção é o Selo** (27/12/2026), que leva um baú ou uma máquina com o conteúdo. Ele não passa por esta base: usa só a pergunta sobre o lugar, e tem as próprias recusas. Veja a quinta parte de `VERBOS.md`.

### O que fica em volta

Os vizinhos só são avisados depois do último bloco, quando o trabalho deu certo. Aí reagem como no jogo comum: a areia sem apoio desce, e a tocha ou a porta que estava presa ali cai como item, uma vez só.

## O preço

Sai do sólido escrito, não do que há no lugar. Por isso é sabido antes.

- **Espaço:** 1 a cada 16 blocos de volume, até 8.
- **Inércia:** o mesmo número vezes a faixa de dureza. Cada faixa tem 1,5: pedra 1, ardósia abissal e minérios 2, até 4.
- **Estabilidade:** 2.
- Um sólido cujo tamanho só se sabe no mundo paga como 128 blocos.

A Broca pede inércia 6, espaço 5, precisão 2 e estabilidade 2. A sugestão é 6 ferros, 1 diamante, 1 resina vinculante e 2 cristais de prismarinho, que não se gastam. É caro para 42 blocos sem itens. É um palpite, como os outros preços.

## Como um trabalho acontece

1. **Plano:** olha cada lugar, em ordem fixa. Nunca carrega um chunk; os quatro vizinhos de lado também têm que estar carregados.
2. **Pergunta:** confere tudo de novo e avisa os mods de proteção de cada bloco (`BreakEvent`), antes de mudar o primeiro. Uma recusa basta. Para blocos novos, pergunta também com `EntityMultiPlaceEvent`, logo depois de pôr.
3. **Muda:** confere cada bloco uma última vez, logo antes. Em silêncio para os vizinhos.
4. **Falhou no meio:** volta tudo, do último ao primeiro, e o preço é devolvido.
5. **Não deu para voltar:** o registro do servidor diz qual bloco e onde, e o preço não é devolvido. Só acontece se outro mod impedir a volta.
6. **Deu certo:** avisa os vizinhos.

**Trocar e pôr** já existem na base e têm testes. Nenhuma magia os usa ainda.

**Desfazer** também existe só na base. Repõe os lugares que ninguém mexeu desde então e deixa os outros como estão. Não constrói sobre uma pessoa, nem põe uma planta onde ela não se sustenta. O recibo vive só na memória.

## Escolhas

- Um bloco recusado cancela tudo, em vez de ficar uma ilha no túnel. É o que o plano de agosto pede.
- "Simples" quer dizer o que um pistão empurra, mais folhas e plantas baixas.
- Um bloco fechado por todos os lados não é contado: a mensagem só diz que há algo lá dentro. Senão a Broca acharia baús enterrados de graça.
- O número de blocos conta vãos escondidos, porque o ar não entra na conta. É um vazamento pequeno, em 6 blocos.
- O minério que some não é avisado antes, porque isso diria onde ele está.
- Só um jogador lança. Uma Âncora recusa: ninguém responderia pela proteção.
- O túnel nasce no ponto exato do olhar. Por isso sua fatia muda um pouco, e o chão pode ficar com um rego de um bloco.
- "Desfazer" não é oferecido a quem joga, porque faria da Broca uma porta que abre e fecha pelo preço de uma vez.
- A runa se chama `mathmod:disintegrate_region`: recebe uma região e serve também no laboratório.

## As oito perguntas

1. **Onde se vê primeiro:** na lista de teoremas da Mesa de Prova, com maquete. No mundo, ainda em lugar nenhum.
2. **Que tradição, e para quê:** proposta: os medidores do horizonte e os construtores de fronteiras, para abrir passagem sem desabar o resto. A decidir com as ruínas.
3. **Quando quebra:** nada fica pela metade. Uma ruína pode mostrar um túnel redondo que para em um baú.
4. **O lugar:** a dimensão muda o alcance do olhar. No End o túnel de 6 blocos é grande demais, e a Broca é recusada sem gastar nada. A marca que ela deixa é o próprio túnel.
5. **O que a acorda:** só a mão.
6. **Quem paga sem ninguém perto:** ninguém. Ela não funciona sozinha.
7. **O que diz para fora:** a mensagem com o número de blocos, a poeira de cada um e um som.
8. **O que a limita:** 128 blocos por vez, a dureza, o preço, o descanso do talismã e os mods de proteção.

## O que não cobre

- Colheita, itens, experiência e trabalhos de mais de um tick: segunda parte.
- Queda do servidor no meio do tick. O trabalho cabe em um tick, mas não há diário em disco.
- Um mod de proteção de verdade: os testes usam um que cancela os mesmos avisos.
- Servidor dedicado e duas pessoas: no fim da E11.

## Classes e testes

`terrain`: `TerrainWork` (plano, trabalho, desfazer), `TerrainRules` (o que pode mudar), `TerrainRefusal` (por que não), `BlockChange`. O preço está em `program.MagnitudeCosts` e `program.ValueBounds.volume`. A maquete usa `Effect.Act.UNDO`.

Testes no jogo em `terrain.TerrainGameTests`; preços em `MagnitudeCostsTest`; capturas no grupo `terrain`.

# Segunda parte: P14-B, colheita e trabalhos longos

Feita em 25/12/2026. Quem a usa são as duas brocas grandes (E11.6 e E11.7, na sexta e na sétima parte de `E11_GREAT_RITUALS.md`) e, desde 27/12/2026, o desenho que leva blocos (terceira parte de `VERBOS.md`): cada um diz onde cavar, chama cada passo e guarda o progresso na Âncora.

## O que ela garante

- **Colheita:** o que o bloco dá vai direto para um baú, um barril ou uma Câmara aberta. Nunca cai no chão.
- **Tudo de um bloco, ou nada:** se o que ele dá não cabe inteiro, o bloco fica, e o que já tinha entrado sai do baú.
- **Trabalho longo:** até 16 blocos por segundo, em ordem fixa. Cada bloco é um passo completo: pago, tirado e guardado.
- **Continua depois de recarregar:** salva quem começou, quantos lugares já passou, quantos blocos tirou e quantos já estão pagos.
- **Pagamento:** a cada 64 blocos tirados. O ar não custa nada. O preço é de quem usa a base.

## O que mudou para levar blocos (27/12/2026)

- **Um bloco pode ficar no lugar.** Ele sai do mesmo depósito, um para cada bloco tirado. A troca é inteira: se não há o que pôr, ou se a colheita não cabe, nada muda.
- **O depósito pode ser uma rede,** e não só um baú. A broca continua com um só.
- **A lista de lugares pode ser refeita** no meio do trabalho, com a mesma conta e o mesmo pagamento. É assim que um veio é seguido.
- As regras do que se tira são as mesmas. Baús, máquinas e portas seguem recusados.

## Quando para

| O que houve | O que acontece |
| --- | --- |
| Baú cheio, quebrado ou longe | espera, diz onde ele fica, e segue sozinha |
| Falta Resto ou ametista | espera e segue sozinha |
| Falta o que vai no lugar | espera, diz qual item, e segue sozinha. Nunca deixa um buraco que não foi pedido |
| Um lugar não está carregado | espera, sem carregar nada |
| Líquido, baú, tocha, bloco duro demais | espera, diz qual e onde, e segue quando alguém o tira. Se a magia pede para passar em volta, como a broca, deixa o bloco lá e conta |
| Lugar protegido | termina. Começar de novo segue dali. Se a magia pede, como a broca de Riemann, deixa o bloco lá, conta e segue |
| Um bloco não pôde voltar | termina, e o registro do servidor diz qual |
| Quem começou saiu do jogo ou da dimensão | espera em silêncio |

Esperando, ela tenta de novo a cada 5 segundos, e só avisa quando o motivo muda.

## As regras da colheita

- Vale o que uma ferramenta de ferro sem encantamentos daria: picareta, pá ou machado, a certa para o bloco. Pedra dá pedregulho, e vidro não dá nada.
- Um bloco que o ferro quebra sem ganhar nada é recusado como duro demais.
- Os outros mods são ouvidos: tabelas de itens, `BreakEvent` e `BlockDropsEvent`, que pode somar ou tirar itens. A regra `doTileDrops` do mundo também vale.
- A experiência do minério vai direto para quem começou. As traças saem da pedra infestada, como no jogo.
- Não gasta ferramenta nem fome, e não conta nas estatísticas.

## Trocar sem colher

Transformar blocos (quarta parte de `docs/VERBOS.md`) usa o mesmo trabalho longo, e muda duas coisas:

- **O que o bloco dá não vem da ferramenta, e sim da receita.** Um bloco fica no lugar, e só a sobra vai ao baú. O `BreakEvent` ainda pergunta aos mods de proteção.
- **Além do pagamento há uma taxa** (`Toll`), conferida antes e cobrada com o bloco. Hoje só o fogo da fornalha a usa.

## Escolhas da P14-B

- **Só a base.** Dar a colheita à Broca de Euclides, ou fazer o Torno escavar, muda magias prontas. Fica para quem decide.
- **Um bloco por passo,** e não 16 de uma vez: um baú que enche no meio não desfaz os outros.
- **Ela não volta atrás.** Areia que cai no túnel, ou o que alguém constrói nele, fica.
- **Tira o que está lá na hora.** Se alguém trocar um bloco que ainda não foi tirado, vale o novo, se for simples. Ela não sabe distinguir uma casa de um morro. Só um mod de proteção sabe.
- **Quem começou precisa estar no jogo e na mesma dimensão,** como no Torno, porque é em nome dele que a proteção responde.
- **Só um baú,** na broca. Um baú grande conta como um.
- **Se a lista de lugares mudar,** ela começa de novo, e passa de graça pelo que já é ar.
- Vizinhos presos, como uma tocha ao lado do túnel, ainda caem como item no chão. Não são a colheita.

## O limite conhecido: queda do jogo

Fechar o mundo do jeito normal salva tudo junto, e nada se perde. Em uma **queda**, não. O jogo grava cada pedaço do mundo (chunk) por sua conta, com pelo menos 10 segundos entre duas gravações do mesmo. Por isso o que volta atrás pode ser mais do que um passo: são os últimos segundos de trabalho, a 16 blocos por segundo. **Podem acontecer as duas coisas:**

| O que ficou com a gravação velha | Resultado |
| --- | --- |
| O chunk do baú | itens **perdidos**: o bloco sumiu, e o baú não os recebeu |
| O chunk da rocha | itens **repetidos**: o bloco voltou, e o baú já tem os itens |
| Só o chunk da Âncora | nada: ela passa de novo pelo que já é ar. No máximo, a conta do Resto sai errada em um pagamento |

Se a rocha, o baú e a Âncora estão no mesmo chunk, voltam juntos, e nada se perde nem se repete. O mesmo limite existe no jogo comum, por exemplo com um funil entre dois chunks.

O que reduz o problema: passos de um bloco, poucos por segundo, e a memória de até onde foi, que impede cavar duas vezes o que voltou só na rocha. Um registro em disco escrito antes de cada passo acabaria com ele, mas pesaria no servidor. Não foi feito.

## As oito perguntas (P14-B)

1. **Onde se vê primeiro:** na broca.
2. **Que tradição:** a da broca, a decidir com as ruínas.
3. **Quando quebra:** para no bloco seguinte, com tudo o que tirou no baú.
4. **O lugar:** a marca é o túnel. O que há no caminho decide onde ela para.
5. **O que a acorda:** a base não decide. Na broca, só a mão.
6. **Quem paga sem ninguém perto:** a Cisterna. Mas quem começou precisa estar no jogo.
7. **O que diz para fora:** uma mensagem ao parar e ao acabar. `waits`, `taken` e `passed` servem à tela e ao comparador da broca.
8. **O que a limita:** 16 blocos e 256 lugares olhados por segundo, o preço, o baú e a proteção.

## O que a P14-B não cobre

- Queda do servidor, medida de verdade. A tabela acima vem da leitura do código do jogo.
- Servidor dedicado, duas pessoas, mods de proteção e blocos de outros mods.
- Líquido que entra no túnel: ela o deixa lá.

## Classes e testes da P14-B

`terrain.Harvest` (um bloco e o que ele dá) e `terrain.LongDig` (o trabalho longo). Testes no jogo em `terrain.LongDigGameTests`, e uma Câmara em `GreatChamberGameTests`.
