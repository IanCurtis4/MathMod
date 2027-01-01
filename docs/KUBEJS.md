# MathMod KubeJS Integration

Every startup and server script has the name `MathMod` ready to use. KubeJS stays optional: MathMod still loads when it is not installed.

**Old scripts:** delete the line `const MathMod = Java.loadClass('com.mathmod.kubejs.MathModKubeJS')`. The name is now taken, and with that line KubeJS says `redeclaration of var MathMod` and does not start.

In a server script, two calls change any file of the mod: see "Escrever pouco, com `MathMod.change`".

## Escrever pouco, com `MathMod.change`

Em `kubejs/server_scripts`, fora de qualquer evento. Vale depois de `/reload`.

```js
// Muda só o que está escrito. O resto fica como o MathMod traz.
MathMod.change('structures/lathe', { radius: 5, mass: 8 })
MathMod.change('remainder', { cistern_capacity: 128 })
MathMod.change('runes/blink_self_to_hit', { enabled: false })

// Algo novo, com o nome do seu pacote.
MathMod.add('pack:properties/feather', {
  way: 'effect', effect: 'minecraft:slow_falling', name: 'Pluma', icon: 'minecraft:feather',
  most: 40, price: { quantity: 'space', per_point: 10 }
})
```

- **O nome** é o do arquivo, sem `data/mathmod/mathmod/` e sem `.json`: `prices`, `ranges`, `structures/lathe`, `great_ruins/towers`, `materials/feather`.
- **`schema_version`** não precisa ser escrito.
- **Um grupo** muda campo por campo; **uma lista** é trocada inteira. `null` tira um campo.
- Duas mudanças no mesmo arquivo se somam, na ordem dos scripts.
- **A raridade das ruínas:** `MathMod.change('ruin_rarity/great_ruins', { spacing: 10, separation: 4 })`, e o mesmo com `small_ruins`. Os números são em chunks, e só valem ao reabrir o mundo, em terreno novo.
- Um arquivo escrito com `event.json`, ou um datapack do mundo, vence o que `MathMod.change` escreveu no mesmo lugar.
- Receitas, etiquetas e baús continuam nos eventos do KubeJS. `event.json` também continua valendo.
- Exemplos prontos: `mathmod_numeros.js`, `mathmod_variantes.js` e `mathmod_propriedades.js`, em `docs/examples/kubejs/`.

**O erro diz onde está.** Ele aparece no log e em `/kubejs errors server`, com o arquivo do script, a linha e o campo:

```
errado.js#1: MathMod: structures/lathe: unknown field massa (did you mean mass?)
errado.js#2: MathMod: structures/lateh: there is nothing with this name to change (did you mean structures/lathe?). For something new, use MathMod.add
errado.js#3: MathMod: remainder: cistern_capacity must be between 1 and 1024, got 0
```

O arquivo errado é recusado, e no `/reload` fica o último valor válido. Uma raridade errada nem chega a ser escrita, porque com ela o servidor não abriria. Se ela vier de outro arquivo, o `/reload` avisa no log enquanto o servidor ainda está aberto. Alguns erros só o jogo vê, como um item que não existe: esses aparecem só no log, com o nome do arquivo.

Um erro em um script de inicialização, como uma runa que não existe, impede o jogo de abrir. É regra do KubeJS, e a mensagem diz o arquivo e a linha.

## Progression Status

P4 exposes declarative progression registration. Data-pack definitions replace
KubeJS definitions with the same id, and KubeJS definitions replace built-in
fallbacks. No progression API accepts a callback or mutates one player's
knowledge directly.

P6 adds no new callable API. Its two built-in study chains use this same
surface, so packs may replace their requirements or grants by stable id under
the existing precedence rules.

The future API will accept declarative ids, requirements, grants, material
selectors, counters, and caps. It will not accept arbitrary JavaScript
execution during a cast, manuscript read, login, or knowledge migration.

Materials and runes can also be changed with data files, from a data pack or a
server script. That needs no restart, and every player gets the list of the
server. See "Materiais e runas em arquivo" at the end of this document. The
properties that chalk reads and writes are files too: see "Propriedades em arquivo".
So are the ready-made magics, a switch for each ritual, and the small ruins: see
"Magias prontas, rituais e ruínas em arquivo".

Use this from `kubejs/startup_scripts/mathmod.js`:

```js
MathMod.material('allthemodium', 'allthemodium:allthemodium_ingot', 24, 4)
MathMod.material('source_gem', '#forge:gems/source', 8, 2)
MathMod.setMaterialTranslationKey('source_gem', 'material.example.source_gem')
MathMod.addMaterialAttribute('source_gem', 'stability', 3)

MathMod.setRuneBudget('mathmod:push_self', 8)
MathMod.addRuneAttributeRequirement('mathmod:push_self', 'energy', 2)
MathMod.addRuneMaterialRequirement('mathmod:push_self', '#forge:gems/diamond', 2)
MathMod.clearRuneMaterialRequirements('mathmod:blink_self_to_hit')
MathMod.disableRune('mathmod:raycast_block')

MathMod.setAnchorSacrifice('minecraft:amethyst_shard,#c:gems/amethyst,#forge:gems/amethyst', 1, 2.5)
MathMod.setOfferingSparkDrop('minecraft:glowstone_dust', 1)
MathMod.setWardingPulse(4.0, 0.8)

MathMod.rune('pack:anchor_ping')
  .input('position', 'vec3')
  .output('unit')
  .budgetCost(3)
  .executorKey('debug_marker')
  .register()

MathMod.epiphany('pack:crystalline_resonance')
  .titleKey('epiphany.pack.crystalline_resonance.title')
  .correlation('pack:crystalline_resonance')
  .study('mathmod:amethyst', 2, 3)
  .study('mathmod:allthemodium', 4, 1)
  .grantRune('pack:resonant_projection')
  .register()

MathMod.discovery('pack:surveyors_folio')
  .manuscript('pack:surveyors_folio')
  .titleKey('discovery.pack.surveyors_folio.title')
  .patchouliEntry('pack:lore/surveyors_folio')
  .grantRune('pack:ridge_projection')
  .register()

MathMod.knowledgeAlias(
  'discovery',
  'pack:old_surveyors_folio',
  'pack:surveyors_folio'
)
```

The chalk window learns from each player. The server option `chalk_window.windowLearns` turns that off
(`docs/E5_CHALK_GLYPHS.md`). A rune that an epiphany or a discovery grants also teaches the symbol that looks like it.

### Epiphanies by comparing

`data/<pack>/mathmod/experiences/<name>.json` teaches somebody who does the same magic twice with one thing changed
(`docs/PROGRESSION.md`, "Epiphanies By Comparing"):

```json
{
  "schema_version": 1,
  "title_key": "epiphany.pack.rain.title",
  "changes": "rain",
  "sees": ["strength"],
  "least": 2,
  "teaches": ["sign/rain"]
}
```

- `changes`: the one thing that has to differ. `sees`: what may come out otherwise, any of them. `least`: by how much, for a number.
- `teaches`: pieces of the chalk window: `sign/...`, `verb/...`, `frame/...`, `circle`, `ring`, `join`, `inner`, `turn`.
- Texts: `title_key`, `knowledge.<pack>.route.experience.<name>` (the question) and `knowledge.<pack>.law.experience.<name>`.
- An advancement `<pack>:experience/<name>`, if there is one, is given with it, so a page of a manual can wait for it.
- With one wrong file, the last valid ones stay, all of them. The log says why.

## Item Selectors

Runtime constants that consume items, such as the `item` constant on `mathmod:consume_nearby_item`, accept simple item selectors:

- `minecraft:amethyst_shard`: one exact item id.
- `#c:gems/amethyst`: one item tag.
- `minecraft:amethyst_shard,#c:gems/amethyst,#forge:gems/amethyst`: any selector in a comma-separated list.

The built-in anchor sacrifice presets use the mixed amethyst selector above, so vanilla shards still work while modpacks can provide compatible tagged gems.

The same selector format is used by rune material requirements. Talisman execution checks these requirements before casting and consumes them after a successful survival cast. Creative players do not spend the items. By default, `mathmod:blink_self_to_hit` costs `1x minecraft:ender_pearl`.

