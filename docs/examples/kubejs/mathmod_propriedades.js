// Propriedades novas do MathMod, sem codigo. Vale depois de /reload, para todos os jogadores.
// Copie para kubejs/server_scripts. Os campos estao em docs/KUBEJS.md, "Propriedades em arquivo".
ServerEvents.generateData('after_mods', event => {
  // Um efeito do Minecraft, ou de outro mod, que o giz passa a dar.
  event.json('pack:mathmod/properties/feather', {
    schema_version: 1, way: 'effect', effect: 'minecraft:slow_falling', name: 'Pluma', icon: 'minecraft:feather',
    most: 40, price: { quantity: 'space', per_point: 10 }
  })
  // Um atributo, que so pode ser lido, na linha de uma lista.
  event.json('pack:mathmod/properties/armor', {
    schema_version: 1, way: 'attribute', attribute: 'minecraft:generic.armor', name: 'Armadura', icon: 'minecraft:iron_chestplate', most: 20
  })
  // Uma chave de bloco, que a rede passa a ler e a mudar.
  event.json('pack:mathmod/properties/lamp', {
    schema_version: 1, way: 'block_state', icon: 'minecraft:redstone_lamp', blocks: 'minecraft:redstone_lamp', state: 'lit', writes: true
  })
  // Uma do mod, desligada.
  event.json('mathmod:mathmod/properties/fire', { schema_version: 1, enabled: false })
})
