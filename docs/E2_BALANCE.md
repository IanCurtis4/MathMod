# E2: balanceamento

21/12/2026. Cobre E2.1 a E2.9 e E2.12.

Desde 27/12/2026, os números desta página são o ponto de partida. Eles ficam em `prices.json` e `ranges.json`, e um pacote pode mudá-los: veja `docs/KUBEJS.md`.

## Regras

| Item | Regra |
| --- | --- |
| Cooldown | Após sucesso: `10 + 2 × complexidade` ticks, comum a todos os talismãs. Falha e criativo não iniciam cooldown. |
| Catalisadores | Cada unidade usada soma 1 uso. A cada 64 usos do mesmo material, 1 unidade é gasta. A contagem é por jogador e continua após a morte. Conservação não evita o gasto; criativo não desgasta. |
| Parcimônia | −25% por nível, no máximo 50%, arredondado para cima, só em requisitos de 3 ou mais. |
| Resistência e Absorção | Recusadas sem custo enquanto o mesmo efeito estiver ativo, de qualquer nível ou origem. |
| Tier | Toda runa embutida declara o seu; sem ele, o registro falha. Runas de packs continuam no tier 1 por padrão. |

O cooldown é o do próprio Minecraft. Enquanto ele dura, o talismã também não abre a tela de recursos.

## Tiers

- **T4:** `parsimony_plan`, `conservation_plan`, `dimensional_survey`.
- **T3:** `resistance_entities_plan`, `absorption_entities_plan`, `vital_infusion_plan`, `soul_bind_entities_plan`, `wither_entities_plan`, `combine_effect_plans`, `field_gradient`, `fill_region`.
- **T2:** seno e cosseno, cálculo numérico, campos, grupo cíclico, consultas e coleções de entidades e blocos, `sample_region`, `solid_of_revolution`, os quatro construtos, empurrar entidades, cura, purificação, velocidade, invisibilidade e visão noturna.
- **T1:** todo o resto, incluindo escalares, vetores, referencial, movimento próprio e raio.

`solid_of_revolution` e os quatro construtos ficaram em T2, abaixo do planejado. O `cavalieri_projectile` usa todos eles e pede energia, precisão e espaço; nenhum material T3 do Minecraft ou do MathMod fornece essas grandezas.

## E2.9: Selo Recursivo e Tinta Axiomática

O Axioma da Parcimônia pede estabilidade 8. O selo fornece 8 e a tinta, 6.

| Situação | Selo | Tinta |
| --- | --- | --- |
| Sem Parcimônia ativa (8) | 1 uso | 2 tintas |
| Parcimônia I ativa (6) | 1 uso | 1 tinta |

Desde a E2.7, cada conjuração também pede duração 4, paga com 2 cobres. A tabela mostra só a estabilidade.

Uma estrela do Nether faz 1 selo, que paga **64** conjurações. A receita do selo também usa 4 fragmentos de eco, 2 ouros e 2 pérolas. As mesmas 64 conjurações custam 128 tintas sem Parcimônia ativa: 64 receitas, com 64 sopros do dragão e 64 fragmentos de eco. Com Parcimônia I sempre ativa a partir da segunda conjuração, são 65 tintas, ou 33 receitas.

**Recomendação:** manter o selo como está. Ele agora tem custo finito e exige derrotar um Wither, enquanto a tinta serve de entrada barata. O selo gasta 16 vezes menos fragmentos de eco que a tinta sem desconto, então vale rever se eco for o recurso escasso. Nesse caso, a opção mais simples é baixar a estabilidade do selo de 8 para 6: a primeira conjuração passaria a usar 2 selos. Nenhum valor foi alterado.

## E2.7: custo por magnitude

O servidor calcula tudo em `MagnitudeCosts`. A inscrição, o Livro-Razão, a tela de recursos e a conjuração usam o mesmo resultado.

| Magnitude | Regra, arredondada para cima | Teto |
| --- | --- | ---: |
| Impulso | energia = alvos × massa × velocidade² ÷ 0,55 | 12 |
| Duração | duração = períodos de 30 s × nível | 8 |
| Cura | vitalidade = vida ÷ 2 | 4 |
| Dano por tempo | vitalidade = dano total em todos os alvos ÷ 8 | 8 |
| Consulta de alvos | informação = limite da consulta ÷ 4 | 2 |
| Consulta de blocos | informação = limite de blocos ÷ 32 | 2 |
| Blink | espaço = alcance ÷ 4 | 4 |

- O requisito declarado pela runa é o mínimo. A magnitude só acrescenta a diferença, em linha própria do Livro-Razão.
- Valores conhecidos entram já cortados pelo envelope. Valores que só existem no mundo são cobrados pelo máximo do envelope.
- Vetores que dependem do olhar usam o maior comprimento possível.
- Massa: 1 para criaturas, 2 para construtos lançados.
- Redstone passa a fornecer duração 1.
- `simpson_integral` troca duração 2 por precisão 1 a mais.
- `pulse_nearby_entities` não limita alvos, então é cobrada por 8, o limite das listas.
- A regra segue o executor, então runas de packs que usam o mesmo executor também pagam.

### E2.12: alvos

O número de alvos é o máximo que a lista pode ter: o menor `limit` da cadeia, já cortado em 8. Filtros mantêm o limite, o próprio jogador vale 1 e uma lista desconhecida vale 8.

| Alvos | Fator |
| ---: | ---: |
| 1 | 1 |
| 2 a 4 | 2 |
| 5 a 8 | 3 |