In the Resources GUI, a material backed by one exact registered item uses that item's localized client name. Use `setMaterialTranslationKey` for tag selectors, comma-separated alternatives, or any pack-authored group that needs a localized catalog name. A material without a display key, or whose key is missing from the active client language, receives a readable label derived from its id. The catalog is sorted by these active-language names, while activation maps the visible row back to the stable server id. Hover always retains that id and the full selector, so presentation does not hide pack diagnostics.

## Resource Attributes

Requirements and material contributions are measured in 8 quantities. Use these ids in new scripts. The older attribute names are still accepted as aliases:

| Quantity | Accepted older names |
| --- | --- |
| `energy` | `force`, `motion`, `haste`, `transmutation` |
| `inertia` | `mechanical` |
| `space` | `spatial`, `orientation`, `symmetry` |
| `duration` | `continuity` |
| `information` | `sight`, `resonance` |
| `precision` | none |
| `stability` | `binding`, `conservation`, `economy`, `metamagic`, `arcane` |
| `vitality` | `restoration`, `infusion`, `decay`, `soul`, `concealment` |

Aliases are read when a script declares them, and names that share a quantity are added together: a material with `restoration` 3 and `vitality` 1 contributes `vitality` 4. Calling `addMaterialAttribute` again with the same name still replaces that name's amount. Built-in materials are declared with the older names, also in their files, so `addMaterialAttribute('ender_pearl', 'spatial', 5)` replaces the pearl's 3, while `'space'` adds to it.

A name outside this table does not fail. It stays a pack attribute that only matches the same name, counts as magnitude in the Cost Ledger, and is labelled `(pack)` on screen so it is not mistaken for a quantity.

Advanced-mathematics defaults add four specialist mappings: quartz is an information/precision catalyst, copper is a consumed duration witness (redstone also provides duration 1), and lapis lazuli and prismarine crystals are space catalysts. They are tier 2 so older tier-1 recommendations remain stable. Packs may replace all four mappings with the ordinary material API; these vanilla choices are defaults, not hard-coded mathematical semantics or shared lore.

Player-facing surfaces resolve an attribute id through `attribute.mathmod.<id>`. MathMod provides EN/PT-BR translations for the 8 quantities. A pack-defined attribute without a translation receives a readable id-derived fallback, so `ancient_entropy` appears as `Ancient Entropy` instead of raw snake case. A resource pack may define the matching translation key when it needs localized or setting-specific terminology.

## Magnitude Costs

A rune's declared requirements are a floor. The server adds more when the effect is strong: impulse, duration and level, healing, damage over time, search size, and blink distance. The rule follows the rune's `executorKey`, so a pack rune that runs `push_self` pays for speed like the built-in one. Its numbers are in `prices.json`; see "Preços, faixas e trocas em arquivo" below. The rule itself stays in the code.

## Rune Aspects

An aspect says what kind of magic a rune is, separately from what it costs. The known ids are `aquatic`, `igneous`, `vital`, `spatial`, `umbral`, `kinetic`, `sensory`, and `metamagic`. No built-in rune uses `aquatic` or `igneous` yet.

```js
MathMod.rune('pack:tide_mark')
  .input('position', 'vec3')
  .output('unit')
  .executorKey('debug_marker')
  .aspect('aquatic')
  .register()
```

Call `aspect(id)` once per aspect. An unknown id throws while the startup script loads, naming the rune and the known ids. A pack rune also inherits the aspects of the built-in rune that owns its `executorKey`, as it does purity, so a rune that runs `heal_entities_plan` is always `vital`. Aspects have no effect on casting yet; dimensional profiles will use them.

## API

- `material(id, itemOrTag, budgetBonus, tier)`: registers a material definition for future crafting/budget systems.
- `setMaterialTranslationKey(id, translationKey)`: assigns the client translation key used by the material catalog, tooltip, and narration.
- `setMaterialTier(id, tier)`: changes a material tier. Built-in rune tiers use levels 1 through 4. Non-consumed materials lose one unit every 64 uses, or as many as `prices.json` says.
- `addMaterialAttribute(id, attribute, amount)`: adds an abstract attribute contribution to a registered material.
- `setRuneBudget(runeId, budgetCost)`: changes the compile-time budget cost of an existing rune.
- `setRuneTier(runeId, tier)`: changes the tier required by an existing rune.
- `addRuneAttributeRequirement(runeId, attribute, amount)`: adds an abstract attribute requirement to an existing rune.
- `addRuneMaterialRequirement(runeId, itemOrTag, quantity)`: adds a material requirement to a rune definition. Talisman programs consume these requirements when a cast succeeds.
- `clearRuneMaterialRequirements(runeId)`: removes all material requirements from a rune definition.
- `enableRune(runeId)` / `disableRune(runeId)`: toggles an existing rune for validation and GUI use.
- `setAnchorSacrifice(selector, count, radius)`: configures the sacrifice selector used by built-in sacrifice anchor presets.
- `setOfferingSparkDrop(itemId, count)`: configures the item conjured by the Offering Spark preset.
- `setWardingPulse(radius, strength)`: configures the non-player entity push preset.
- `rune(id)`: starts a chainable rune definition builder. Its `aspect(id)` method declares a known aspect. Pack runes cannot declare purity: they inherit the purity (pure, observation, plan or effect) declared by the built-in rune that owns the same executor key. A rune whose executor has no built-in owner is rejected at load time (MR-01).
- `epiphany(id)`: starts a declarative epiphany builder.
- `discovery(id)`: starts a declarative discovery-grant builder.
- `knowledgeAlias(kind, alias, target)`: registers a migration alias for one
  knowledge kind.

Epiphany builder methods:

- `titleKey(key)`
- `correlation(id)`
- `study(materialId, tier, successfulCasts)`
- `grantRune(id)` / `grantTheorem(id)`
- `register()`

Discovery builder methods:

- `manuscript(id)`
- `titleKey(key)`
- `patchouliEntry(id)`
- `grantRune(id)` / `grantTheorem(id)`
- `register()`

Epiphanies require two to eight distinct materials spanning at least two tiers.
Definitions allow one to sixteen grants. Grant references must exist after all
startup scripts have registered their runes. `grantTheorem` currently accepts
theorem ids of the mod, or of a file in `data/<namespace>/mathmod/theorems/`.

## Rune Types

Valid type ids are:

- `unit`
- `bool`
- `number`
- `vec3`
- `vec3_list`
- `entity`
- `entity_list`
- `player`
- `block_pos`
- `block_pos_list`
- `ray_hit`
- `effect_plan`

## Runtime Safety

KubeJS can register and tune definitions, but it does not execute spell logic in the MVP. `executorKey` must point at a Java-side executor supported by MathMod, such as `debug_marker`, `scale_vector`, `raycast_block`, `ray_hit_position`, or `blink_self_to_hit`. Unsupported executor keys can be registered for future planning, but execution will fail until Java implements them.

## Manuscript Display Surface

P4 registers discovery requirements and grants, not complete readable
manuscript display records. P7 now adds callable
`MathMod.manuscript(...)` and `MathMod.tradition(...)` builders for bounded
reader data.

P7 exposes the following entry points:
`tradition(String)`, `manuscript(String)`, and
`manuscriptAlias(int, String, String)`, with chainable declarative builders.
Exact required methods and examples live in
`docs/P7_KUBEJS_MANUSCRIPT_API_CONTRACT.md`.

Declarations are startup-only, freeze before the first manuscript reload, and
are reused unchanged by `/reload`. The precedence is now fixed as
`built-in < KubeJS < data pack`; duplicate KubeJS ids are rejected rather than
resolved by script call order. Builders, registry validation, diagnostics, and
reload candidate assembly are implemented.

The API will not accept JavaScript callbacks, executor keys, commands, grants,
loot mutation, direct talisman writes, or arbitrary code on read. Discovery
grants remain a separate explicit `MathMod.discovery(...)` declaration.

The reference startup script at `docs/examples/kubejs/mathmod_manuscripts.js`
registers one tradition, one manuscript, and a migration alias. Copy it to
`kubejs/startup_scripts` in a modpack and replace the example ids and
translation keys. The surface is declarative: it cannot execute spells, grant
knowledge, mutate loot, or access players and worlds.

## Built-In Alchemical Reagents

MathMod registers these defaults through the same material API available to packs:

