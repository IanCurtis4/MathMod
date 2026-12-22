# E2.7: proposta de custo por magnitude

21/12/2026. Implementada no mesmo dia; o estado final está em `docs/E2_BALANCE.md`. Este texto fica como registro da proposta. Parte das fórmulas de `REQUISITOS_MECANICOS.md` §3.4 e usa as 8 grandezas.

## Regras propostas

Toda faixa arredonda para cima. O custo usa o máximo declarado na prova, não o que acontecer no mundo.

| Magnitude | Regra | Teto |
| --- | --- | --- |
| Impulso | energia = alvos × massa × velocidade² ÷ 0,55 | 12 |
| Duração | duração = períodos de 30 s × nível | 8 |
| Cura | vitalidade = vida ÷ 2 | 4 |
| Dano por tempo | vitalidade = dano total em todos os alvos ÷ 8 | 8 |
| Consulta de alvos | informação = limite da consulta ÷ 4 | 2 |
| Consulta de blocos | informação = limite de blocos ÷ 32 | 2 |
| Blink | espaço = alcance ÷ 4 | 4 |

- A constante 0,55 mantém o Pulo (velocidade 0,35) em energia 1, ou seja, 1 pena. No impulso próprio máximo (1,5), a energia é 5.
- Quando o vetor depende do olhar, vale o maior comprimento possível.
- Nível 1 é o primeiro nível visível ao jogador.
- Os requisitos que não medem magnitude, como o espaço do `quarter_turn`, ficam como estão.
- **Massa:** ainda não há runa que leia massa. A proposta usa 1 para qualquer criatura e 2 para o corpo do `cavalieri_projectile`.

## Onde a fórmula original fica ruim

1. **Duração cara demais e paga só com cobre.** A fórmula original, `ceil(ticks / 100) × (nível + 1)`, conta blocos de 5 s. O cobre fornece 2 e é o único material nativo com duração.

   | Teorema | Duração original | Cobre | Duração proposta | Cobre |
   | --- | ---: | ---: | ---: | ---: |
   | `resistance_lemma`, `absorption_mantle` | 12 | 6 | 2 | 1 |
   | `mercurial_step` | 8 | 4 | 2 | 1 |
   | `noctilucent_sight` | 12 | 6 | 2 | 1 |
   | `alchemical_mantle` | 20 | 10 | 4 | 2 |
   | `axiom_of_parsimony`, `conservation_lemma` | 24 | 12 | 4 | 2 |

   **Ajuste:** contar períodos de 30 s e dar duração 1 à redstone, que já prolonga poções no Minecraft. A tabela abaixo supõe essa mudança. Sem ela, os 34 teoremas continuam lançáveis, mas o cobre segue como única fonte.
2. **`quadrature_leap` pede duração sem durar nada.** O requisito vem da integral, não do efeito. **Ajuste:** trocar duração 2 por precisão 1 a mais.
3. **Dano por tempo não tinha fórmula.** Pela regra da cura, o `withering_corollary` pediria vitalidade 16: 32 de vida somando 4 alvos. **Ajuste:** dividir por 8.
4. **Catalisador esconde a informação.** O quartzo fornece informação 2 e só se desgasta. Por isso, `horizon_ward` passa a consumir menos (2 → 1), mesmo pedindo mais. **Ajuste possível:** cobrar a informação só de materiais consumidos. Não entrou na tabela porque muda uma regra geral.
5. **A recomendação troca pena por ametista.** Com energia 2, o jogo sugere 1 ametista, mas 2 penas também pagam. **Ajuste possível:** preferir materiais do tier da prova quando ambos servem.
6. **O período de 30 s é grosso.** Um efeito de 1 s custa o mesmo que um de 30 s. É o preço de manter números pequenos.

## Os 34 teoremas

O ᶜ marca catalisador, que se desgasta (1 unidade a cada 64 usos) e não conta como consumido. A última coluna mostra unidades consumidas por conjuração. Os materiais saíram do recomendador atual, simulado com os requisitos propostos.

