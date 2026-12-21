# E1.3: impacto das 8 grandezas nos 34 teoremas

Gerado em 21/12/2026, comparando o código antes e depois da fusão. Nenhum valor foi alterado: cada requisito novo é a soma dos antigos que caem na mesma grandeza.

## O que decidir

1. **Recomendação automática, já corrigida.** Logo após a fusão, provas simples passaram a recomendar `allthemodium`, de outro mod. Agora só entram materiais do Minecraft e do MathMod, a menos que eles não cubram a prova. Em empate, vale o material declarado com o mesmo nome antigo da runa: a cura recomenda Sal Vital. Os 34 teoremas têm cobertura sem outros mods.
2. **Um Selo Recursivo paga a Parcimônia sem ser consumido.** Antes, ela gastava 2 Tintas Axiomáticas. A `conservation_lemma` caiu de 2 selos para 1.
3. **A Parcimônia desconta menos.** O desconto é por atributo. Onde dois atributos viraram um, ele vale uma vez só: a própria Parcimônia ia de 4 + 4 para 3 + 3 e agora vai de 8 para 7. Também afeta `quarter_turn`, `vital_infusion`, `conservation_lemma` e `cavalieri_projectile`.
4. **Dois nomes fora da tabela original, já decididos:** `mechanical` → inertia e `transmutation` → energy. Nenhum teorema exige inertia hoje.

**Atualização da E2 (21/12/2026).** Os itens 2 e 3 descrevem o estado logo após a E1.3. Agora o selo perde 1 unidade a cada 64 usos, e a Parcimônia desconta 25% por nível em requisitos de 3 ou mais. Os tiers também mudaram. Ver `docs/E2_BALANCE.md`.

## Requisitos e novos pagantes

"Também paga agora" lista os materiais embutidos que não tinham nenhum dos atributos antigos daquela grandeza. Eles contribuem com a grandeza, mas o tier exigido continua valendo: sal tumular, por exemplo, cobre a vitalidade de `vital_infusion`, mas não o tier 3. Em `blink`, `cleansing_proposition`, `resistance_lemma` e `absorption_mantle`, o item fixo já cobre as grandezas listadas, então nada muda na prática. O mesmo vale para a energia de `lift`, `hostile_lift`, `vector_wave` e `horizon_ward`, já coberta pela ametista fixa.

