# E3: constantes por dimensão

Cada dimensão pode ter um perfil que multiplica o alcance das magias e proíbe aspectos. Regras de origem: `docs/W0_WORLD_LAYER_DECISIONS.md`, seção 2.

## Formato para packs

Arquivo: `data/<namespace>/mathmod/dimension_constants/<dimensão>.json`. O namespace e o nome formam o id da dimensão. Exemplo para `minecraft:the_nether`, em `data/minecraft/mathmod/dimension_constants/the_nether.json`:

```json
{
  "schema_version": 1,
  "range_scale": 2.0,
  "blocked_aspects": ["aquatic"],
  "amplified_aspects": {"igneous": 1.5, "umbral": 1.5}
}
```

| Campo | Obrigatório | Valor |
| --- | --- | --- |
| `schema_version` | sim | `1` |
| `range_scale` | não (1.0) | de 0.1 a 4.0; multiplica o alcance escrito e os limites de alcance |
| `blocked_aspects` | não (vazio) | `aquatic`, `igneous`, `vital`, `spatial`, `umbral`, `kinetic`, `sensory`, `metamagic` |
| `magnitude_scale` | não (1.0) | de 0.1 a 4.0; multiplica a força de toda magia |
| `amplified_aspects` | não (vazio) | aspecto e número, acima de 1 e até 4.0 |
| `weakened_aspects` | não (vazio) | aspecto e número, de 0.1 até abaixo de 1. Um aspecto não pode estar nos dois |
| `gravity_scale` | não | reservado: aceito, com aviso no log, sem efeito |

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
| Área do altar, para cada lado da Mesa | 4 | 8 | 2 | 8 |

## Alcance escrito

O `range_scale` também multiplica o alcance escrito na prova, uma vez por runa: raio visual, busca de criaturas, busca de blocos e pulso. O resultado fica sob o limite da tabela. Exemplo: uma busca de 5 blocos vira 10 no Nether, mas a de blocos para em 8.

- **Blink:** não tem alcance próprio. Segue o raio visual, que já foi multiplicado, e só tem o limite de distância.
- **Tamanho não é alcance:** esferas, caixas, construtos e sólidos de revolução não crescem. Só o limite deles muda.
- **Sem mudança:** raio do sacrifício, durações, forças, quantidades e número de alvos.
- **Alcance calculado:** se a prova mede uma distância no mundo e a usa como alcance, a runa que a recebe também multiplica.
- **Custo:** segue o alcance escrito e é igual em todas as dimensões.
- **Prova guardada:** não é reescrita. O programador mostra os números originais.
- **Âncoras:** seguem a mesma regra, na dimensão onde estão.

O Livro-Razão mostra, sem custo, o alcance escrito e o local. Um alcance calculado a partir do mundo só é conhecido ao conjurar e não aparece.

## Força

A força de uma runa aqui é `magnitude_scale` vezes o número de cada aspecto dela, de 0,1 a 4.

- **Muda:** o tamanho de um empurrão ou lançamento, a cura, quanto tempo um estado dura, e quanto uma ficha escreve (ou por quanto tempo). O feixe segue o aspecto *Ígneo*: mais corações pela mesma energia.
- **Não muda:** preço, nível de um estado, número de alvos e tamanho de regiões. Os máximos do servidor continuam valendo, e um corte aparece como sempre.
- **Altar aceso:** renova o estado antes de acabar, então ali a duração é a escrita.
- **Padrão:** no Nether, *Ígneo* e *Umbral* ×1,5. No End, *Cinético* ×1,5 e *Vital* ×0,5. Os números são escolha nossa e um pack os muda. O W0 dava *Espacial* como exemplo para o End, mas nenhuma runa espacial tem força, só alcance.
- **Onde se vê:** no programador, na tela de recursos e na tela da Âncora, na linha "Força aqui". A maquete já mostra o empurrão com ela.

## Efeito nos 36 teoremas

Nenhum é proibido e nenhum muda de custo. No Overworld nada muda. Estes 12 mudam de alcance, em blocos (a força está na seção anterior):

| Teorema | Overworld | Nether | End |
| --- | --- | --- | --- |
| `blink` | 12 | 24 | 6 |
| `ray_marker` | 16 | 32 | 8 |
| `euclidean_bore` (alcance do olhar) | 8 | 16 | 4 |
| `seal` (alcance do olhar) | 5 | 10 | 2,5 |
| `ore_centroid` | 5 | 8 (teto; o dobro seria 10) | 2,5 |
| `lift` | 5 | 10 | 2,5 |
| `hostile_lift`, `vector_wave` | 6 | 12 | 3 |
| `horizon_ward`, `life_centroid`, `withering_corollary`, `soul_constraint` | 8 | 16 | 4 |

No End a Broca de Euclides é recusada: o túnel de 6 blocos passa do raio de região de lá, que é 4. Nada é gasto.

## Riscos conhecidos

- **Blink e lava:** o raio visual atravessa lava, mas o Blink recusa um destino em que o corpo do jogador toque lava, em qualquer dimensão e mesmo com resistência ao fogo. A checagem usa a tag de fluido `minecraft:lava` e vem antes de pagar ou aplicar efeitos.
- **Blink e outros perigos:** ar acima da lava, fogo e bloco de magma são aceitos. O jogador pode cair, pegar fogo ou se queimar.
- **Buscas maiores:** alcançam mais criaturas, inclusive neutras, dentro do mesmo número máximo de alvos.

## Proibição

A prova que tem uma runa de aspecto proibido falha antes de pagar, desgastar catalisador ou iniciar recarga. A mensagem diz o aspecto, a dimensão e a runa. Basta a runa estar na prova. Âncoras seguem a dimensão onde estão.

As telas do programador e de recursos avisam antes de conjurar. O Livro-Razão mostra a linha da dimensão quando o multiplicador não é 1.

## Falta

- Manuscrito sobre constantes locais.
- Runas aquáticas embutidas, sem as quais a proibição do Nether só atinge runas de packs.
