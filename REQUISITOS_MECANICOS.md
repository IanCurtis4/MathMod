# MathMod — Requisitos mecânicos faltantes

**Gerado em:** 06/12/2026, a partir do código da `0.2.0-beta.1` (`runes/`, `program/`, `physics/`, `field/`, `language/`) e dos contratos em `docs/`.
**Status:** proposta para discussão (decisão 1 da §8 já tomada). Nada aqui altera código nem substitui contratos. Onde houver conflito, `docs/MATHMOD_PRODUCT_ARCHITECTURE_DELIVERY_SOURCE_OF_TRUTH.md` continua sendo a autoridade.
**Complementa:** `COMPILADO_E_TODO.md` (inventário e TODO geral). Este documento trata só da **mecânica**: o que a linguagem consegue observar e afetar, quanto isso custa e onde estão os limites.

---

## 1. Resumo em cinco linhas

1. A linguagem é forte em **cálculo puro** (escalares, vetores, regiões, grupo cíclico), mas **enxerga pouco do mundo** e **age sobre ele de quase uma forma só**: impulso instantâneo e efeitos de poção vanilla.
2. As propriedades físicas que o P11 já calcula (densidade, massa, resistência, elasticidade, resistência térmica e mágica) **não são observáveis por nenhuma runa**. A física existe por baixo, mas o jogador não consegue usá-la numa prova.
3. O custo hoje tem **cinco moedas** (orçamento, itens fixos, ~30 atributos, tier, sobretaxa de precisão) **sem um modelo único que explique o porquê**. E ele **não cresce com a magnitude do efeito**: curar 1 ou 8 corações, empurrar 0,1 ou 1,5 bloco, 1 ou 8 alvos custam o mesmo.
4. Os limites são **constantes Java invisíveis** (`ProgramExecutionPolicy`), e o executor **satura em silêncio** (há 23 `clamp`/`Math.min` em `ProgramExecutor` e `ProgramExecutionResult` não informa nenhum). O jogador não sabe que bateu no teto.
5. Proposta: (a) um **Livro-Razão de Custo** com quatro eixos explícitos; (b) **envelopes de limite declarativos e visíveis**, sem saturação silenciosa; (c) **seis domínios novos** que dão controle sobre a física do mundo reaproveitando o que já existe (P11, P13, P15, F0).

---

## 2. Diagnóstico: o que a linguagem cobre hoje

### 2.1 Mapa de domínios (95 runas)

| Domínio | O que existe | Pureza |
|---|---|---|
| Escalares | +, −, ×, ÷, clamp, round, abs, min/max, pow, sqrt, log, exp, atan2, lerp, sin, cos, select | Pura |
| Vetores e referenciais | construir, somar, escalar, normalizar, ponto, vetorial, projeção, reflexão, distância, referencial do jogador | Pura (o referencial é observação) |
| Grupo cíclico | elemento, composição, inverso, rotação em Y | Pura |
| Regiões | esfera, caixa, união, interseção, diferença, sólido de revolução, contém, amostrar | Pura |
| Campos | densidade de vida, campo ambiental, projeção de canal, gradiente | Observação |
| Cálculo numérico | diferença finita e Simpson **sobre números já calculados** | Pura |
| Coleções | entidades e blocos próximos, filtros, mais próximos/distantes, posições, velocidades, soma, média, máximo, contagem | Observação + pura |
| Construtos (P8/P11) | materializar, comprimir, girar, lançar, preencher região | Efeito |
| Movimento próprio | blink, push_self | Efeito |
| Planos de efeito | empurrar, curar, purificar, resistência, absorção, velocidade, invisibilidade, visão noturna, wither, vínculo de alma, infusão vital, parcimônia, conservação, combinar, executar | Efeito |
| Mundo diverso | consumir item, gerar item, pulso, redstone da âncora, levantamento dimensional, marcador | Efeito |

### 2.2 Lacunas de observação (o que a prova não consegue "ler")

