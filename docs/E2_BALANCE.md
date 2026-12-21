# E2: balanceamento, primeira metade

21/12/2026. Cobre E2.1 a E2.6 e a análise da E2.9. O custo por magnitude (E2.7 e E2.8) fica para outra rodada.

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

Uma estrela do Nether faz 1 selo, que paga **64** conjurações. A receita do selo também usa 4 fragmentos de eco, 2 ouros e 2 pérolas. As mesmas 64 conjurações custam 128 tintas sem Parcimônia ativa: 64 receitas, com 64 sopros do dragão e 64 fragmentos de eco. Com Parcimônia I sempre ativa a partir da segunda conjuração, são 65 tintas, ou 33 receitas.

**Recomendação:** manter o selo como está. Ele agora tem custo finito e exige derrotar um Wither, enquanto a tinta serve de entrada barata. O selo gasta 16 vezes menos fragmentos de eco que a tinta sem desconto, então vale rever se eco for o recurso escasso. Nesse caso, a opção mais simples é baixar a estabilidade do selo de 8 para 6: a primeira conjuração passaria a usar 2 selos. Nenhum valor foi alterado.
