# E6: estruturas

Regras de origem: `docs/W0_WORLD_LAYER_DECISIONS.md` e a E6 do `PLANO_MUNDO_MAGICO.md`.

## Altar da Mesa de demonstração

Uma estrutura não é uma planta fixa. É uma figura construída em volta de um bloco: o jogo confere a simetria, o peso e alguns blocos, e o resto é de quem constrói.

| Nível | O que a Mesa inscreve | O que o altar precisa ter |
|---|---|---|
| Mesa sozinha | Até o Tier II | Nada |
| Tier III | Mais 6 teoremas | Quatro lados iguais e peso 16 |
| Tier IV | Mais 2 teoremas | Quatro lados iguais também no espelho, peso 48, 16 estantes e um Selo recursivo em um Pedestal de testemunho |

- **Só inscrever pede o altar.** Lançar continua livre, e talismãs já inscritos seguem valendo. Isto muda o texto da E6.4 no plano, que também pedia o altar para executar.
- **Quem confere é o servidor**, na hora de inscrever. A tela mostra o último nível que o servidor mandou e se atualiza a cada segundo.

### O que conta

- **Área:** até 4 blocos da Mesa para cada lado, na camada dela e nas quatro acima. É a mesma nos dois níveis. Assim, um altar de Tier IV incompleto continua valendo como Tier III.
- **Em outras dimensões**, a área segue o `range_scale`, como o alcance das magias: 8 blocos no Nether e 2 no End, nunca mais que 8. A altura, o peso, as estantes e o Selo não mudam. No Nether, um altar comum serve, mas nada pode quebrar a simetria até 8 blocos. No End, só vale um altar compacto.
- **Só o tipo do bloco.** A direção, a metade da laje e o que está dentro do bloco não contam para a simetria.
- **Só o que se apoia no chão da Mesa**, bloco a bloco. Lustres e tetos presos por fora da área não contam.
- **Não conta o que não tem corpo** (peso 0 no perfil físico), como tochas, plantas, giz e líquidos.
- **Não conta o terreno**, a tag `mathmod:structure_ground`: pedra natural, terra, areia, cascalho, minérios, magma, folhas, neve e gelo.
- **Não conta a fiação** (E11½), a tag `mathmod:structure_wiring`: comparador e repetidor. O pó de redstone, a alavanca e a tocha já não contavam, porque não têm corpo. Sem isso, um comparador encostado na Âncora quebraria a simetria do altar que ele lê. Desde 27/12/2026, a tag traz também o bloco selado, que está só de passagem (`VERBOS.md`, sexta parte).
- **Peso:** é o do perfil físico de cada bloco, o mesmo que as magias de construto usam. Por isso, blocos de outros mods já valem.

### Simetria

- **Quatro lados iguais:** ao girar um quarto de volta em torno da Mesa, cada bloco cai em outro do mesmo tipo.
- **Também no espelho:** além dos giros, a figura é igual refletida. Um cata-vento passa no Tier III e não passa no IV.
- **O bloco errado:** entre os lugares que deviam ser iguais, vale o tipo que mais aparece. No empate, vale o bloco, e não o vazio.

### O que o jogo mostra

- **Usar a Mesa com a mão vazia** diz até onde ela inscreve e, para o nível seguinte, o que falta: blocos sem par, peso, estantes e Selo. Onde a dimensão muda a área, o aviso diz o nome dela. Os dois lugares errados mais próximos aparecem com nome e posição.
- **No mundo:** o bloco que falta aparece por quatro segundos no lugar dele. O que sobra ou está trocado solta pó vermelho. São até 16 marcas.
- **Na Mesa de Prova:** uma prova acima do altar mostra "Pede altar" no lugar de Inscrever.
- **No manual:** a entrada Altares tem um exemplo de cada nível e um que cabe no End. Eles podem ser projetados no mundo. Um GameTest constrói os três a partir da própria página e confere os níveis.

## Dados

Cada nível é um arquivo em `data/<namespace>/mathmod/structures/`. Um nível novo, ou outro altar para o mesmo nível, não precisa de Java.

```json
{
  "schema_version": 1,
  "core": "mathmod:demonstration_table",
  "level": 4,
  "radius": 4,
  "height": 5,
  "symmetry": "quarter_turns_and_mirrors",
  "mass": 48,
  "blocks": { "#mathmod:altar_archive": 16 },
  "pedestals": { "mathmod:recursive_seal": 1 }
}
```

- `level` de 2 a 4, `radius` de 1 a 8, `height` de 1 a 16. O `radius` é o da Superfície: o jogo o multiplica pelo `range_scale` da dimensão e arredonda, sempre entre 1 e 8.
- `symmetry`: `none`, `half_turn`, `mirror` (leste igual a oeste), `quarter_turns` ou `quarter_turns_and_mirrors`. Sem o campo, nenhuma.
- `blocks` e `pedestals` aceitam um bloco ou item, ou uma tag com `#`. Sem os campos, nada é pedido.
- O nível da Mesa é o do maior arquivo cumprido. Basta um arquivo por nível.
- Um arquivo com campo desconhecido, valor fora do limite ou bloco que não existe é recusado e registrado no log. A última versão válida dele continua valendo. `/reload` aplica os novos.

## Diferenças em relação ao plano

- **Sem cache (E6.3):** a área é lida na hora, 405 blocos na Superfície e 1.445 no Nether. Não há o que invalidar.
- **Sem tolerância (E6.1):** a simetria é exata. O aviso mostra o bloco errado, então uma margem só esconderia o erro.
- **O exemplo do manual não sai do JSON (E6.5):** a regra não descreve uma planta. O GameTest garante que os exemplos cumprem as regras.

## Fica para depois

- Níveis para a Âncora. Por enquanto, a estrutura em volta dela só serve aos rituais (`docs/E7_RITUALS.md`), que não usam o campo `level`.