- **Cura, purificação e duração × nível:** custo de um alvo × fator. O teto da tabela acima vale antes do fator, então a cura vai até 12 e a duração, até 24.
- **Purificação:** o custo de um alvo é vitalidade 2.
- **Empurrões e dano por tempo:** já somam os alvos. Pagam o maior valor entre essa soma e o custo de um alvo × fator. O teto vale para o total.
- **Duração do definhamento:** não usa o fator, porque o dano dele já conta os alvos.
- O Livro-Razão mostra o número de alvos em cada parcela que depende deles.

O único teorema que mudou foi `soul_constraint`: duração 1 → 2, com os mesmos materiais, porque as 2 redstones já forneciam 2.

### Antes e depois

O ᶜ marca catalisador, que se desgasta e não conta como consumido. A última coluna mostra unidades consumidas por conjuração. `MagnitudeCostsTest` confere a coluna "depois" inteira.

| Teorema | Requisito antes | Materiais antes | Requisito depois | Materiais depois | Consumo |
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
| `soul_constraint` | informação 1, estabilidade 2, vitalidade 1 | 1 resina vinculante, 1 redstone | duração 2, informação 2, estabilidade 2, vitalidade 1 | 1 resina vinculante, 2 redstone | 2 → 3 |
| `vital_infusion` | vitalidade 4 | 1 matriz homuncularᶜ | duração 1, vitalidade 4 | 1 matriz homuncularᶜ, 1 redstone | 0 → 1 |
| `alchemical_mantle` | energia 2, informação 2, estabilidade 1 | 1 ametista, 1 resina vinculante, 1 lente noctiluzenteᶜ | duração 4, energia 2, informação 2, estabilidade 1 | 1 ametista, 1 resina vinculante, 2 cobre, 1 lente noctiluzenteᶜ | 2 → 4 |
| `axiom_of_parsimony` | estabilidade 8 | 1 selo recursivoᶜ | duração 4, estabilidade 8 | 2 cobre, 1 selo recursivoᶜ | 0 → 2 |
| `conservation_lemma` | estabilidade 8 | 1 selo recursivoᶜ | duração 4, estabilidade 8 | 2 cobre, 1 selo recursivoᶜ | 0 → 2 |
| `cavalieri_projectile` | energia 2, precisão 3, espaço 8 | 1 ametista, 1 diamante, 3 prismarinhoᶜ | energia 6, precisão 3, espaço 8 | 1 ametista, 1 diamante, 1 elixir mercurial, 3 prismarinhoᶜ | 2 → 3 |
| `euclidean_bore` (P14-A, 25/12/2026) | não existia | não existia | inércia 6, precisão 2, espaço 5, estabilidade 2 | 1 resina vinculante, 1 diamante, 6 ferro, 2 prismarinhoᶜ | 8 |
| `seal` (Verbos, 27/12/2026) | não existia | não existia | precisão 1, espaço 2, estabilidade 4 | 1 ametista, 1 resina vinculante, 1 lápis-lazúli | 2 |

### Tentativas de pagar menos

| Tentativa | Resultado |
| --- | --- |
| Trocar uma constante por contas | Não reduz: a conta é resolvida ou vale o máximo do envelope. |
| Dividir um empurrão em várias runas | Não reduz: a energia segue o quadrado da velocidade somada. O teto de 12 vale para cada runa. |
| Combinar um plano com ele mesmo | Não reduz: empurrões e curas são cobrados a cada repetição. |
| Usar um valor lido do mundo | Não reduz: paga o máximo do envelope. |
| Encadear listas | Não reduz além do menor limite, que também limita o efeito. |
| Dividir o grupo em vários planos | Não reduz: a soma dos fatores nunca fica abaixo do fator do grupo inteiro. |

Brechas que as regras aprovadas deixam abertas:

1. **Faixas de alvos:** 2 e 4 alvos custam o mesmo, assim como 5 e 8.
2. **Tetos do total:** um empurrão que já custa 12 ou um dano que já custa 8 não encarece com mais alvos.
3. **Informação de graça:** quartzo e lente pagam a consulta só com desgaste.
4. **Volume:** `fill_region` e os construtos não cobram pelo tamanho.
5. **Cura pequena em grupo:** curar até 2 de vida custa o mesmo para 1 a 4 alvos, porque o custo base da runa não é multiplicado pelos alvos.

No sentido contrário, uma lista que pode ter 8 alvos paga por 8 mesmo que só encontre 1. Resistência, Absorção e Purificação só aceitam 1 alvo ao conjurar, então vale limitar a lista a 1. E dois empurrões em grupos diferentes pagam como se atingissem os mesmos alvos, porque o servidor não sabe disso antes de conjurar.

### Âncoras

Âncoras não pagam grandezas nem materiais, só o sacrifício escrito na prova. Isso não mudou, então o custo por magnitude não se aplica a elas. Pela fórmula, o Pulso de Proteção pediria energia 11 e hoje custa só a ametista do sacrifício.

## E2.8: custo que mudou depois da inscrição

A inscrição guarda as grandezas e os itens fixos em `program_inscription_cost`, um componente opcional com versão. A tela de recursos compara esse registro com o custo atual, antes de descontos, e mostra o que subiu ou caiu. Sem registro, ou com outra versão, o aviso é neutro. O registro nunca entra na conjuração.

**Talismãs antigos:** continuam carregando, mas guardam a preparação antiga. Se o custo subiu, a conjuração falha por falta de grandeza até o jogador completar os materiais na tela de recursos. Exemplo: uma Resistência antiga precisa de 1 cobre a mais.
