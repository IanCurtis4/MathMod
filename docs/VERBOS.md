# Verbos (27/12/2026)

A magia tem cinco verbos: **Ler**, **Escrever**, **Levar**, **Transformar** e **Avisar**. Este documento diz como cada parte da etapa funciona. A proposta está em `entrega/propostas/VERBOS-primitivos.md`.

## Primeira parte: propriedades

Uma **propriedade** é algo que a magia lê e escreve em uma criatura ou em um bloco: quanto fogo, quanto ar, que idade. Cada uma é um arquivo de dados. Um arquivo novo basta para a magia ganhar uma propriedade nova, sem código.

**Verbos:** Ler e Escrever.

### As do mod

| Propriedade | Ler, de 0 a 8 | Escrever, com 8 pontos | Preço |
| --- | --- | --- | --- |
| Ferimento | quanta vida falta | tira 8 de vida | 1 de Vitalidade a cada 2 de vida |
| Fogo | quanto ainda vai queimar | queima por 15 s | 1 de Energia a cada 5 s |
| Fôlego | quanto ar tem | devolve 15 s de ar | 1 de Vitalidade a cada 5 s |
| Crescimento | quanto já cresceu; um adulto vale 8 | dá 10 minutos de idade a um filhote | 1 de Vitalidade a cada 2 min |
| Plantação | quanto a planta já cresceu | só se lê | |

### Onde entram

1. **No quadrado,** o que dá um estado: a propriedade ocupa o canto do estado. Use giz nele e abra *Propriedades*. Na janela do giz, elas vêm depois dos estados.
   - O canto do nível diz **quanto**, no que acontece de uma vez: Ferimento, Fôlego e Crescimento. Num efeito, diz o nível.
   - O canto do tempo diz **por quanto tempo**, em Fogo e nos efeitos. No que acontece de uma vez, ele não conta.
   - Um altar mantém só o que dura.
2. **Na linha de uma lista** de criaturas: dali em diante, cada uma vale o quanto tem daquilo, e não mais a vida.
3. **Na rede,** para blocos: *Trabalhando* lê a propriedade do bloco, se houver uma. Se o arquivo deixar, a rede também muda o bloco.

Uma Cifra guarda o identificador da propriedade. Se o servidor a tirar, a Cifra continua guardada, não age, não cobra, e diz o que falta. Ela volta quando a propriedade voltar.

### Travas, no código

Um pacote não passa destas:

- **Nada que fere alcança pessoas:** nem quem lança, nem quem assinou o Rol. Um efeito que o Minecraft chama de prejudicial fere sempre, mesmo que o arquivo diga que não.
- **Tetos:** 40 de vida, 120 s para o que fere, 600 s para o resto, 20 minutos de idade e nível 5.
- **Nada é de graça:** a propriedade sem preço é recusada, e todo ato custa pelo menos 1 ponto.
- **Confere antes, cobra depois:** se ninguém mudaria, a Âncora diz isso e nada se gasta.
- **A rede muda blocos sem cobrar,** então só mexe em chaves: aberto, aceso, ligado, nota, atraso e parecidas. Fazer uma planta crescer não é uma chave.
- **Um atributo só se lê.** Mudá-lo por um tempo pede guardar quando ele acaba.

### Escolhas nossas

A pessoa pode mudar qualquer uma.

- *Ferimento* lê a vida que falta, e não a que resta: assim ler e escrever andam para o mesmo lado. A vida já é o valor comum de cada criatura em uma lista.
- *Crescimento* nunca passa de adulto e não faz ninguém voltar a ser filhote.
- Ferir pessoas não existe. A opção do servidor fica para outra parte.
- *Plantação* só se lê. Fazer crescer, pagando, vem com Levar e Transformar.
- Os preços são palpites até alguém jogar.

### O que se edita