| Id | Selector | Consumed | Attributes |
| --- | --- | --- | --- |
| `vital_salt` | `mathmod:vital_salt` | yes | vitality 4 |
| `mercurial_draught` | `mathmod:mercurial_draught` | yes | energy 4 |
| `umbral_powder` | `mathmod:umbral_powder` | yes | vitality 4 |
| `noctilucent_lens` | `mathmod:noctilucent_lens` | no | information 3, precision 1 |
| `grave_salt` | `mathmod:grave_salt` | yes | vitality 4 |
| `binding_resin` | `mathmod:binding_resin` | yes | stability 4, vitality 2 |
| `homuncular_matrix` | `mathmod:homuncular_matrix` | no | vitality 6, stability 2 |
| `axiomatic_ink` | `mathmod:axiomatic_ink` | yes | stability 6 |
| `recursive_seal` | `mathmod:recursive_seal` | no | stability 8 |

Packs may replace these selectors with tags or cross-mod items, change their values, or change consumption. Prefer attribute requirements on alchemical runes over fixed item requirements so alternate material systems remain viable.

KubeJS still does not choose potion effects, attribute ids, durations, target policies, or callbacks. The alchemical executor keys refer to bounded Java implementations documented in `docs/ALCHEMICAL_EFFECTS.md`.

## Materiais e runas em arquivo

Um servidor muda, desliga ou cria materiais e runas com arquivos de dados. Basta o servidor ter o pacote: cada jogador recebe a lista ao entrar e a cada `/reload`, e as telas dele mostram os preços do servidor. Ao sair, ele volta à lista própria.

| Arquivo | Do que trata |
| --- | --- |
| `data/mathmod/mathmod/materials/<nome>.json` | o material `<nome>` do mod |
| `data/<pacote>/mathmod/materials/<nome>.json` | o material `<pacote>:<nome>` |
| `data/mathmod/mathmod/runes/<nome>.json` | a runa `mathmod:<nome>` |
| `data/<pacote>/mathmod/runes/<nome>.json` | a runa `<pacote>:<nome>` |

Os materiais do mod estão em arquivos desse mesmo formato, dentro do `.jar`: servem de exemplo. Com o KubeJS, use `MathMod.change('materials/feather', {...})`.

**Quem vence:** o arquivo vence o script de inicialização, e o script vence o mod. Os arquivos do próprio mod são a base: nunca apagam o que um script mudou.

**O que fica de fora do arquivo fica como estava.** Só `schema_version` é obrigatório. Para desligar algo, basta `{"schema_version": 1, "enabled": false}`.

### Campos de um material

| Campo | O que é |
| --- | --- |
| `schema_version` | sempre 1 |
| `item` | um item, uma tag com `#`, ou vários separados por vírgula. Obrigatório em material novo |
| `quantities` | pontos por grandeza, de 1 a 1000. Troca a lista inteira |
| `budget_bonus` | quanto aumenta o limite da prova, de 0 a 1000 |
| `grade` | o Grau, de 1 a 4 |
| `consumed` | `true` se gasta. Em material novo sem este campo, só o Grau 4 não gasta |
| `name_key` | a chave de tradução do nome |
| `enabled` | `false` tira o material da lista |

Material novo precisa de `item` e de `quantities` ou `budget_bonus`.

### Campos de uma runa

| Campo | O que é |
| --- | --- |
| `schema_version` | sempre 1 |
| `budget_cost` | quanto ela ocupa na prova, de 0 a 128 |
| `grade` | o Grau, de 1 a 4 |
| `materials` | itens fixos: `[{"item": "minecraft:slime_ball", "count": 2}]`. Troca a lista inteira |
| `quantities` | pontos por grandeza. Troca a lista inteira |
| `enabled` | `false` desliga a runa |
| `executor` | só em runa nova, e obrigatório: o que ela faz, entre o que as runas do mod já fazem |
| `inputs`, `output`, `aspects` | só em runa nova, e opcionais. As entradas e a saída têm de ser as da runa do mod que faz o mesmo; os aspectos se somam aos dela |

Uma runa nova usa um `<pacote>` próprio e não leva código. O que uma magia forte cobra a mais (`docs/E2_BALANCE.md`) continua valendo: `quantities` é o mínimo.

### Quando há um erro

O arquivo errado é recusado inteiro, com o nome dele, o campo e o motivo no log. O último valor válido continua; ao ligar o servidor, vale o do script ou o do mod. Um campo que não existe também é erro, e `tier` recebe o aviso de que o nome é `grade`. Um item que não existe é erro; uma tag vazia não é.

São no máximo 512 arquivos de cada tipo. A lista enviada ao jogador cabe em 512 KB; se passar disso, os arquivos são recusados juntos e os últimos válidos continuam.

As 8 grandezas são fechadas. Outro nome é aceito, como nos scripts, mas só paga o que pede o mesmo nome, e o log avisa.

### Runa desligada em magia que já existe

Nada se apaga. O talismã, a Âncora e o círculo ficam como estão, não agem, não cobram, e dizem qual runa o servidor desligou. Um altar aceso espera: não gasta o que já foi pago e volta sozinho. As brocas grandes, a rede de itens e o Torno não usam runas, então desligar uma runa não os para.

### As nove perguntas

1. **Onde se vê primeiro:** na tela de Recursos do talismã e na Mesa de Prova, com os preços do servidor.
2. **Que tradição, que problema:** não se aplica. É configuração do servidor.
3. **Como quebra:** um arquivo errado é recusado com aviso, e nada muda no jogo.
4. **O que o lugar muda:** nada. A lista vale em todas as dimensões; as constantes de cada uma continuam por cima.
5. **O que a acorda:** ligar o servidor e `/reload`.
6. **Quem paga:** quem lança a magia, com os preços novos. O que já foi pago continua valendo.
7. **O que ela diz:** ao jogador, qual runa está desligada; ao dono do servidor, quantos materiais e runas valem e o que foi recusado.
8. **O que a impede:** o limite de arquivos e de tamanho, e o teto da prova, que segue no código.
9. **Um modpack consegue mudar isto:** sim, é para isso. Ficam fechados as 8 grandezas, o que cada runa faz e a cobrança extra das magias fortes.

### Classes

`tables.MaterialEdit` e `tables.RuneEdit` (um arquivo de cada), `tables.MagicTables` (a junção e o que vale agora), `tables.MagicTablesReloadListener` (a leitura), `tables.ShippedMaterials` (os do mod), `tables.TurnedOffRunes` (a runa desligada), `network.MagicTablesPayload` e `network.PickMaterialPayload`. Testes: `MagicTablesTest`, `PricesStayTest` (todos os preços iguais aos de antes) e `MagicTablesGameTests`. Capturas: grupo `tables`.

## Preços, faixas e trocas em arquivo

Três arquivos dizem quanto a magia custa, até onde ela vai e o que o matemágico troca. Como na lista de materiais, basta o servidor ter o pacote: o jogador recebe os números ao entrar e a cada `/reload`, e volta aos próprios ao sair. O preço da tela e o preço cobrado saem do mesmo lugar.

| Arquivo | Do que trata |
| --- | --- |
| `data/mathmod/mathmod/prices.json` | quanto cada coisa custa |
| `data/mathmod/mathmod/ranges.json` | até onde cada coisa vai |
| `data/mathmod/mathmod/mathemagician_trades.json` | as trocas comuns do matemágico |

Com o KubeJS: `MathMod.change('prices', { lathe: { points_per_payment: 8 } })`.

**Quem vence:** vale o arquivo do pacote de cima. Ele não se junta ao de outro pacote. O campo que ele não escreve fica com o valor do mod.

**Quando há um erro:** o arquivo é recusado inteiro, com o nome, o campo e o motivo no log. Os últimos números válidos continuam; ao ligar o servidor, valem os do mod. `prices.json` e `ranges.json` são recusados cada um por si. Um campo que não existe, um texto no lugar de um número e um valor fora de *De* e *Até* são erros.

**Outros preços já têm arquivo próprio:** o Resto, a Proteção, as Câmaras e a rede estão em `remainder.json`; as Cifras, em `ciphers.json`; o ganho da mão livre, em `hand_drawing.json`; os mapas de ruína, em `ruin_map.json`. O preço de uma Cifra vendida fica no arquivo dela, em `world_ciphers`.

### Preços: `prices.json`

