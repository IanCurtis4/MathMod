// Uma magia pronta nova, uma do mod fora da lista, um ritual desligado e uma ruina pequena com outros blocos.
// Copie para kubejs/server_scripts. Os campos estao em docs/KUBEJS.md, "Magias prontas, rituais e ruinas em arquivo".
ServerEvents.generateData('after_mods', event => {
  // Uma magia pronta nova. O comando /mathmod theorem escreve um arquivo assim a partir do talisma na mao.
  event.json('pack:mathmod/theorems/high_hop', {
    schema_version: 1, name: 'Salto do pacote', hint: 'Um salto que so este servidor ensina.', category: 'movement', icon: 'mathmod:push_self',
    program: {
      version: 1, output_node: 'push', budget_limit: 64,
      nodes: [
        { id: 'self', rune: 'mathmod:self_player' },
        { id: 'x', rune: 'mathmod:constant_number', constants: { value: '0' } },
        { id: 'y', rune: 'mathmod:constant_number', constants: { value: '0.5' } },
        { id: 'z', rune: 'mathmod:constant_number', constants: { value: '0' } },
        { id: 'vector', rune: 'mathmod:vector_from_numbers' },
        { id: 'push', rune: 'mathmod:push_self' }
      ],
      edges: [
        { from: 'x', to: 'vector', input: 'x' },
        { from: 'y', to: 'vector', input: 'y' },
        { from: 'z', to: 'vector', input: 'z' },
        { from: 'self', to: 'push', input: 'player' },
        { from: 'vector', to: 'push', input: 'vector' }
      ]
    }
  })
  // Uma do mod que sai da lista. Quem ja a inscreveu continua com ela.
  event.json('mathmod:mathmod/theorems/hop', { schema_version: 1, enabled: false })
  // Um ritual que este servidor nao usa.
  event.json('mathmod:mathmod/rituals/choir', { schema_version: 1, enabled: false })
  // Uma ruina pequena com outros blocos. O bau tambem deve dar os blocos do conserto.
  event.json('mathmod:mathmod/small_ruins/lathe', {
    schema_version: 1,
    blocks: { bricks: 'minecraft:tuff_bricks', wall: 'minecraft:tuff_brick_wall', slab: 'minecraft:tuff_brick_slab' }
  })
})
