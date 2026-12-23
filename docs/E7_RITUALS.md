# E7: rituais

Regras de origem: `docs/W0_WORLD_LAYER_DECISIONS.md` e a E7 do `PLANO_MUNDO_MAGICO.md`. O talismã diz o quê, o lugar diz quanto: um ritual pega uma magia que já existe e a mantém em uma escala que uma pessoa não alcança.

## Altar de Correspondência (E7.1)

O círculo de giz (`docs/E5_CHALK_GLYPHS.md`) continua sendo a fórmula. O altar não tem tela nem linguagem própria: ele lê o mesmo quadrado e aumenta a escala.

### Forma

- **No meio**, uma Âncora rúnica sem teorema e um círculo em que todas as frases são quadrados com estados que duram. Cura e purificação agem na hora, então um círculo com elas continua agindo uma vez.
- **Em volta**, uma estrutura (`docs/E6_STRUCTURES.md`) com quatro lados iguais, peso 16 e quatro Pedestais de testemunho a um quarto de volta um do outro. A regra é `data/mathmod/mathmod/structures/correspondence.json`. A área segue a dimensão, como nos altares da Mesa.
- **Nos pedestais**, o mesmo catalisador nos quatro, do Tier da magia ou maior. Dois estados no mesmo círculo já pedem Tier III. A simetria vale também para o que os pedestais seguram. Os testemunhos não se desgastam.
- **O altar existe** a partir do momento em que há quatro pedestais assim. Com menos, o círculo age uma vez, como sempre. Com quatro e algo faltando, a Âncora recusa sem gastar nada.

### Acender e apagar

- Tocar a Âncora acende, e tocar de novo apaga. Um gatilho de giz só acende.
- Tocar um altar incompleto diz no chat o que falta e marca os lugares, com as mesmas mensagens da Mesa. A linha acima da barra de itens fica livre, porque o chat a cobriria.
- Agachar e tocar mostra o limite da área no ar, o alcance e os minutos pagos.
- **A Âncora brilha** enquanto o altar trabalha, com nível de luz 12, e fica escura quando ele apaga ou espera pagamento. Assim se vê de longe em que estado ele está.
- **Apaga sozinho** se a estrutura ou os testemunhos mudarem, conferidos a cada 5 segundos. O tempo pago fica guardado.
- **Apaga e perde o tempo pago** se o que o círculo diz mudar, ou se a Âncora receber um teorema. Giz que não muda a leitura não conta.

### Área

- Um bloco de raio no desenho vale 4 no mundo, vezes o `range_scale` da dimensão, até 64 blocos. Sem círculo de fora, o desenho conta como raio 8, ou seja, 32 blocos. O círculo de dentro marca onde a área começa, na mesma escala.
- "Eu" é todo jogador na área. Criaturas e criaturas hostis são as 8 mais próximas, o limite de uma prova.
- Cada estado é renovado quando faltam 2 segundos, e a visão noturna quando faltam 11, para a tela não piscar. A absorção só volta depois do tempo escrito, mesmo que os corações acabem antes.
- Quem sai da área fica com o estado pelo tempo escrito no quadrado.

### Preço

- Acender custa o mesmo que o círculo: ametista ou materiais da cor jogados perto, ou Resto de uma Cisterna. O que as runas gastam, como o Sal vital, é pedido só ao acender.
- Um pagamento dura **20 vezes o tempo escrito** no quadrado. Com dois estados, vale o que acaba antes. Esse tempo só corre enquanto há alguém que o altar sirva na área.

| Círculo para "eu" | Preço | Um pagamento dura |
|---|---|---|
| Velocidade, nível 1, 30 s | 3 pontos | 10 min |
| Velocidade, nível 1, 60 s | 4 pontos | 20 min |
| Velocidade, nível 2, 60 s | 6 pontos | 20 min |

- Quando o tempo acaba, o altar paga de novo sozinho, só os pontos. Se não puder, espera, com a Âncora escura, e tenta a cada 5 segundos.
- A Cisterna alcança 4 blocos e conta como bloco do altar. Ela fica embaixo do piso, ou são quatro.
- Quem acende no modo criativo não paga, nem depois.

### Por dentro

- O efeito é o do círculo: cada frase vira a mesma prova de sempre, com o alvo escolhido pelo altar (`ProgramExecutor.keep`). Uma dimensão que proíbe a magia também a proíbe no altar.
- O estado do altar fica salvo na Âncora: aceso, minutos pagos, se espera pagamento e se apagou sozinho.
- Classes: `KeptCircle` (escala e duração), `Witnesses` (os quatro pedestais), `CorrespondenceAltar` (o que está em volta) e `CorrespondenceRitual` (o que a Âncora lembra e faz a cada segundo).

### Onde se aprende

- Manual: categoria Rituais, entrada Correspondência, com um exemplo que pode ser projetado no mundo.
- Manuscrito: "Os quatro testemunhos", dos Compositores de correspondências, em baús de cartógrafo e na casa do Matemágico, ou comprado no nível 4. Ele conta a origem do altar. Não é preciso lê-lo para montar um.

## Verificação

- Testes sem o jogo: `KeptCircleTest` e `WitnessesTest`.
- GameTests: `RitualGameTests`. O altar é construído a partir da página do manual.
- Capturas no jogo: grupo `rituals` de `docs/UI_PREVIEWS.md`.