| # | Lacuna | Evidência |
|---|---|---|
| O1 | Entidade só expõe **posição e velocidade**. Não há massa, vida, fração de vida, tipo/tag, tamanho da hitbox, se está no chão, se está pegando fogo. | `entity_positions`, `entity_velocities` são as únicas leituras de `ENTITY_LIST` |
| O2 | Bloco só expõe **posição**. O perfil físico do P11 (`density`, `physicalMass`, `structuralStrength`, `brittleness`, `elasticity`, `thermalResistance`, `magicalResistance`) não tem runa de leitura. | `BlockPhysicalProfile` é usado só internamente por construtos |
| O3 | Nenhuma leitura de **ambiente local**: nível de luz, hora do dia, chuva/trovão, fluido presente, temperatura do bioma, sinal de redstone recebido pela âncora. | ausência no `BuiltInRunes` |
| O4 | Construto (`CONSTRUCT_BODY`) **não é inspecionável**: não dá para ler massa, centro de massa, inércia ou energia de um corpo antes de lançá-lo, embora `InertiaTensor` e `MassPoint` existam. | `physics/` |
| O5 | Cálculo não opera sobre **funções**: `finite_difference` e `simpson_integral` recebem os valores prontos. Derivar "a densidade ao longo do olhar" exige montar a amostragem à mão. | assinatura das runas |

### 2.3 Lacunas de ação (o que a prova não consegue "fazer")

| # | Lacuna | Consequência |
|---|---|---|
| A1 | Todo controle físico é **impulso instantâneo** (Δv aplicado uma vez). Não existe força sustentada, aceleração, amortecimento, gravidade local, atrito ou ricochete. | Não dá para "flutuar 3 s", "frear uma queda", "orbitar" ou "pousar suave" sem poção vanilla. |
| A2 | A "alquimia" é um **embrulho de efeitos vanilla** com magnitude própria (duração e nível). A matemática da prova pouco muda o resultado além desses dois números. | Fica perto do anti-objetivo 1 do documento-fonte ("nomes acadêmicos escondendo feitiços fixos"). |
| A3 | Não há **campos vetoriais** como valor (P15 planejado). Gradiente devolve um vetor num ponto, não um campo aplicável a vários alvos. | Atração, repulsão, vórtice e magnetismo não são expressáveis. |
| A4 | Não há **mutação de bloco** além de preencher (P14 planejado). | Esperado e correto até o P14 fechar. |
| A5 | Não há **energia, calor, luz ou fluidos** como grandezas manipuláveis. | Domínios inteiros de física ausentes. |
| A6 | Decisão é só `number_select`. `BOOL` quase não tem produtores nem consumidores; não há `Option`/`Result` para "lista vazia" ou "raio não acertou". | Provas não conseguem ter caminho alternativo seguro. |

### 2.4 Inconsistências encontradas no código (corrigir independentemente)

- **Pureza inferida errada.** `RunePurity.infer` devolve `EFFECT` para qualquer chave que não esteja nas listas. Por isso `region_union`, `region_intersection`, `region_difference` e `solid_of_revolution` (geometria pura) e `environmental_field`, `project_environmental_channel` (observação) são classificadas como **EFFECT**. Isso aparece errado no inspetor e impede o uso dessas runas dentro de lambdas do L0. Sugestão: declarar a pureza explicitamente em cada runa e fazer o bootstrap **falhar** se uma runa ficar sem pureza declarada, em vez de cair em `EFFECT`.
- **Saturação silenciosa.** Os tetos de `ProgramExecutionPolicy` são aplicados por `clamp` dentro do executor, e o resultado não carrega nenhuma informação de que o valor foi cortado.
- **Custo cego à magnitude.** `ResultMagnitudeCosts` só cobra precisão para resultados escalares não lineares. Duração, nível, número de alvos, comprimento do impulso e quantidade curada não entram no custo.
- **Taxonomia de atributos misturada.** São 31 nomes. Alguns são grandezas (`spatial`, `precision`, `information`, `force`, `motion`), outros são sabores de efeito (`haste`, `sight`, `concealment`, `decay`, `soul`). O jogador não tem como deduzir o que um material "vale".

---

## 3. Modelo explícito de custos: o Livro-Razão de Custo

### 3.1 Princípio

> **Calcular é barato, observar custa, agir custa mais, e agir com mais força custa proporcionalmente mais.**
> Todo custo é conhecido **antes** da inscrição, é monotônico na magnitude declarada e é explicável linha a linha.

