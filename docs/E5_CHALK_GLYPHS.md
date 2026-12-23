# E5: glifos de giz

Regras de origem: `docs/W0_WORLD_LAYER_DECISIONS.md` e a E5 do `PLANO_MUNDO_MAGICO.md`.

## Primeira parte: riscar, ligar e apagar

O traço (`mathmod:chalk_glyph`) é um bloco fino, sem colisão e sem item próprio. Nesta parte ele não muda nenhuma prova: o reconhecimento de figuras vem depois.

### Riscar

- **Usar o giz em cima de um bloco** risca aquele bloco. O topo precisa ser firme e inteiro, sem líquido nem fogo ao lado.
- **Custo:** um giz por bloco riscado. O plano falava em durabilidade, mas um giz com desgaste não empilharia, e ele é ingrediente de oito receitas, sai de 4 em 4 e é vendido em pares.
- **Recusa:** o giz não é gasto, e um aviso curto diz onde dá para riscar.
- **Teorema de âncora:** continua no giz. Usar no ar troca o teorema, e usar na Âncora inscreve. Uma recusa no chão não troca o teorema.

### Ligar

- Um traço sozinho aparece como uma marca. Com vizinhos, vira linha.
- São 8 ligações possíveis: 4 lados e 4 quinas.
- **Quina:** só liga quando nenhum dos dois blocos entre os traços está riscado. Assim uma área cheia vira uma grade, não uma teia, e cada curva tem um só caminho.
- As linhas são planas. Não sobem nem descem degraus.
- Estruturas giradas ou espelhadas giram e espelham as linhas.

### Apagar

| O que | Efeito |
|---|---|
| Agachar e usar o giz no traço | Apaga na hora |
| Quebrar com a mão | Apaga na hora |
| Chuva, a céu aberto | Apaga aos poucos, pelo tique aleatório: em média, pouco mais de um minuto por bloco |
| Água ou lava corrente | Apaga ao passar |
| Fogo em um bloco vizinho | Queima o traço |
| Pistão, ou falta do bloco de baixo | Apaga na hora |

Nada disso devolve o giz. No Nether e no End não chove, então o traço fica. Neve não apaga.

Agachado, o giz nunca risca. Isso evita um traço novo quando se erra o clique ao apagar.

## O que falta na E5

- Giz tingido por grandeza (E5.2).
- Reconhecimento de figuras no servidor e a prova que as usa (E5.3 e E5.6).
- Glifo de gatilho ligado à Âncora (E5.4).
- A regra do giz de aspecto aquático no Nether (parte da E5.5), que depende da E5.2.

## Verificação

- GameTests: `ChalkGlyphGameTests`.
- Capturas no jogo: grupo `chalk` de `docs/UI_PREVIEWS.md`.