| Campo | O que é | No mod | De | Até |
| --- | --- | ---: | ---: | ---: |
| `effect_strength.speed_squared_per_energy` | quadrado da velocidade que 1 de energia paga | 0,55 | 0,05 | 1000 |
| `effect_strength.most_energy` | o máximo de energia de um empurrão | 12 | 1 | 1000 |
| `effect_strength.construct_mass` | massa de um construto lançado (criatura vale 1) | 2 | 0,1 | 1000 |
| `effect_strength.seconds_per_duration` | segundos de efeito por 1 de duração | 30 | 1 | 3600 |
| `effect_strength.most_duration` | o máximo de duração | 8 | 1 | 1000 |
| `effect_strength.healing_per_vitality` | vida curada por 1 de vitalidade | 2 | 0,5 | 1000 |
| `effect_strength.most_healing_vitality` | o máximo de vitalidade de uma cura | 4 | 1 | 1000 |
| `effect_strength.damage_per_vitality` | dano por tempo por 1 de vitalidade | 8 | 0,5 | 1000 |
| `effect_strength.most_damage_vitality` | o máximo de vitalidade de um dano | 8 | 1 | 1000 |
| `effect_strength.creatures_per_information` | criaturas da lista por 1 de informação | 4 | 1 | 1000 |
| `effect_strength.blocks_per_information` | blocos da lista por 1 de informação | 32 | 1 | 1000 |
| `effect_strength.blink_blocks_per_space` | blocos de Blink por 1 de espaço | 4 | 0,5 | 1000 |
| `effect_strength.most_blink_space` | o máximo de espaço de um Blink | 4 | 1 | 1000 |
| `effect_strength.cleansing_vitality` | vitalidade de uma purificação, por alvo | 2 | 1 | 1000 |
| `effect_strength.carved_blocks_per_space` | blocos do sólido por 1 de espaço (Broca de Euclides) | 16 | 0,5 | 1000 |
| `effect_strength.hardness_per_inertia` | dureza por 1 de inércia | 1,5 | 0,1 | 1000 |
| `effect_strength.times_for_two_targets` | vezes o preço de um alvo, para 2 a 4 | 2 | 1 | 100 |
| `effect_strength.times_for_five_targets` | o mesmo, para 5 ou mais. Nunca menos que o anterior | 3 | 1 | 100 |
| `effect_strength.result_growth_per_precision` | quantas vezes o resultado cresce a cada 1 de precisão | 2 | 1,1 | 1000 |
| `effect_strength.most_result_precision` | o máximo de precisão por resultado grande | 8 | 1 | 1000 |
| `seal.space_per_block` | espaço para selar um bloco, cheio ou vazio | 2 | 1 | 1000 |
| `seal.stability_per_block` | estabilidade para selar um bloco | 4 | 1 | 1000 |
| `seal.space_per_carried_block` | espaço a mais por bloco selado que uma linha de giz leva | 1 | 1 | 1000 |
| `talisman_cooldown.base_ticks` | espera entre magias, em ticks (20 por segundo) | 10 | 5 | 12000 |
| `talisman_cooldown.ticks_per_complexity` | ticks a mais por ponto de complexidade | 2 | 0 | 1000 |
| `catalysts.uses_per_unit` | usos até gastar uma unidade. No pedestal, o dobro | 64 | 1 | 10000 |
| `metamagic.parsimony_percent_per_level` | corte da Parcimônia por nível, em % | 25 | 0 | 45 |
| `metamagic.parsimony_from` | a partir de que requisito ela corta | 3 | 2 | 1000 |
| `metamagic.conservation_chance_per_level` | chance da Conservação por nível, de 0 a 1 | 0,15 | 0 | 0,9 |
| `metamagic.most_conservation_chance` | a chance máxima | 0,45 | 0 | 0,9 |
| `chalk.blocks_per_chalk` | blocos de linha que um giz inteiro risca | 256 | 1 | 65536 |
| `chalk.blocks_per_symbol` | blocos de linha que um símbolo gasta | 8 | 1 | 4096 |
| `chalk.blocks_per_sigil` | blocos de linha que um sigilo de coordenada gasta | 8 | 1 | 4096 |
| `chalk.blocks_per_wheel` | blocos de giz que cada roda sobre um contorno gasta, além da curva | 2 | 1 | 4096 |
| `chalk.mineral_blocks_per_strength` | blocos de linha de um giz mineral, por ponto da resistência do material | 8 | 0,1 | 1024 |
| `rituals.altar_lasts_times` | quantas vezes o tempo escrito dura um pagamento do altar | 20 | 1 | 1000 |
| `path.blocks_per_circle` | blocos de linha com a força inteira que custam um círculo, em um caminho | 16 | 1 | 128 |
| `rituals.folded_times` | vezes o preço do ritual, para dobrá-lo em uma Folha | 2 | 1 | 64 |
| `rituals.witness_press_ticks` | ticks da Prensa por item, sozinha | 20 | 5 | 12000 |
| `sun.duration_per_eighth` | duração para levar o sol um oitavo de volta | 4 | 1 | 64 |
| `order.remainder_per_square` | Resto por minuto de um quadrado que mantém a Ordem, vezes o quadrado dos pontos | 1 | 1 | 64 |
| `disc.remainder_per_square` | Resto de uma leva do Disco, vezes o quadrado dos oitavos de Entropia | 1 | 1 | 64 |
| `disc.fuel_per_batch` | itens de combustível por leva | 1 | 1 | 64 |
| `disc.energy_per_batch` | energia por leva, no lugar do combustível | 64000 | 1 | 1000000 |
| `melt.fuel_per_eight` | itens de combustível por 8 lingotes de liga | 1 | 1 | 64 |
| `melt.energy_per_eight` | energia por 8 lingotes, no lugar do combustível | 64000 | 1 | 1000000 |
| `melt.remainder_for_glass` | Resto por 8 lingotes de vidro | 1 | 0 | 1024 |
| `melt.remainder_for_crystal` | Resto por 8 lingotes de cristal | 8 | 0 | 1024 |
| `engine.energy_per_burn_tick` | energia no combustível, por tick que uma fornalha queimaria com ele | 40 | 1 | 1000 |
| `engine.energy_per_remainder` | energia em 1 de Resto, no motor | 64000 | 1 | 10000000 |
| `engine.energy_per_weight_and_block` | energia por bloco de queda, para um peso de 1. Acima de 25, assar de novo a pedra que caiu dá lucro no Nether | 20 | 1 | 10000 |
| `matter.energy_per_weight` | energia de um bloco desfeito ou condensado, para um peso de 1 | 233000 | 1 | 100000000 |
| `circle.energy_per_point` | energia por ponto de uma figura em giz amarelo | 64000 | 1 | 10000000 |
| `heat.energy_per_burn_tick` | energia que deixa uma fornalha acesa por um tick | 40 | 1 | 1000 |
| `beam.energy_per_heart` | energia do feixe por coração | 8000 | 1 | 1000000 |
| `lathe.blocks_per_payment` | blocos do Torno por pagamento | 64 | 1 | 4096 |
| `lathe.points_per_payment` | pontos de Espaço por pagamento | 4 | 1 | 1000 |
| `plotter.blocks_per_payment` | blocos do Plotter por pagamento | 64 | 1 | 4096 |
| `plotter.points_per_payment` | pontos de Espaço por pagamento | 4 | 1 | 1000 |
| `archimedes_drill.blocks_per_payment` | blocos por pagamento | 64 | 1 | 4096 |
| `archimedes_drill.points_per_payment` | Resto por pagamento | 1 | 1 | 1000 |
| `block_haul.blocks_per_payment` | blocos levados por pagamento | 64 | 1 | 4096 |
| `block_haul.points_per_payment` | Resto por pagamento, quando fica um buraco | 1 | 1 | 1000 |
| `block_haul.points_per_payment_with_filling` | Resto por pagamento, quando outro bloco fica no lugar | 5 | 1 | 1000 |
| `block_turn.blocks_per_payment` | blocos transformados no lugar por pagamento | 64 | 1 | 4096 |
| `block_turn.points_per_payment` | Resto por pagamento, ao transformar blocos | 4 | 1 | 1000 |
| `rebound.times_per_payment` | rebotes por pagamento | 16 | 1 | 4096 |
| `rebound.points_per_payment` | Resto por pagamento dos rebotes | 4 | 1 | 1000 |
| `doorway.remainder_to_open` | Resto para abrir um lado de uma passagem | 16 | 1 | 1024 |
| `doorway.passages_per_remainder` | travessias por 1 de Resto | 8 | 1 | 4096 |
| `doorway.passages_for_another_dimension` | quantas travessias conta uma ida a outra dimensão | 4 | 1 | 64 |
| `structure.blocks_per_remainder` | blocos de uma estrutura levados por 1 de Resto | 32 | 0,25 | 4096 |
| `structure.times_outside` | vezes o preço, quando a volta passa por fora do mundo | 2 | 1 | 64 |
| `world.remainder_to_make` | Resto para fazer um mundo próprio | 32 | 0 | 1024 |
| `world.remainder_for_ore` | Resto a mais, quando ele tem minérios. A soma tem que caber em uma Cisterna | 32 | 0 | 1024 |
| `shoal.remainder_per_thing` | Resto por coisa em um baixio, a cada 20 minutos, vezes a energia dela (γ − 1) | 3,66 | 0 | 1024 |
| `riemann_drill.points_per_payment` | Resto por pagamento, na primeira folha | 4 | 1 | 1000 |
| `riemann_drill.seconds_between_payments` | segundos entre dois pagamentos | 8 | 1 | 64 |
| `riemann_drill.times_per_sheet` | vezes o preço da folha anterior | 2 | 1 | 2 |
| `network.haste_times` | vezes o preço de uma frase com Impulso | 2 | 1 | 64 |
| `network.sheet_times` | vezes o preço de uma Folha, comparada ao desenho no chão | 2 | 1 | 64 |
| `network.liquid_per_item` | líquido que custa como um item, em milésimos de balde | 125 | 1 | 8000 |
| `network.energy_per_item` | energia (FE) que custa como um item | 1000 | 1 | 64000 |