Isso já está escrito no roadmap (§5 de `MATHEMATICAL_GAMEPLAY_ROADMAP.md`) e no P14/P15 ("custo monotônico"), mas não está implementado como um modelo único.

### 3.2 Quatro eixos (substituem as cinco moedas soltas)

| Eixo | Pergunta que responde | De onde vem | Quem paga |
|---|---|---|---|
| **Complexidade** | "Quão grande é a prova?" | soma de `budgetCost` dos nós (já existe) | capacidade do portador (talismã/âncora) + catalisadores com `budgetBonus` |
| **Trabalho** | "Quanto o mundo precisa ser consultado?" | consultas, pontos amostrados, alvos máximos, iterações; sempre o **limite declarado**, não o observado (regra que o L0 já usa para coleções) | atributo `informação` |
| **Magnitude** | "Quanta mudança o efeito causa?" | função monotônica do efeito: energia de impulso (½·m·Δv² em faixas), duração × nível, vida curada, blocos alterados | atributos de grandeza (§3.3), pagos por testemunhas consumidas |
| **Precisão** | "Quão exato o cálculo precisa ser?" | sobretaxa logarítmica (já existe), passo de amostragem, iterações de solver | atributo `precisão` |

**Tier e Disciplina não são custo, são autorização.** Eles dizem *se* uma operação pode entrar na prova, não *quanto* ela custa. A UI deve mostrá-los separados.

### 3.3 Taxonomia de atributos consolidada (proposta)

Reduzir os 31 atributos a **8 grandezas**, mantendo os nomes antigos como **aliases com migração** (exigência de identidade estável):

| Grandeza | Absorve os atributos atuais | Paga |
|---|---|---|
| `energia` | force, motion, haste | impulsos, velocidade, lançamentos |
| `inércia` | (novo) | mover massa, frear, gravidade local |
| `espaço` | spatial, orientation, symmetry | regiões, blink, raios, referenciais |
| `duração` | continuity | qualquer efeito que dura ticks |
| `informação` | information, sight, resonance | consultas, amostras, sensoriamento |
| `precisão` | precision | cálculo não linear, passos finos |
| `estabilidade` | stability, binding, conservation, economy, metamagic, arcane | combinar planos, metamagia, vínculos |
| `vitalidade` | vitality, restoration, infusion, decay, soul, concealment | efeitos sobre seres vivos |

Os sabores (veneno, invisibilidade, alma) viram **tags de aspecto** do material, úteis para descoberta e lore, mas o pagamento é sempre em grandeza. Isso faz um material ser legível: "Mercurial Draught = 4 energia + 1 precisão".

### 3.4 Fórmulas de magnitude (ponto de partida para balanceamento)

Todas em faixas inteiras, com teto, calculadas pelo servidor sobre o **máximo declarado**:

```text
impulso      : energia  = faixa( Σ_alvos  m_alvo · |Δv|² / 2 )      m de entidade em faixas (O1)
duração      : duração  = ceil( ticks / 100 ) · (nível + 1)
cura         : vitalidade = ceil( vida / 2 )
alvos        : informação += ceil( alvos_máx / 4 )
amostragem   : informação += ceil( pontos_máx / 32 )
blocos (P14) : inércia  = Σ faixa( resistência_estrutural )  ;  espaço += candidatos / 16
```

O valor exato importa menos que três propriedades: **monotonicidade**, **teto** e **explicabilidade** (cada parcela vira uma linha no Livro-Razão).

### 3.5 Conservação como desconto (conceito novo, encaixa na lore)

Efeitos que **transferem** em vez de **criar** pagam menos. Exemplo: um plano que tira momento de uma entidade e entrega a outra (`transfer_momentum`) cobra só a diferença líquida de energia. A Convergência diz que o mundo responde a relações válidas; uma relação conservativa é "mais válida". Isso dá ao jogador uma razão matemática real para preferir uma prova a outra, que é exatamente o critério de aceite do Epic 19 ("entender por que uma é mais barata").

### 3.6 Política de falha (já prevista, falta formalizar no Livro-Razão)

- Falha **antes** de qualquer efeito: nada é consumido.
- Falha **depois** de efeito parcial: consome proporcional ao que foi comprometido e o recibo diz isso.
- Resultado vazio (raio não acertou, nenhum alvo): decisão explícita por runa entre "falha sem custo" e "sucesso vazio com custo de observação". Hoje não há regra declarada.