| Teorema | Antes | Depois | Também paga agora |
| --- | --- | --- | --- |
| `hop`, `dash`, `arc_leap`, `recoil`, `right_angle`, `planar_dash`, `oblique_leap`, `factored_leap` | motion 1 | energy 1 | energy: allthemodium, amethyst, iron, mercurial_draught, steel |
| `harmonic_step` | motion 1, resonance 2 | energy 1, information 2 | energy: allthemodium, amethyst, iron, mercurial_draught, steel; information: arcane_essence, lapis, noctilucent_lens, redstone |
| `orthogonal_step` | motion 1, orientation 1 | energy 1, space 1 | energy: allthemodium, amethyst, iron, mercurial_draught, steel; space: allthemodium, arcane_essence, ender_pearl, lapis, osmium |
| `quarter_turn` | motion 1, orientation 1, symmetry 2 | energy 1, space 3 | energy: allthemodium, amethyst, iron, mercurial_draught, steel; space: allthemodium, arcane_essence, ender_pearl, osmium |
| `quadrature_leap` | continuity 2, motion 1, precision 1, resonance 3 | duration 2, energy 1, information 3, precision 1 | energy: allthemodium, amethyst, iron, mercurial_draught, steel; information: arcane_essence, lapis, noctilucent_lens, redstone |
| `blink` | precision 1, spatial 2 | precision 1, space 2 | space: lapis |
| `ray_marker` | precision 1 | precision 1 | — |
| `ore_centroid`, `life_centroid` | information 1 | information 1 | information: noctilucent_lens, quartz |
| `lift`, `hostile_lift`, `vector_wave`, `horizon_ward` | force 2, information 1 | energy 2, information 1 | energy: feather, mercurial_draught; information: noctilucent_lens, quartz |
| `restoration_equation`, `cleansing_proposition` | restoration 2 | vitality 2 | vitality: binding_resin, grave_salt, homuncular_matrix, umbral_powder |
| `resistance_lemma` | stability 2, vitality 3 | stability 2, vitality 3 | stability: amethyst, arcane_essence, axiomatic_ink; vitality: binding_resin, grave_salt, umbral_powder |
| `absorption_mantle` | stability 2, vitality 4 | stability 2, vitality 4 | stability: amethyst, arcane_essence, axiomatic_ink; vitality: binding_resin, grave_salt, umbral_powder |
| `mercurial_step` | haste 2 | energy 2 | energy: allthemodium, amethyst, feather, iron, steel |
| `umbral_veil` | concealment 2 | vitality 2 | vitality: binding_resin, grave_salt, homuncular_matrix, vital_salt |
| `noctilucent_sight` | sight 2 | information 2 | information: arcane_essence, lapis, quartz, redstone |
| `withering_corollary` | decay 2, information 1 | information 1, vitality 2 | information: noctilucent_lens, quartz; vitality: binding_resin, homuncular_matrix, vital_salt |
| `soul_constraint` | binding 2, information 1, soul 1 | information 1, stability 2, vitality 1 | information: noctilucent_lens, quartz; stability: allthemodium, amethyst, arcane_essence, axiomatic_ink, bronze, diamond, homuncular_matrix, osmium, recursive_seal, steel; vitality: homuncular_matrix, umbral_powder, vital_salt |
| `vital_infusion` | infusion 2, vitality 2 | vitality 4 | vitality: binding_resin, grave_salt, umbral_powder |
| `alchemical_mantle` | haste 2, sight 2, stability 1 | energy 2, information 2, stability 1 | energy: allthemodium, amethyst, feather, iron, steel; information: arcane_essence, lapis, quartz, redstone; stability: amethyst, arcane_essence, axiomatic_ink |
| `axiom_of_parsimony` | economy 4, metamagic 4 | stability 8 | stability: allthemodium, amethyst, arcane_essence, binding_resin, bronze, diamond, homuncular_matrix, osmium, steel |
| `conservation_lemma` | conservation 4, metamagic 4 | stability 8 | stability: allthemodium, amethyst, arcane_essence, binding_resin, bronze, diamond, homuncular_matrix, osmium, steel |
| `cavalieri_projectile` | motion 2, orientation 2, precision 3, spatial 6 | energy 2, precision 3, space 8 | energy: allthemodium, amethyst, iron, mercurial_draught, steel; space: lapis |

## Recomendações automáticas que mudaram

"Antes" é o código anterior à fusão; "Agora" inclui a correção do item 1. O item fixo de cada teorema não aparece aqui.

| Teorema | Antes | Agora |
| --- | --- | --- |
| `quarter_turn` | feather ×1, lapis ×1, prismarine ×1 | feather ×1, prismarine ×1 |
| `quadrature_leap` | copper ×1, feather ×1, quartz ×2 | copper ×1, feather ×1, noctilucent_lens ×1 |
| `blink` | tin ×1 | amethyst ×1 |
| `alchemical_mantle` | binding_resin ×1, mercurial_draught ×1, noctilucent_lens ×1 | amethyst ×1, binding_resin ×1, noctilucent_lens ×1 |
| `axiom_of_parsimony` | axiomatic_ink ×2 | recursive_seal ×1 |
| `conservation_lemma` | recursive_seal ×2 | recursive_seal ×1 |
| `cavalieri_projectile` | allthemodium ×1, feather ×2, osmium ×1, prismarine ×1 | amethyst ×1, diamond ×1, prismarine ×3 |

As outras 27 recomendações são iguais às de antes da fusão.