### Faixas: `ranges.json`

O teto de cada faixa é fixo no código. O que pesa no servidor, como blocos por segundo, tamanho de listas e a rede, já está no teto: um pacote só pode baixar.

| Campo | O que é | No mod | De | Até |
| --- | --- | ---: | ---: | ---: |
| `push.self` | força em quem lança | 1,5 | 0,05 | 3,75 |
| `push.creatures` | força em criaturas | 1 | 0,05 | 3,75 |
| `push.sung` | força com o Coro Harmônico | 3,75 | 0,05 | 3,75 |
| `sight.raycast` | alcance do Raio | 32 | 1 | 64 |
| `sight.blink` | alcance do Blink | 16 | 1 | 32 |
| `creatures.search_radius` | raio da busca de criaturas | 8 | 1 | 16 |
| `creatures.list` | criaturas por busca | 8 | 1 | 8 |
| `creatures.pulse_radius` | raio do pulso | 6 | 0,5 | 12 |
| `creatures.pulse_strength` | força do pulso | 1,25 | 0,05 | 3,75 |
| `world.for_each_player` | mundos próprios que cada pessoa pode fazer | 2 | 0 | 64 |
| `world.radius` | blocos do meio de um mundo novo até o fim, arredondados para baixo até uma potência de dois | 512 | 64 | 4096 |
| `world.room` | blocos de uma parede à outra de uma sala, quando a peça é o chão. Um número par ganha mais um | 15 | 7 | 63 |
| `path.blocks_until_half` | blocos de linha até a força de um caminho cair à metade | 4 | 1 | 32 |
| `path.stretch_blocks` | blocos de um trecho de caminho, no máximo | 128 | 1 | 128 |
| `path.blocks_ahead` | quantos blocos adiante na linha a *Corda* mira | 3 | 1 | 8 |
| `path.nodes` | nós de um caminho, no máximo | 128 | 0 | 128 |
| `path.mineral_blocks_per_magic` | blocos até a força cair à metade com um giz mineral, por ponto da magia do material | 4 | 0 | 32 |
| `path.mineral_blocks_most` | esses blocos, no máximo | 32 | 1 | 128 |
| `solid_choir.for_each_doubling` | o que cada dobra das vozes de uma peça no ar soma à força de todas | 0,5 | 0 | 4 |
| `solid_choir.most_times` | o maior reforço de um coro da peça no ar | 4 | 1 | 8 |
| `shoal.reach` | raio de um baixio | 8 | 1 | 16 |
| `shoal.things` | coisas que um baixio atrasa por vez | 8 | 1 | 64 |
| `shoal.machines` | máquinas que um baixio atrasa por vez | 8 | 1 | 64 |
| `shoal.slowest_pace` | o ritmo mais lento que uma coisa pode ter, somando todos os baixios | 0,25 | 0,25 | 1 |
| `shoal.fastest_pace` | o ritmo mais rápido de quem recebe o tempo dos outros | 4 | 1 | 16 |
| `shoal.extra_ticks` | tiques a mais por tique, somando todos os baixios do servidor | 64 | 0 | 1024 |
| `blocks.search_radius` | raio da busca de blocos | 5 | 2 | 5 |
| `blocks.list` | blocos por busca | 64 | 16 | 64 |
| `blocks.changed_at_once` | blocos mudados por vez | 128 | 1 | 128 |
| `blocks.hardest` | dureza máxima que uma broca tira, e que se leva a um baú | 5 | 0,5 | 50 |
| `blocks.haul_reach` | alcance de um desenho que leva blocos. O círculo pode pedir menos | 16 | 1 | 16 |
| `blocks.hauled_per_second` | blocos levados por segundo | 16 | 1 | 16 |
| `blocks.turn_reach` | alcance de um desenho que transforma blocos. O círculo pode pedir menos | 16 | 1 | 16 |
| `blocks.turned_per_second` | blocos transformados por segundo | 16 | 1 | 16 |
| `blocks.sealed_carried_at_once` | blocos selados que uma linha de giz leva por vez | 16 | 1 | 64 |
| `blocks.sealed_at_once` | blocos que um quadrado de giz sela por vez | 8 | 1 | 64 |
| `blocks.structure_side` | lado da caixa que uma peça no ar leva | 32 | 1 | 32 |
| `blocks.structure_at_once` | blocos em uma estrutura levada | 4096 | 1 | 32768 |
| `regions.radius` | raio de uma região | 8 | 1 | 8 |
| `regions.box` | lado de uma caixa | 16 | 1 | 16 |
| `regions.sample_points` | amostras por região | 96 | 1 | 96 |
| `regions.least_sample_step` | menor passo entre amostras | 0,5 | 0,5 | 4 |
| `regions.most_sample_step` | maior passo entre amostras | 4 | 0,5 | 4 |
| `effects.healing` | vida curada por vez | 8 | 1 | 40 |
| `effects.beneficial_seconds` | segundos de um efeito bom | 60 | 1 | 3600 |
| `effects.harmful_seconds` | segundos de um efeito hostil | 15 | 1 | 120 |
| `effects.metamagic_seconds` | segundos de Parcimônia e Conservação | 180 | 1 | 3600 |
| `effects.defensive_seconds` | segundos de Resistência e Absorção | 30 | 1 | 600 |
| `effects.level` | nível de um efeito | 3 | 1 | 5 |
| `effects.defensive_level` | nível de Resistência e Absorção | 2 | 1 | 4 |
| `offerings.radius` | distância de uma oferenda | 6 | 0,25 | 16 |
| `offerings.items` | itens por oferenda conjurada | 16 | 1 | 16 |
| `signals.most_seconds` | segundos de um sinal de redstone | 30 | 1 | 600 |
| `signals.circle_seconds` | segundos do sinal de um círculo de giz | 10 | 1 | 600 |
| `great_figures.least_radius` | menor figura grande, do meio ao canto | 12 | 12 | 24 |
| `great_figures.most_radius` | maior figura grande | 24 | 12 | 24 |
| `great_figures.least_arc_radius` | menor arco em pé | 3 | 3 | 8 |
| `great_figures.most_arc_radius` | maior arco em pé | 8 | 3 | 8 |
| `great_figures.reach` | alcance da Proteção e do Nexus | 128 | 16 | 128 |
| `great_figures.spread_creatures` | criaturas que uma Cifra ampliada alcança de uma vez | 32 | 1 | 128 |
| `great_figures.ward_patience_seconds` | segundos para consertar a Proteção | 30 | 5 | 3600 |
| `lathe.blocks_per_second` | blocos por segundo do Torno | 64 | 1 | 64 |
| `plotter.blocks_per_second` | blocos por segundo do Plotter | 16 | 1 | 64 |
| `plotter.longest_row` | barras que contam em cada fileira do Plotter | 64 | 3 | 64 |
| `builders_hand.blocks_per_second` | blocos por segundo da Mão do construtor | 16 | 1 | 64 |
| `builders_hand.reach` | blocos dos olhos até onde ela põe | 32 | 4 | 64 |
| `builders_hand.arc_blocks` | blocos de um arco por uso | 16 | 1 | 64 |
| `tracer.longest_row` | peças que contam em cada fileira do Traçador | 4 | 1 | 8 |
| `tracer.crank_to_anchor` | blocos da Manivela do Traçador até a Âncora | 16 | 4 | 32 |
| `contour.most_wheels` | rodas que cabem em um contorno à mão | 16 | 1 | 16 |
| `folded.altar_reach` | blocos que um altar dobrado alcança | 8 | 1 | 16 |
| `folded.solid_blocks` | blocos da maior peça que cabe em uma Folha | 128 | 1 | 128 |
| `sun.seconds_per_eighth` | segundos que o sol leva em um oitavo de volta | 10 | 1 | 60 |
| `disc.most_entropy` | maior gomo de Entropia, em oitavos | 4 | 1 | 7 |
| `disc.more_per_eighth` | itens a mais por oitavo, em cada 8 | 2 | 1 | 8 |
| `alloy.bond` | parte do caminho até o melhor material, na melhor mistura | 0,5 | 0 | 1 |
| `alloy.crystal_times` | quantas vezes mais um cristal puxa | 1,5 | 1 | 2 |
| `alloy.strength_per_life` | resistência para cada vida de uma liga no pedestal | 2 | 0,1 | 64 |
| `alloy.hardness_per_strength` | dureza do bloco de liga, por resistência | 0,6 | 0 | 10 |
| `alloy_tools.uses` | usos da ferramenta, vezes o quadrado da resistência e a parte que não é frágil | 5 | 0,01 | 100 |
| `alloy_tools.fastest` | velocidade de uma ferramenta sem peso | 9 | 1 | 64 |
| `alloy_tools.slower_per_density` | velocidade a menos por densidade | 0,4 | 0 | 10 |
| `alloy_tools.damage_per_strength` | dano a mais por resistência | 0,25 | 0 | 10 |
| `alloy_tools.enchanting_per_magic` | encanto por magia | 4 | 0 | 64 |
| `alloy_tools.stone_from`, `iron_from`, `diamond_from` | resistência para cavar como pedra, ferro e diamante | 4, 7 e 14 | 0 | 65 |
| `alloy_tools.fireproof_from` | calor a partir do qual a lava não a queima | 10 | 0 | 65 |
| `disc.seconds_per_batch` | segundos entre duas levas | 10 | 1 | 600 |
| `melt.blocks_per_ingot` | blocos do cadinho por lingote | 8 | 0,125 | 512 |
| `melt.seconds_per_eight` | segundos para fundir 8 lingotes | 5 | 1 | 600 |
| `melt.seconds_until_cold` | segundos sem calor ou sem Resto até esfriar | 30 | 1 | 3600 |
| `melt.ingots_per_dot` | lingotes por ponto no canto *Até ter quantos* | 64 | 1 | 4096 |
| `engine.energy_per_second` | o máximo que um motor dá por segundo | 64000 | 1 | 10000000 |
| `engine.usual_heat` | o quente de um combustível que não está no mapa | 5 | 1 | 64 |
| `engine.air_cold` | o frio do ar | 4 | 0 | 64 |
| `engine.nether_air_cold` | o frio do ar onde a água evapora | 6 | 0 | 64 |
| `engine.snow_air_cold` | o calor do ar onde neva | 3 | 0 | 64 |
| `engine.desert_air_cold` | o calor do ar onde nunca chove, como no deserto | 5 | 0 | 64 |
| `order.usual` | a leitura de Ordem de um lugar comum | 4 | 0 | 8 |
| `order.per_resonance` | quanto a ressonância mais forte soma ou tira | 3 | 0 | 8 |
| `order.structure` | quanto uma estrutura antiga soma à Ordem | 2 | 0 | 8 |
| `order.construction` | quanto uma construção com quatro lados iguais soma | 2 | 0 | 8 |
| `order.kept` | pontos de um quadrado que não diz quanto | 2 | 1 | 8 |
| `fall.one_dot_percent` | queda, em %, que dá 1 ponto de apoio. 101 desliga | 50 | 1 | 101 |
| `fall.two_dots_percent` | queda, em %, que dá 2 pontos. 101 desliga | 75 | 1 | 101 |
| `fall.reach` | até quantos blocos a ponta de uma linha lê | 2 | 1 | 4 |
| `engine.fall_blocks` | o poço mais fundo do motor de altura | 64 | 1 | 384 |
| `heat.warmest_place` | o lugar mais quente que conta para um forno com linha de Calor, dos 8 do fogo | 6 | 0 | 7 |
| `heat.energy_per_second` | o máximo que um forno gasta por segundo | 64000 | 1 | 10000000 |
| `beam.blocks_per_dot` | blocos do feixe por ponto do Olhar | 4 | 1 | 8 |
| `beam.hearts_per_second` | corações por segundo, no máximo | 4 | 1 | 20 |
| `beam.turns` | quantas vezes a ametista vira o feixe | 4 | 0 | 8 |
| `accumulator.capacity` | energia que cabe em um Acumulador | 512000 | 1000 | 1000000000 |
| `drills.blocks_per_second` | blocos por segundo da broca de Arquimedes | 16 | 1 | 16 |
| `drills.sheets` | folhas da broca de Riemann | 6 | 1 | 6 |
| `drills.seconds_per_sheet` | segundos por folha | 64 | 64 | 3600 |
| `drills.decide_seconds` | segundos para decidir descer | 30 | 5 | 3600 |
| `drills.grace_seconds` | segundos sem Resto até perder a aposta | 30 | 5 | 3600 |
| `network.errands` | frases por Centro | 64 | 1 | 64 |
| `network.counts_and_judgements` | contas por Centro | 64 | 1 | 64 |
| `network.inventories` | inventários por Centro | 128 | 1 | 128 |
| `network.shared_inventories` | inventários de uma rede unida | 512 | 1 | 512 |
| `network.chambers` | Câmaras por Nexus | 8 | 1 | 8 |
| `network.call_pause_seconds` | segundos que o sino de um Aviso descansa antes de tocar de novo | 10 | 1 | 3600 |
| `network.times_per_call` | vezes que um chamado faz trabalhar um desenho com *Sinal* no meio | 1 | 1 | 60 |
| `instruments.cord` | até quantos blocos o Cordel mede | 64 | 1 | 128 |
| `instruments.lens` | até quantos blocos a Lente de campo mostra setas | 16 | 4 | 16 |
| `instruments.lens_step` | de quantos em quantos blocos há uma seta | 4 | 3 | 16 |
| `instruments.row_guide` | até quantos blocos a régua mostra uma fileira de barras | 128 | 1 | 128 |
| `instruments.blueprint_times` | até quantas vezes maior uma Planta mostra a obra | 4 | 1 | 8 |
| `instruments.case_of_each` | quanto de cada giz cabe em um Estojo | 1024 | 64 | 65536 |

