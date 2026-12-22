# E3: constantes por dimensão

Cada dimensão pode ter um perfil que muda os limites de alcance e proíbe aspectos. Regras de origem: `docs/W0_WORLD_LAYER_DECISIONS.md`, seção 2.

## Formato para packs

Arquivo: `data/<namespace>/mathmod/dimension_constants/<dimensão>.json`. O namespace e o nome formam o id da dimensão. Exemplo para `minecraft:the_nether`, em `data/minecraft/mathmod/dimension_constants/the_nether.json`:

```json
{
  "schema_version": 1,
  "range_scale": 2.0,
  "blocked_aspects": ["aquatic"]
}
```

| Campo | Obrigatório | Valor |
| --- | --- | --- |
| `schema_version` | sim | `1` |
| `range_scale` | não (1.0) | de 0.1 a 4.0; multiplica os limites de alcance |
| `blocked_aspects` | não (vazio) | `aquatic`, `igneous`, `vital`, `spatial`, `umbral`, `kinetic`, `sensory`, `metamagic` |
| `magnitude_scale`, `amplified_aspects`, `weakened_aspects`, `gravity_scale` | não | reservados: aceitos, com aviso no log, sem efeito |

- **Campo desconhecido ou valor inválido:** o arquivo inteiro é recusado, com erro no log que diz o arquivo, o pack e o motivo. As outras dimensões carregam normalmente.
- **Arquivo recusado:** a dimensão mantém o último perfil válido desde que o servidor abriu. Se não houver, segue o Overworld.
- **Dimensão sem arquivo:** segue o Overworld, que é neutro se nenhum pack o mudar.
- **Recarregar:** `/reload` publica os perfis novos e os envia aos jogadores.
- **KubeJS:** arquivos na pasta de dados do KubeJS entram como qualquer datapack. Isso não foi testado com o KubeJS instalado, e não há função própria no script.

## Limites efetivos, em blocos

O valor é base × `range_scale`, nunca acima do teto do servidor.

| Limite | Overworld | Nether | End | Teto |
| --- | --- | --- | --- | --- |
| Raio visual (`raycast_block`) | 32 | 64 | 16 | 64 |
| Blink (`blink_self_to_hit`) | 16 | 32 | 8 | 32 |
| Busca de criaturas | 8 | 16 | 4 | 16 |
| Pulso | 6 | 12 | 3 | 12 |
| Busca de blocos | 5 | 8 (cortado de 10) | 2,5 | 8 |
| Raio de região | 8 | 12 (cortado de 16) | 4 | 12 |
| Lado da caixa | 16 | 24 (cortado de 32) | 8 | 24 |

O perfil muda o máximo permitido, não o número escrito na prova. O raio do sacrifício não muda, nem as durações, forças e quantidades.

## Efeito nos 34 teoremas

- **Overworld:** nada muda.
- **Nether:** nada muda. Todos pedem alcances que já cabiam no limite do Overworld, e nenhuma runa embutida é aquática. Provas próprias que pedem mais alcançam mais.
- **End:** nenhum é proibido; 9 mudam.

| Teorema | No End |
| --- | --- |
| `blink` | mira até 16, mas só salta até cerca de 9 (limite 8 mais 1 de tolerância); espaço cai de 3 para 2 |
| `ore_centroid` | busca de 5 para 2,5 |
| `lift` | busca de 5 para 4 |
| `hostile_lift`, `vector_wave` | busca de 6 para 4 |
| `horizon_ward`, `life_centroid`, `withering_corollary`, `soul_constraint` | busca de 8 para 4 |

## Proibição

A prova que tem uma runa de aspecto proibido falha antes de pagar, desgastar catalisador ou iniciar recarga. A mensagem diz o aspecto, a dimensão e a runa. Basta a runa estar na prova. Âncoras seguem a dimensão onde estão.

As telas do programador e de recursos avisam antes de conjurar. O Livro-Razão mostra a linha da dimensão quando o alcance muda.

## Falta

- `magnitude_scale` e aspectos amplificados ou enfraquecidos.
- Manuscrito sobre constantes locais.
- Runas aquáticas embutidas, sem as quais a proibição do Nether só atinge runas de packs.