---

## 4. Modelo explícito de limites: envelopes

### 4.1 Três camadas

| Camada | Exemplos atuais | Proposta |
|---|---|---|
| **Estrutural da prova** | 64 nós, 128 arestas, orçamento ≤ 128; fonte: 256 nós, 16 binders, 64 aplicações, 4.096 passos | manter; expor na UI como "capacidade do papel" |
| **Envelope da runa** | alcance de raio 32, blink 16, consulta de alvos raio 8 e 8 alvos, blocos raio 5 e 64, região raio 8 / caixa 16, cura 8, duração 60 s/15 s/180 s, nível 2 | mover de constantes Java para dado declarativo **somente leitura no servidor** (`mathmod/limits/*.json`, com o mesmo pipeline de snapshot e last-known-good do P11/P13) e sincronizar para o cliente **apenas para exibição** |
| **Do portador** | talismã vs âncora (âncora não mira jogador) | explicitar: cada portador tem orçamento, alcance máximo, eixos permitidos e se pode ser autônomo |

### 4.2 Regras novas

- **MR-L1 Sem saturação silenciosa.** Se um valor de entrada pode ultrapassar o envelope, o validador emite um aviso de *saturação* no plano ("o impulso pedido é 2,3; o teto é 1,5; será usado 1,5"). Se ultrapassar em tempo de execução, o recibo lista cada corte.
- **MR-L2 Envelope é parte da assinatura da runa.** Cada parâmetro numérico de uma runa de efeito ou observação declara `[mín, máx, unidade]`. O inspetor mostra isso como faixa.
- **MR-L3 Custo usa o envelope declarado.** Quando um valor só é conhecido em tempo de execução (por exemplo, número de entidades), o custo é cobrado pelo máximo do envelope, como o L0 já faz com coleções.
- **MR-L4 Limites admin são diferentes de limites de jogo.** Modpacks podem baixar tetos por dado; aumentar acima do teto de segurança exige config de servidor e é registrado.

---

## 5. Domínios novos propostos

Todos respeitam as invariantes: efeito explícito e terminal, servidor decide, tudo limitado, sem mutação de terreno antes do P14, ambiente não paga custo, e cada primitiva serve a mais de uma prova.

### D1 — Observação física (pré-requisito de quase tudo) · 🔴

Runas de leitura, todas `OBSERVATION`, com envelope e custo de informação:

- `entity_mass(entities) → NUMBER_LIST` (volume da hitbox × densidade por tag, em faixas, mesmo espírito do P11)
- `entity_health_fraction`, `entity_tags` → filtro por tag, `entity_on_ground`
- `block_profile(pos) → PHYSICAL_PROFILE` e acessores (`density`, `strength`, `elasticity`, `thermal`, `magical`)
- `body_mass`, `body_center`, `body_inertia` para `CONSTRUCT_BODY`
- `local_light`, `time_of_day` (ângulo, liga com sin/cos), `weather_state`, `fluid_at`, `biome_temperature`, `anchor_redstone_input`

Provas que isso destrava: empurrar com Δv proporcional à massa (Física), escolher alvo por tag (controle), prever ricochete de construto com elasticidade, magia que muda com o dia.

### D2 — Dinâmica sustentada · 🟠

Novo tipo `FORCE_PLAN`: uma aceleração aplicada a alvos por N ticks **pré-calculados no cast**. O programa roda uma vez; o servidor só aplica o cronograma. Isso **não** é um programa temporal (fora do escopo da 1.0), é um efeito com duração, como uma poção.

- `constant_acceleration(entities, vec, ticks)` → flutuar, cair devagar, empurrar contínuo
- `damping(entities, coef, ticks)` → frear, pousar suave
- `local_gravity(region, factor, ticks)` → gravidade escalada dentro da região (só entidades, nunca blocos)
- `restitution(body, e)` → construto que ricocheteia usando a elasticidade do P11

Limites: duração ≤ 10 s, aceleração por tick limitada, alvos ≤ envelope, cancelado ao descarregar chunk, nunca empurra jogador alheio sem regra de PvP explícita.