Alguns pares têm ordem: `times_for_two_targets` não passa de `times_for_five_targets`; `push.creatures` não passa de `push.sung`; e o menor não passa do maior nas amostras, nos sinais, nas figuras e nos arcos.

**O que já existe continua:**

- Se um preço sobe, um talismã já inscrito passa a dever mais. Ele diz o que falta e não cobra nada até alguém escolher os materiais de novo, em *Preparar* ou nos Recursos.
- Uma magia inscrita com um número acima da faixa nova ainda funciona. O número é reduzido, e o talismã avisa.
- Uma figura grande ou um arco já de pé continua, mesmo fora do tamanho novo. A faixa só é conferida ao desenhar.
- Uma aposta da broca de Riemann termina com o preço e os prazos com que começou.
- Um catalisador já gasto além da duração nova perde uma unidade no próximo uso, e não mais.

### Trocas: `mathemagician_trades.json`

A lista do pacote vale no lugar da lista do mod, inteira. Uma lista vazia, `[]`, tira todas as trocas comuns. Manuscritos, Cifras e mapas não passam por aqui.

| Campo | O que é |
| --- | --- |
| `level` | nível do aldeão, de 1 a 5 |
| `asks` | o que ele pede: `{"item": "minecraft:emerald", "count": 2}`. Sem `count`, é 1 |
| `gives` | o que ele dá: uma lista de 1 a 32. Com mais de um, cada aldeão fica com um deles |
| `max_uses` | quantas vezes antes de repor |
| `villager_xp` | quanto o aldeão aprende |
| `price_multiplier` | quanto o preço reage à procura. Sem ele, 0,05 |
| `without_trades` | `true` para valer mesmo com as trocas desligadas na configuração do servidor |

