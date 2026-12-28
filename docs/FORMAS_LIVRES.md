# Formas livres

O arco em pé era um círculo ou um retângulo. Agora quem joga monta o perfil que quiser, e ele gira do mesmo jeito.

## Parte 1: perfil livre

Vale na Proteção, no Nexus e na Câmara. As brocas ainda têm as próprias formas.

### Como se desenha

1. Pouse a **régua** na Âncora do meio e mire no ar. Cada uso põe um canto, em blocos inteiros.
2. O perfil fecha sozinho. Do primeiro canto, uma linha desce até o chão e vai até o eixo. Do último, uma linha vai reta até o eixo.
3. Um canto no eixo termina o perfil e solta a régua. Usar de novo no último canto o tira.
4. Com o **compasso** pousado, a mira curva o lado mais perto, no arco que passa por ela, para fora ou para dentro.
5. Metade dos blocos e giz branco fundem tudo, como no círculo. Giz agachado apaga a guia.

O primeiro canto sozinho dá o retângulo de antes. Um cone são dois usos: um canto no chão e outro no eixo.

Limites, em `great.Outline` e `great.GreatProfile`: raio 8, altura 16, 9 cantos. Um lado curva no máximo até meio círculo, de meio em meio bloco. Um perfil sem volume, ou que cruza a si mesmo, fica só na guia, e o jogo diz por quê.

### A casca

| | Regra |
| --- | --- |
| Tamanho | o perfil vezes o raio da figura no chão. A parte mais distante para no limite `great_reach` |
| De onde cresce | da altura em que o perfil é mais largo. Um cone largo no chão fica de pé nele; um losango desce pela metade |
| Fundo | desce 4 blocos ao crescer, para que ninguém fique em pé sobre a borda. Vale também para o retângulo |
| O que empurra | só a borda, para o lado que sai dela mais depressa. Onde ela se inclina sobre alguém, o empurrão é na horizontal |
| Preço | a área da casca, na mesma medida da esfera. A esfera custa o que custava |
| Volume | a soma das fatias, cada uma um cone sem a ponta. Serve à Câmara |

### As perguntas

1. **Onde se vê primeiro:** a guia dourada ao mirar, a lição *Perfil livre* e o manual. Uma ruína com um perfil diferente fica para depois.
2. **Que tradição:** proposta, a dos Construtores.
3. **Quando quebra:** como o arco: quebrar uma parte devolve os blocos.
4. **O lugar:** um teto baixo cabe onde uma esfera não cabe, e custa menos.
5. **O que acorda, quem paga, o que diz para fora:** iguais aos da Proteção, do Nexus e da Câmara.
6. **O que limita:** os números acima e o limite da casca.
7. **KubeJS:** o preço por área e o limite da casca já estão em arquivo. Raio, altura e cantos são limites de desenho, fechados.
8. **Explicado no jogo, número legível, peça que serve a outro ritual:** o perfil diz raio, altura, alcance, preço e blocos que faltam antes de qualquer bloco. O mesmo perfil serve a três rituais.

### Classes

`great.Outline` (cantos, medidas, borda) e `great.OutlineWords`. `great.GreatProfile` guarda o perfil e lê a mira, e `great.GreatShell` o faz crescer. Testes: `OutlineTest`, `GreatWardGameTests.aWardInTheShapeOfACone` e `GreatChamberGameTests.aRulerPutsOneCornerAfterTheOther`.