| Teorema | Requisito hoje | Materiais hoje | Requisito proposto | Materiais propostos | Consumo |
| --- | --- | --- | --- | --- | ---: |
| `hop` | energia 1 | 1 pena | igual | iguais | 1 → 1 |
| `dash` | energia 1 | 1 pena | energia 2 | 1 ametista | 1 → 1 |
| `arc_leap` | energia 1 | 1 pena | energia 2 | 1 ametista | 1 → 1 |
| `recoil` | energia 1 | 1 pena | igual | iguais | 1 → 1 |
| `right_angle` | energia 1 | 1 pena | igual | iguais | 1 → 1 |
| `planar_dash` | energia 1 | 1 pena | energia 2 | 1 ametista | 1 → 1 |
| `oblique_leap` | energia 1 | 1 pena | igual | iguais | 1 → 1 |
| `harmonic_step` | energia 1, informação 2 | 1 pena, 1 quartzoᶜ | energia 2, informação 2 | 1 ametista, 1 quartzoᶜ | 1 → 1 |
| `orthogonal_step` | energia 1, espaço 1 | 1 pena, 1 prismarinhoᶜ | igual | iguais | 1 → 1 |
| `quarter_turn` | energia 1, espaço 3 | 1 pena, 1 prismarinhoᶜ | igual | iguais | 1 → 1 |
| `quadrature_leap` | duração 2, energia 1, informação 3, precisão 1 | 1 cobre, 1 pena, 1 lente noctiluzenteᶜ | energia 1, informação 3, precisão 2 | 1 ametista, 1 lente noctiluzenteᶜ | 2 → 1 |
| `blink` | precisão 1, espaço 2 | 1 pérola do End, 1 ametista | precisão 1, espaço 3 | iguais | 2 → 2 |
| `ray_marker` | precisão 1 | 1 ametista | igual | iguais | 1 → 1 |
| `ore_centroid` | informação 1 | 1 lápis-lazúliᶜ | informação 2 | 1 quartzoᶜ | 0 → 0 |
| `life_centroid` | informação 1 | 1 lápis-lazúliᶜ | informação 2 | 1 quartzoᶜ | 0 → 0 |
| `lift` | energia 2, informação 1 | 1 ametista, 1 redstone | energia 3, informação 2 | 1 ametista, 1 ferro, 1 quartzoᶜ | 2 → 2 |
| `hostile_lift` | energia 2, informação 1 | 1 ametista, 1 redstone | energia 3, informação 2 | 1 ametista, 1 ferro, 1 quartzoᶜ | 2 → 2 |
| `vector_wave` | energia 2, informação 1 | 1 ametista, 1 redstone | energia 4, informação 2 | 2 ametista, 1 quartzoᶜ | 2 → 2 |
| `horizon_ward` | energia 2, informação 1 | 1 ametista, 1 redstone | energia 2, informação 2 | 1 ametista, 1 quartzoᶜ | 2 → 1 |
| `restoration_equation` | vitalidade 2 | 1 sal vital | vitalidade 3 | iguais | 1 → 1 |
| `cleansing_proposition` | vitalidade 2 | 1 sal vital | igual | iguais | 1 → 1 |
| `resistance_lemma` | estabilidade 2, vitalidade 3 | 1 sal vital, 1 matriz homuncularᶜ | duração 2, estabilidade 2, vitalidade 3 | 1 sal vital, 1 matriz homuncularᶜ, 1 cobre | 1 → 2 |
| `absorption_mantle` | estabilidade 2, vitalidade 4 | 1 sal vital, 1 matriz homuncularᶜ | duração 2, estabilidade 2, vitalidade 4 | 1 sal vital, 1 matriz homuncularᶜ, 1 cobre | 1 → 2 |
| `factored_leap` | energia 1 | 1 pena | energia 2 | 1 ametista | 1 → 1 |
| `mercurial_step` | energia 2 | 1 elixir mercurial | duração 2, energia 2 | 1 cobre, 1 elixir mercurial | 1 → 2 |
| `umbral_veil` | vitalidade 2 | 1 pó umbral | duração 1, vitalidade 2 | 1 redstone, 1 pó umbral | 1 → 2 |
| `noctilucent_sight` | informação 2 | 1 lente noctiluzenteᶜ | duração 2, informação 2 | 1 cobre, 1 lente noctiluzenteᶜ | 0 → 1 |
| `withering_corollary` | informação 1, vitalidade 2 | 1 resina vinculante, 1 redstone | duração 2, informação 2, vitalidade 4 | 1 matriz homuncularᶜ, 2 redstone | 2 → 2 |
| `soul_constraint` | informação 1, estabilidade 2, vitalidade 1 | 1 resina vinculante, 1 redstone | duração 1, informação 2, estabilidade 2, vitalidade 1 | 1 resina vinculante, 2 redstone | 2 → 3 |
| `vital_infusion` | vitalidade 4 | 1 matriz homuncularᶜ | duração 1, vitalidade 4 | 1 matriz homuncularᶜ, 1 redstone | 0 → 1 |
| `alchemical_mantle` | energia 2, informação 2, estabilidade 1 | 1 ametista, 1 resina vinculante, 1 lente noctiluzenteᶜ | duração 4, energia 2, informação 2, estabilidade 1 | 1 ametista, 1 resina vinculante, 2 cobre, 1 lente noctiluzenteᶜ | 2 → 4 |
| `axiom_of_parsimony` | estabilidade 8 | 1 selo recursivoᶜ | duração 4, estabilidade 8 | 2 cobre, 1 selo recursivoᶜ | 0 → 2 |
| `conservation_lemma` | estabilidade 8 | 1 selo recursivoᶜ | duração 4, estabilidade 8 | 2 cobre, 1 selo recursivoᶜ | 0 → 2 |
| `cavalieri_projectile` | energia 2, precisão 3, espaço 8 | 1 ametista, 1 diamante, 3 prismarinhoᶜ | energia 6, precisão 3, espaço 8 | 1 ametista, 1 diamante, 1 elixir mercurial, 3 prismarinhoᶜ | 2 → 3 |

## Verificação dos critérios

- **Monotônico e com teto:** sim, por construção das faixas.
- **Lançável na sobrevivência:** a simulação cobriu os 34 teoremas só com materiais do Minecraft e do MathMod, incluindo tier e orçamento.
- **Pulo:** continua em 1 pena.
- **Selo Recursivo:** Parcimônia e Conservação deixam de ser pagas só com desgaste e passam a consumir 2 cobres por conjuração.

## Para decidir

1. Aceitar redstone como segunda fonte de duração?
2. Manter catalisadores pagando informação ou exigir material consumido?
3. Usar massa 1 para toda criatura até existir a leitura de massa?