São até 64 trocas, e o jogo sorteia duas por nível. Um item que não existe, ou uma pilha maior do que ele permite, recusa o arquivo. Um aldeão que já oferece algo continua a oferecê-lo; a lista nova vale para níveis e aldeões novos.

### O que ficou fechado

| O que | Por quê |
| --- | --- |
| subir listas, blocos por segundo, amostras, rede e folhas | é o que protege o servidor |
| figuras fora de 12 a 24 e arcos fora de 3 a 8 | os desenhos, as telas e os mundos salvos contam com esse espaço |
| metade do desgaste no pedestal | o talismã de quem joga já guarda meios usos |
| tamanho de Câmaras, do Rol e das listas | os itens e nomes já salvos precisam caber |
| quanto o chão multiplica (4 por bloco no altar, 8 na Triangulação) | é a leitura do desenho |
| níveis de Parcimônia (2) | com mais, algo sairia de graça |
| os números escritos nas magias prontas | são exemplos de prova, e o script de inicialização já muda os das Âncoras |

### As nove perguntas

1. **Onde se vê primeiro:** na Mesa de Prova, na tela de Recursos, na tela da Âncora e na troca com o matemágico.
2. **Que tradição, que problema:** não se aplica. É configuração do servidor.
3. **Como quebra:** um arquivo errado é recusado com aviso, e o jogo segue com os últimos números.
4. **O que o lugar muda:** nada aqui. As constantes da dimensão continuam multiplicando o alcance.
5. **O que a acorda:** ligar o servidor e `/reload`.
6. **De onde vem o pagamento:** de onde já vinha. Só a quantia muda, e o que já foi pago continua valendo.
7. **O que ela diz:** ao jogador, os números novos nas telas; ao dono do servidor, no log, cada número diferente do mod e o que foi recusado.
8. **O que a impede:** os tetos fixos. Nenhum preço chega a zero.
9. **Um modpack consegue mudar isto:** sim, é para isso.

### Classes

`tables.Prices` e `tables.Ranges` (os campos e os limites), `tables.Balance` (o que vale agora), `tables.BalanceReloadListener`, `tables.TradeList`, `tables.TradeReloadListener` e `network.BalancePayload`. Testes: `BalanceTest`, `TradeListTest`, `BalanceGameTests` e `WorldCipherGameTests`. Capturas: grupo `balance`.

## Propriedades em arquivo

Uma propriedade é algo que a magia lê e escreve em uma criatura ou em um bloco. `docs/VERBOS.md` diz como o giz as usa. Um arquivo novo cria uma, sem código, e vale para todos os jogadores depois de `/reload`.

| Arquivo | Do que trata |
| --- | --- |
| `data/mathmod/mathmod/properties/<nome>.json` | uma do mod: `wound`, `fire`, `breath`, `growth` ou `crop` |
| `data/<pacote>/mathmod/properties/<nome>.json` | a propriedade `<pacote>:<nome>` |

Com o KubeJS: `MathMod.add('pack:properties/feather', {...})`. Um exemplo pronto está em `docs/examples/kubejs/mathmod_propriedades.js`.

O arquivo de um pacote vale no lugar do arquivo do mod, inteiro.

| Campo | O que é |
| --- | --- |
| `schema_version` | sempre 1 |
| `way` | o jeito de ler e escrever, na tabela abaixo. Obrigatório |
| `icon` | o item que serve de símbolo. Obrigatório |
| `name` | uma chave de tradução, ou o próprio nome. Sem ele, a chave é `property.<pacote>.<nome>` |
| `most` | quanto valem 8 pontos |
| `price` | `{"quantity": "space", "per_point": 10}`: a grandeza que paga, uma das 8, e quanto cada ponto paga |
| `enabled` | `false` desliga |

| `way` | Lê | Escreve | `most` | Outros campos |
| --- | --- | --- | --- | --- |
| `effect` | 8 com o efeito, 0 sem ele | dá o efeito | segundos, até 600; até 120 se fere | `effect`; `most_level`, de 1 a 5; `harms` |
| `wound` | a vida que falta | tira vida | vida, até 40 | |
| `fire` | quanto ainda queima | põe fogo | segundos, até 120 | |
| `air` | o ar | devolve ar | segundos, até 600 | |
| `growth` | a idade | deixa um filhote mais velho | segundos, até 1200 | |
| `attribute` | o valor do atributo | nada | o valor que se lê como 8 | `attribute`. Sem `price` |
| `block_state` | o que o bloco mostra | a chave do bloco, se `writes` for `true` | não tem | `blocks`, um bloco ou uma tag com `#`; `state`; `writes`. Sem `price` |

`writes` só vale para chaves, porque a rede não cobra por elas: `open`, `lit`, `powered`, `enabled`, `active`, `working`, `running`, `crafting`, `triggered`, `note`, `delay`, `mode`, `inverted` e `locked`.

**Quando há um erro:** o arquivo é recusado inteiro, com o nome, o campo e o motivo no log, e a última versão válida continua. Um efeito, um atributo ou um item que não existe também é erro. São no máximo 256 propriedades.

**O que fica fechado:** o que fere nunca alcança pessoas, e um efeito que o Minecraft chama de prejudicial fere mesmo com `harms: false`. Os tetos acima estão no código, e nada é de graça.

**Se uma propriedade sai do servidor,** o que já foi desenhado ou guardado com ela fica, não age, não cobra, e diz qual falta.

## Magias prontas, rituais e ruínas em arquivo

Vale para todos os jogadores depois de `/reload`. As ruínas mudam só em terreno novo.

| Arquivo | Do que trata |
| --- | --- |
| `data/mathmod/mathmod/theorems/<nome>.json` | uma magia pronta do mod, como `hop` |
| `data/<pacote>/mathmod/theorems/<nome>.json` | uma magia pronta nova, `<pacote>:<nome>` |
| `data/mathmod/mathmod/rituals/<nome>.json` | se um ritual funciona |
| `data/mathmod/mathmod/small_ruins/<nome>.json` | os blocos e o baú de uma ruína pequena |

Um exemplo com os três está em `docs/examples/kubejs/mathmod_variantes.js`.

### Magias prontas

São as da lista da Mesa de Demonstração e do giz. **Não escreva o programa à mão:** inscreva a magia em um talismã, segure-o e use `/mathmod theorem`, que pede permissão de administrador. O comando copia o arquivo inteiro.

| Campo | O que é |
| --- | --- |
| `schema_version` | sempre 1 |
| `enabled` | `false` tira da lista |
| `name`, `hint` | uma chave de tradução, ou o próprio texto. Uma nova precisa de `name` |
| `category` | `movement`, `sensing`, `control`, `alchemy` ou `metamagic` |
| `tradition` | `convergent_exercise`, `horizon_measurers`, `gatherers_of_means`, `horizon_boundary_synthesis`, `horizon_means_synthesis`, `compounders_of_correspondence` ou `keepers_of_the_remainder` |
| `formula`, `short_formula` | o texto que se lê na lista. Sem ele, o mod escreve um a partir do programa |
| `icon` | uma runa do mod |
| `program` | o que ela faz. Uma nova precisa dele |

- **O que falta fica como no mod,** em uma magia do mod.
- **O preço não está no arquivo:** ele vem das runas. O limite e o Grau também, e a magia passa pelo mesmo exame de uma inscrita à mão.
- **Tirar da lista não tira de ninguém.** Quem já inscreveu continua com ela. Para proibir o que ela faz, desligue a runa.
- **Uma epifania pode ensinar** uma magia de pacote, pelo identificador dela.
- São no máximo 256 arquivos, e 512 KB somando o que vai aos jogadores. Uma magia sempre fica na lista.

