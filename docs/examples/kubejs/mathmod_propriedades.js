// Propriedades novas do MathMod, sem codigo. Vale depois de /reload, para todos os jogadores.
// Copie para kubejs/server_scripts. Os campos estao em docs/KUBEJS.md, "Propriedades em arquivo".
// Um efeito do Minecraft, ou de outro mod, que o giz passa a dar.
MathMod.add('pack:properties/feather', {
  way: 'effect', effect: 'minecraft:slow_falling', name: 'Pluma', icon: 'minecraft:feather',
  most: 40, price: { quantity: 'space', per_point: 10 }
})
// Um atributo, que so pode ser lido, na linha de uma lista.
MathMod.add('pack:properties/armor', {
  way: 'attribute', attribute: 'minecraft:generic.armor', name: 'Armadura', icon: 'minecraft:iron_chestplate', most: 20
})
// Uma chave de bloco, que a rede passa a ler e a mudar.
MathMod.add('pack:properties/lamp', {
  way: 'block_state', icon: 'minecraft:redstone_lamp', blocks: 'minecraft:redstone_lamp', state: 'lit', writes: true
})
// Uma do mod, desligada.
MathMod.change('properties/fire', { enabled: false })