### D3 — Campos vetoriais (P15-A antecipado e generalizado) · 🟠

Tipo `VECTOR_FIELD` com `radial_potential`, `negative_gradient`, `field_add`, `field_scale`, `field_clamp`, `divergence`, `curl`, `sample_vector_field` e `impulse_from_field` / `force_from_field` (usa D2). É a forma "matemática de verdade" de controlar a física: gravidade, magnetismo e vórtice deixam de ser feitiços e viram campos que o jogador compõe. Os teoremas *Gravitational Well*, *Ferric Recall* e *Divergent Pulse* já estão desenhados no P15.

### D4 — Energia e calor · 🟢

- Grandeza `ENERGY` com unidade (liga com D7).
- Leitura: `biome_temperature`, `thermal_resistance` do bloco.
- Ação não destrutiva primeiro: apagar/acender fogo em **entidades**, aquecer/esfriar entidades (congelamento vanilla). Derreter gelo, solidificar água e acender blocos são mutações e ficam para o P14.

### D5 — Óptica e raios · 🟢

- `raycast_reflect(ray, max_bounces ≤ 4)` reaproveita `vector_reflect`: o raio quica em superfícies, permitindo blink "em volta de quinas" e sensoriamento indireto.
- `local_light` (D1) + `light_plan` transitório (entidade de luz temporária, sem bloco).
- Interferência com sin/cos para padrões de amostragem.

### D6 — Decisão e falha segura · 🔴

Fecha a lacuna A6 e é pré-requisito do F0:

- Comparadores `less`, `greater`, `approx_equal` → `BOOL`; `and`, `or`, `not`.
- `select<T>(cond, a, b)` genérico (hoje só para números).
- Tipos `OPTION<T>` com `or_else`, para "nenhum alvo" e "raio não acertou" sem falhar o cast inteiro.
- Tudo puro, sem custo de magnitude.

### D7 — Unidades no tipo (anotação opcional primeiro) · 🟠

Comprimento, tempo, massa, velocidade, aceleração, energia. Primeiro como **anotação** que gera aviso ("somou velocidade com posição"), depois como regra. É o que liga D1–D4 ao Livro-Razão: a energia de um impulso passa a ser calculável a partir dos tipos.

### D8 — Álgebra linear e solucionador limitado · 🟢

Já listados no COMPILADO (§6.1 e §6.2): `matrix3`, `apply_affine`, passo de Newton com N ≤ 8 iterações cobradas em precisão. Servem a: espelhar construtos, mudar referencial de dash, prever ponto de queda.

### Explicitamente fora (e por quê)

| Ideia | Motivo |
|---|---|
| Alterar tick rate, gravidade global ou clima global | afeta todos os jogadores; só como comando admin. Exceção, de 27/12/2026: o baixio temporal (`docs/E13_DIMENSOES.md`), que é local, tem preço e teto, e nunca muda o ritmo de uma pessoa |
| Teleporte entre dimensões | força carregamento de chunk |
| Programas que reexecutam a cada tick | "programas temporais" fora da 1.0 |
| Acelerar random tick (crescer plantas) | possível no futuro, mas é mutação de bloco; depende do P14 |
| Explosões | só como P15-B sobre P14, nunca executor próprio |

---

## 6. Requisitos numerados

| ID | Requisito | Prioridade | Depende de |
|---|---|---|---|
| MR-01 | Pureza declarada explicitamente em toda runa; bootstrap falha se faltar. Corrigir as 6 runas classificadas errado. | 🔴 | — |
| MR-02 | `ProgramExecutionResult` carrega lista de saturações; validador emite aviso de saturação estática. | 🔴 | — |
| MR-03 | Envelopes de runa declarativos (`mathmod/limits`), snapshot no servidor, cópia de exibição no cliente. | 🟠 | MR-02 |
| MR-04 | Livro-Razão de Custo com os 4 eixos; cada linha com origem (nó, parâmetro, fórmula). | 🔴 | — |
| MR-05 | Custo de magnitude para impulso, duração/nível, cura e número de alvos. **Decidido (06/12): vale também para os 34 teoremas existentes**, que serão rebalanceados com tabela antes/depois. | 🟠 | MR-04, D1 |
| MR-06 | Consolidar atributos em 8 grandezas com aliases e migração versionada. | 🟠 | MR-04 |
| MR-07 | Política de falha declarada por runa (vazio = falha sem custo ou sucesso com custo de observação). | 🟠 | MR-04 |
| MR-08 | D1 Observação física de entidades, blocos, construtos e ambiente. | 🔴 | — |
| MR-09 | D6 Comparadores, booleanos, `select` genérico e `OPTION`. | 🔴 | — |
| MR-10 | D2 `FORCE_PLAN` com duração limitada e cronograma pré-calculado. | 🟠 | MR-04, MR-08 |
| MR-11 | D3 `VECTOR_FIELD` e operadores (P15-A). | 🟠 | MR-10 |
| MR-12 | D7 Anotação de unidades. | 🟠 | MR-08 |
| MR-13 | Desconto de conservação para planos de transferência. | 🟢 | MR-05 |
| MR-14 | D4, D5, D8. | 🟢 | MR-08, MR-12 |

