// Estruturas, precos e ruinas mudados pelo servidor. Copie para kubejs/server_scripts.
// Diga so o que muda: o resto fica como o MathMod traz. Vale depois de /reload.

// O Torno pede menos peso em uma area maior. O padrao e radius 4 e mass 16.
MathMod.change('structures/lathe', { radius: 5, mass: 8 })

// Uma Cisterna guarda o dobro, e a rede leva o dobro por 1 de Resto. O padrao e 64 e 512.
MathMod.change('remainder', { cistern_capacity: 128, network_items_per_unit: 1024 })

// As Torres ficam maiores, com faixas de ouro. Vale para as que ainda nao nasceram.
MathMod.change('great_ruins/towers', { radius: 30, height: 60, blocks: { accent: 'minecraft:gold_block' } })

// Mais ruinas. Os numeros sao em chunks: o lado do quadrado e a menor distancia. So vale ao reabrir o mundo, em terreno novo.
MathMod.change('ruin_rarity/great_ruins', { spacing: 10, separation: 4 })
MathMod.change('ruin_rarity/small_ruins', { spacing: 8, separation: 3 })