### Rituais

O arquivo só tem `schema_version` e `enabled`. Os nomes são `correspondence`, `network`, `triangulation`, `choir`, `gnomon`, `sun` (a hora do dia), `lathe`, `ward`, `nexus`, `drill` (Arquimedes), `descent` (Riemann), `melting` (cadinho), `spread` (Cifra ampliada), `chamber`, `block_haul` (levar blocos), `block_turn` (transformar blocos), `doorway` (passagens), `structure` (levar uma estrutura) `shoal` (baixios), `world` (mundo próprio) `solid_choir` (coro da peça no ar), `rebound` (traços que devolvem) e `plotter` (erguer uma Planta).

- **Facilitadores,** como o Plotter e o Traçador de bolso, têm também uma opção no arquivo do servidor, `helpers.helpersWork`: `EARNED` (quem tem a epifania), `NEVER` ou `FREE` (`docs/PLOTTER.md`). A Mão do construtor segue a mesma opção, e pede uma obra inteira do Plotter (`docs/MAO.md`). O nome `tracer` em `rituals/` desliga o Traçador de blocos e o de bolso.
- **Desligado,** a Âncora diz qual é, não cobra e não age. O que estava aceso espera, sem gastar nada, e volta quando o ritual voltar.
- **Uma Câmara com itens** continua a abrir, para ninguém perder nada.
- **No guia,** a lição continua, com um aviso de que aqui o ritual não age.
- **A ruína pequena de um ritual desligado** deixa de aparecer em terreno novo. O santuário de aldeia continua a aparecer.

### Ruínas pequenas

Os nomes são os dos seis rituais pequenos, de `correspondence` a `lathe`.

| Campo | O que é |
| --- | --- |
| `enabled` | `false`: ela não aparece em terreno novo, nem nos mapas |
| `blocks` | `bricks`, `carved`, `accent`, `worn` e `cracked`: blocos inteiros, firmes, que não caem nem guardam itens. `wall`: um muro. `slab`: uma laje. `sign`: uma placa de chão. Só o nome do bloco, sem estado |
| `chest` | o nome de uma tabela de itens |

- **Mude também o baú.** Ele traz os blocos do conserto, e os do mod não combinariam com os novos.
- **Os blocos precisam caber na estrutura do ritual,** em `data/mathmod/mathmod/structures/`. Se não couberem, a ruína aparece, mas não se conserta.
- **Santuários de aldeia e a casa-prova** guardam os blocos do mod.
- Uma ruína que já começou a nascer termina com a regra que tinha.
- As cinco gigantes têm `enabled` no arquivo delas: veja `docs/E11M_GREAT_RUINS.md`.

**Quando há um erro:** o arquivo é recusado inteiro, com o nome e o motivo no log, e a última versão válida continua.

## O que o Selo aceita (27/12/2026)

O Selo fecha um baú ou uma máquina com tudo dentro: veja a quinta parte de `docs/VERBOS.md`. O servidor decide o que ele aceita, nesta ordem:

| Onde | O que faz |
| --- | --- |
| etiqueta de bloco `mathmod:seal_refused` | nunca é selado. Já traz geradores, camas, placas e o baú do Ender |
| etiqueta comum `c:relocation_not_supported` | também é recusada, como em outros mods |
| etiqueta de bloco `mathmod:seal_allowed` | é aceito, mesmo que pareça um cano ou seja de um mod da lista |
| `sealAcceptsOnlyAllowed`, no arquivo do servidor | `true`: só o que tem `mathmod:seal_allowed` |
| `sealRefusedMods`, no arquivo do servidor | nomes de mods inteiros. Começa com `ae2`, `create`, `immersiveengineering` e `refinedstorage` |
| etiqueta de bloco `mathmod:world_ground` | de que um mundo próprio pode ser feito |
| etiqueta de bloco `mathmod:world_ores` | os minérios de um mundo próprio |
| etiqueta de bloco `mathmod:moves_with_structures` | não é selado sozinho, mas vai com uma estrutura inteira. Já traz placas, camas, estandartes e cabeças |
| etiqueta de bloco `mathmod:structure_refused` | impede que a estrutura vá. Já traz portais e geradores |
| etiqueta de bloco `mathmod:keeps_its_time` | máquinas que nunca mudam de ritmo. Já traz os geradores de monstros, os pistões em movimento e os portais do End |
| etiqueta de criatura `mathmod:keeps_its_time` | nunca muda de ritmo em um baixio. Já traz os chefes |

- **Fechado no código:** o que não guarda nada, o que está trancado, metade de um bloco, peças do MathMod, um selo dentro de outro, e mais de 1 MB de dados em um bloco.
- **O preço** está em `prices.json`. Para tirar a magia, desligue a runa `mathmod:seal_block`. Para que o giz não sele vários de uma vez, desligue `mathmod:seal_blocks`. Para que ele não leve blocos selados, desligue `mathmod:carry_sealed`.
- **Quem já tem um bloco selado** continua a abri-lo, mesmo que a regra mude.

## O que o Disco purifica, e o que a Borra envelhece (28/12/2026)

Veja a terceira parte de `docs/E15_MATERIA_ENERGIA_TEMPO.md`.

| Onde | O que faz |
| --- | --- |
| etiqueta comum de item `c:raw_materials` | só o que está nela é purificado, e só se uma fornalha fizer algo dela |
| etiqueta de item `mathmod:not_purified` | nunca é purificado. Vem vazia |
| etiqueta de item `mathmod:disc_fuel` | o que aquece uma leva do Disco e o cadinho. Vem com `#minecraft:coals` |
| mapa de dados de atributo `mathmod:aspect_in_hand` | o que o aspecto de uma ferramenta de liga dá na mão: `aspect`, `amount` e `operation`, por atributo do jogo |
| receita do tipo `mathmod:alloy_shaped` | igual a `minecraft:crafting_shaped`, mas pede que toda a liga seja a mesma e a passa ao resultado |
| mapa de dados de item `mathmod:material_sheet` | a ficha de cada material que funde, por item ou etiqueta: `density`, `strength`, `brittleness`, `elasticity`, `heat`, `magic`, `color` (`"#rrggbb"`) e, se quiser, `aspect` |
| etiqueta de bloco `mathmod:beam_passes` | o que o feixe atravessa. Vem com os vidros |
| etiqueta de bloco `mathmod:beam_turns` | o que vira o feixe. Vem com a ametista |
| `data/mathmod/data_maps/item/fuel_heat.json` | o quente de cada combustível do motor, de 0 a 64 |
| `data/mathmod/data_maps/block/engine_cold.json` | o frio de cada bloco encostado no motor, de 0 a 64. Também é o que *Calor* lê nele |
| `data/mathmod/data_maps/block/fall_wear.json` | o bloco que sobra depois de uma queda no motor de altura. Sem linha, o bloco se perde, e um círculo de blocos também |
| `data/mathmod/data_maps/block/remake_order.json` | os blocos que se condensam de energia, e o Resto da raridade de cada um, de 1 a 1024. O jogo soma sozinho a magia e a energia a mais que o bloco poderia dar. Receitas de máquinas de outros mods não entram nessa soma |
| `data/mathmod/data_maps/block/block_heat.json` | o calor de cada bloco quente que *Calor* lê, de 0 a 64 |
| `data/mathmod/data_maps/block/block_order.json` | a Ordem que um bloco diz por si, como o Monte de Borra, de 0 a 64 |
| `data/mathmod/tags/worldgen/structure/ordered.json` | as estruturas do mundo que somam à Ordem |
| `data/mathmod/mathmod/structures/order.json` | o que conta como construção em volta: raio, altura, simetria e peso |
| `data/mathmod/data_maps/block/dregs_aging.json` | o que a Borra faz de cada bloco: `dry` longe da água, `wet` perto dela. Um dos dois basta |

- **O que sai** é a receita de fornalha do item bruto. Mude a receita, e o Disco muda junto.
- **O cobre** segue o mapa `neoforge:oxidizables`, então o cobre de outros mods também envelhece.
- **Cuidado com voltas:** se algo transforma lingotes em matéria bruta outra vez, ponha essa matéria em `mathmod:not_purified`. Sem isso, o Disco multiplica sem fim.