O arquivo fica em `data/<pacote>/mathmod/properties/<nome>.json`. Os campos estão em `docs/KUBEJS.md`, em "Propriedades em arquivo".

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na paleta do giz, ao lado dos estados, e na lição *Escrever uma propriedade*. Nenhuma ruína mostra isso ainda |
| 2. Tradição, e para quê | Ler é a língua que a proposta dá aos Medidores, e pagar pelo que muda é a dos Guardiões. Servia para saber quem precisa de ajuda antes de ajudar. É só um ponto de vista, e não tranca nada |
| 3. Como quebra | Como todo círculo: um traço que falta. Se o servidor tirar a propriedade, a Âncora diz qual |
| 4. O que o lugar muda | O preço, pelas constantes da dimensão. Na chuva, o fogo se apaga |
| 5. O que a acorda | O mesmo de um círculo: mão, passo, redstone, rede ou outra magia. Ler, na rede, acontece a cada segundo |
| 6. Quem paga sem ninguém | A oferta no chão ou a Cisterna. Ler na rede é grátis |
| 7. O que diz para fora | Quanto dá e a quem, antes de agir; e quando ninguém mudaria. Na lista, o valor sai como sinal ou nome |
| 8. O que a limita | As travas acima, 8 criaturas por vez, o Rol e a opção do servidor sobre magia automática |
| 9. O que se edita | Tudo, menos as travas: criar, mudar e desligar propriedades, por pacote de dados ou pelo KubeJS |

### O que ficou de fora

- Escrever um atributo por um tempo.
- Uma propriedade em um item ou em um lugar.
- Uma propriedade no pentágono que mede: hoje ela se lê na lista.

### Classes

- `tables/Property` (um arquivo, sem Minecraft), `PropertyTable` (o que vale agora) e `PropertyReloadListener` (a leitura); `network/PropertiesPayload` (a lista que o jogador recebe).
- `program/PropertyWork`: lê e escreve em uma criatura. `errand/BlockProperties`: em um bloco. `errand/PropertyWords`: as frases.
- `drawing/Phrase.Given`: o estado ou a propriedade de um quadrado. `drawing/Listing.Stage.Reads`: a leitura na linha.
- A runa `mathmod:write_property_plan` é o que uma prova usa para escrever.
- Testes: `PropertyTest`, `PropertyGameTests`, `BlockPropertyGameTests`, e um em `ListStepsGameTests` e outro em `RitualGameTests`. Capturas: grupo `properties`.

## Segunda parte: magias prontas, rituais e ruínas em arquivo

Um pacote acrescenta uma magia pronta, tira uma da lista, desliga um ritual ou troca os blocos de uma ruína pequena, sem código. É a parte 4 do KubeJS. Os campos estão em `docs/KUBEJS.md`, em "Magias prontas, rituais e ruínas em arquivo".

**Verbos:** nenhum novo. Uma magia pronta usa os verbos das runas dela.

### Escolhas nossas

A pessoa pode mudar qualquer uma.

- **Cada ritual tem um arquivo só para o interruptor.** A proposta o punha na estrutura. Os cinco grandes não têm estrutura, e desligar pediria copiar o arquivo inteiro.
- **Desligar não apaga nada:** o que está aceso espera, e uma Câmara com itens ainda abre.
- **Tirar uma magia da lista não a tira de quem já a tem.** Proibir é desligar a runa.
- **A ruína de um ritual desligado não aparece,** porque ensinaria algo que não funciona. O santuário de aldeia aparece, porque é parte da aldeia.
- O programa se copia do jogo, com `/mathmod theorem`, e nunca se digita.

### As nove perguntas

| Pergunta | Resposta |
| --- | --- |
| 1. Onde se vê primeiro | Na lista de magias da Mesa e do giz, e nas ruínas |
| 2. Tradição, e para quê | A que o arquivo disser. É só um ponto de vista, e não tranca nada |
| 3. Como quebra | Um ritual desligado para onde está, e a Âncora diz qual |
| 4. O que o lugar muda | Nada além do que já mudava |
| 5. O que a acorda | O mesmo de antes. Um ritual desligado não acorda com nada |
| 6. Quem paga sem ninguém | O mesmo de antes. Um ritual desligado não cobra |
| 7. O que diz para fora | O aviso na Âncora, na tela do ritual e na lição |
| 8. O que a limita | O exame das runas, 256 magias em arquivo e 512 KB |
| 9. O que se edita | Tudo o que está acima |

### Classes

- `tables/TheoremEdit` (um arquivo), `TheoremTable` (a lista em vigor), `TheoremReloadListener` e `TheoremCommand`; `program/ProgramText` (a frase); `network/TheoremsPayload`.
- `tables/RitualSwitch` e `RitualReloadListener`; `network/RitualsPayload`.
- `ruin/SmallRuinRule` e `SmallRuins`.
- Testes: `TheoremTest`, `TheoremGameTests`, `SmallRuinFileGameTests`, e um "turned off" em cada ritual. Capturas: grupo `variants`.