Ordem sugerida: **MR-01 e MR-02** (correções pequenas e seguras) → **MR-04 + MR-08 + MR-09** (base) → MR-05/06/07 (balanço) → MR-10/11 (física do mundo) → o resto. Encaixa no plano atual: MR-01/02 podem entrar ainda na 0.2.x; MR-04 cabe na 0.3.0 ("matemática inspecionável"); MR-09 é pré-requisito do F0 (0.8.0) e pode ser antecipado.

---

## 7. O que a nova UI precisa expor (para a thread de UI/UX)

1. **Livro-Razão por nó e total.** Para qualquer nó: complexidade, trabalho, magnitude e precisão, com a fórmula que gerou cada número. Total no topo, com o que falta destacado.
2. **Faixas de envelope.** Todo parâmetro numérico aparece como valor dentro de `[mín, máx, unidade]`. Quando passa do teto, a faixa mostra saturação antes do cast.
3. **Separar "posso?" de "quanto custa?".** Tier, Disciplina e portador como bloqueios (cadeado), custo como medidor. Hoje os dois aparecem misturados.
4. **Selo de pureza e tipo em cada runa** (pura, observação, efeito), confiável depois do MR-01. É o que ensina a regra "efeitos no fim".
5. **Prévia do plano de efeito** antes de inscrever: quais alvos, qual magnitude, por quanto tempo, quanto vai ser consumido, e o que acontece se não houver alvo.
6. **Leitura de material em grandezas** ("4 energia + 1 precisão") e conversão do que está no inventário para o que falta.
7. **Mapa de capacidades.** Uma tela que mostra os domínios (D1–D8) e quais runas o jogador já tem, quais estão bloqueadas e por quê. Responde "o que é possível fazer" sem ler o manual.
8. **Recibo pós-cast.** O que foi consumido, o que saturou, o que falhou, em linguagem do jogador.
9. **Comparação de provas.** Duas provas equivalentes lado a lado com o Livro-Razão de cada uma (critério do Epic 19).

---

## 8. Decisões abertas para o João

1. ~~Custo por magnitude (MR-05): rebalancear os teoremas existentes ou só runas novas?~~ **Decidido em 06/12/2026: vale para os 34 teoremas existentes também.** Consequências: (a) cada teorema ganha uma linha numa tabela de rebalanceamento (custo antigo, custo novo, motivo); (b) talismãs já inscritos continuam válidos, mas passam a exigir o custo novo no próximo cast, e a UI precisa avisar a diferença ("este teorema ficou mais caro/barato desde a inscrição"); (c) os GameTests de custo dos teoremas precisam ser atualizados junto.
2. **Consolidar atributos (MR-06)** é mudança de dados para modpacks (KubeJS). Fazer antes da 1.0, quando ainda é barato, ou manter os 31 nomes?
3. **Dinâmica sustentada (D2)**: efeito com duração pré-calculada é aceitável dentro da regra "sem programas temporais"? A leitura deste documento é que sim, porque o programa roda uma vez.
4. **Prioridade entre domínios**: a sugestão é D1 + D6 primeiro (base), depois D2 + D3 (física do mundo). Se a prioridade for "sentir controle sobre a física" o mais cedo possível, dá para fazer D1 mínimo (massa de entidade) + D2 já na próxima fatia.
