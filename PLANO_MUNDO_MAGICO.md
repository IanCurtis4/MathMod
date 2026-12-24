# MathMod — Plano: magia no mundo

**Gerado em:** 19/12/2026. **Status:** plano aprovado. E0 concluída em 19/12/2026 (registro em `docs/W0_WORLD_LAYER_DECISIONS.md`); nenhum código alterado.
**Base:** análise [MathMod: magia no mundo, não só no talismã](https://claude.ai/artifact/WoQcuEm9FaFcFz6pcrp9So), `REQUISITOS_MECANICOS.md` e `COMPILADO_E_TODO.md`. Onde houver conflito, os contratos em `docs/` continuam valendo até a etapa E0 atualizá-los.

## Decisões tomadas em 19/12/2026

1. **Regra de design aprovada:** o talismã diz *o quê*; o lugar diz *quanto, onde e por quanto tempo*. Efeitos pessoais, curtos e fracos ficam no talismã. Área, duração longa, autonomia e tiers III e IV exigem estrutura.
   - **Ressalva do autor: constantes físicas por dimensão.** Cada dimensão tem suas próprias constantes. O alcance das magias é maior no Nether e menor no End. Outras regras seguem o tema (por exemplo, magias de água não funcionam no Nether). Ver etapa E3.
2. **Exceção à invariante 9 aprovada:** o ambiente pode **gerar recurso** do mod, por meio de blocos dedicados e com taxa limitada. Valores ambientais lidos *dentro de uma prova* continuam sendo observação e não pagam custo diretamente. Ver E0.2 e E4.5.
3. **Correções de balanceamento B1 a B6 esperam o Livro-Razão** (MR-04). Entram junto com o custo por magnitude (MR-05). Ver E2.

## Visão das etapas

| Etapa | O que entrega | Depende de | Versão-alvo |
|---|---|---|---|
| E0 ✅ | Contratos atualizados com as decisões acima (`docs/W0_WORLD_LAYER_DECISIONS.md`) | — | feito |
| E1 | Livro-Razão de Custo + 8 grandezas + tags de aspecto | MR-01, MR-02 | 0.3.0 |
| E2 | Balanceamento: B1–B6 e custo por magnitude | E1 | 0.3.0 |
| E3 | Constantes dimensionais | E1 (linha no Livro-Razão) | 0.3.x |
| E4 | Blocos mágicos: Mesa, Pedestal, Cisterna do Resto, Prensa, Gnômon | E1 | 0.3.x–0.4.0 |
| E5 | Glifos de giz no chão | E4.1 | 0.4.x |
| E6 | Motor de estruturas multibloco + tiers por estrutura | E4 | 0.4.x |
| E7 | Rituais, um por tradição | E6 (e E5 para alguns) | 0.5.x+ |
| E8 | Ponder opcional | E7 | depois |
| E9 | Matemagia como lógica: rede de itens, Folhas, Juízo e receitas | E7 | depois dos rituais |

No quadro de entregas, E1–E8 aparecem como `W1`–`W8`.

Ordem de trabalho: E0 → E1 → (E2 e E3 em paralelo) → E4 → E5 e E6 → E7 → E8.

---

## E0 — Atualizar os contratos

- [x] **E0.1** Registrar a regra "talismã = o quê, lugar = quanto" no documento-fonte, com a tabela de responsabilidades (talismã vs. lugar) e os envelopes máximos do talismã.
- [x] **E0.2** Reescrever a invariante 9: *"Valores ambientais lidos por uma prova são observação e não pagam custo. O ambiente só gera recurso por blocos geradores dedicados, com taxa limitada por bloco e por chunk, decidida no servidor."*
- [x] **E0.3** Acrescentar à promessa da 1.0: *"… e construir os lugares onde provas maiores passam a valer."*
- [x] **E0.4** Registrar a decisão sobre constantes dimensionais (E3) e a regra de que dimensões de outros mods herdam o perfil do Overworld se não tiverem um.
- [x] **E0.5** Adicionar as etapas E1–E8 ao `DELIVERY_BOARD.md`.
- **Aceite:** documento-fonte e quadro refletem as três decisões; nenhuma outra invariante muda.

## E1 — Livro-Razão de Custo (pré-requisito)

Já especificado em `REQUISITOS_MECANICOS.md` (MR-04, MR-06). Acréscimos deste plano:

- [x] **E1.1** MR-01 e MR-02 (pureza explícita, aviso de saturação). Feito em 20/12/2026: 539 testes e 60 GameTests passando. O analisador achou 4 teoremas cortados em silêncio (life_centroid, hostile_lift, vector_wave, horizon_ward), alinhados a limite 8 / raio 8.
- [x] **E1.2** Livro-Razão com os 4 eixos (complexidade, trabalho, magnitude, precisão), cada linha com origem. Feito em 20/12/2026: modelo `CostLedger` que explica o custo atual sem mudar valores, seção na tela de recursos, modificadores de metamagia listados à parte; 543 testes e 60 GameTests passando.
- [x] **E1.3** 8 grandezas com os atributos antigos como apelidos (decidido em 06/12). Feito em 21/12/2026: `ProgramQuantities`; 557 testes e 60 GameTests passando; impacto em `docs/E1_3_QUANTITIES_IMPACT.md`.
- [x] **E1.4** **Tags de aspecto** em runas e planos de efeito (`aquático`, `ígneo`, `vital`, `espacial`, `sombrio`…). São o que permite a E3 dizer "magia de água não funciona no Nether" sem lista fixa de runas. Feito em 21/12/2026: `RuneAspect` por runa e por prova, `aspect(id)` no KubeJS, ainda sem efeito na execução.
- [x] **E1.5** Linha reservada para modificadores de lugar: `CostLedgerModifier` com os tipos `dimension`, `structure` e `pedestal` reservados (20/12/2026).
- **Aceite:** toda prova mostra o Livro-Razão linha a linha; GameTests de custo dos 34 teoremas atualizados.

## E2 — Balanceamento (depois do Livro-Razão)

- [x] **E2.1** **B1** Cooldown por prova: `10 + 2 × complexidade` ticks, comum a todos os talismãs, visível no item e na tela de recursos. Feito em 21/12/2026.
- [x] **E2.2** **B2** Catalisadores não consumidos ganham durabilidade (64 usos), contada por jogador e por material. Feito em 21/12/2026. Quando E4.2 existir, passam a funcionar só em pedestal.
- [x] **E2.3** **B3** Parcimônia percentual: −25% por nível, arredonda para cima, só em requisitos ≥ 3, teto de 50%. Feito em 21/12/2026.
- [x] **E2.4** **B4** Absorção e Resistência não renovam enquanto o efeito estiver ativo. Feito em 21/12/2026.
- [x] **E2.5** **B5** Tier declarado em toda runa (T1–T4 conforme a análise, §6.1); bootstrap falha se faltar. Feito em 21/12/2026; construtos e sólido de revolução ficaram em T2 (`docs/E2_BALANCE.md`).
- [x] **E2.6** **B6** Receita da Mesa de Demonstração sem Tinta Axiomática (madeira, livro, giz, lápis-lazúli). Feito em 21/12/2026.
- [x] **E2.10** Início na sobrevivência: receitas de giz e talismã com materiais vanilla do mundo superior. Feito em 21/12/2026.
- [x] **E2.11** Âncora Rúnica obtível na sobrevivência e devolvida, vazia, ao ser quebrada. Feito em 21/12/2026.
- [x] **E2.7** MR-05: custo por magnitude (impulso, alvos, cura, duração × nível) aplicado aos 34 teoremas. Feito em 21/12/2026; regras e brechas conhecidas em `docs/E2_BALANCE.md`.
- [x] **E2.8** Tabela antes/depois publicada (`docs/E2_BALANCE.md`) e aviso na UI para talismãs inscritos cujo custo mudou. Feito em 21/12/2026.
- [x] **E2.12** Cura, purificação e efeitos com duração contam o máximo de alvos da prova (fator 1, 2 ou 3). Feito em 21/12/2026; regras em `docs/E2_BALANCE.md`.
- [x] **E2.9** Selo Recursivo não consumido paga a Parcimônia sozinho desde a fusão das grandezas (antes: 2 Tintas Axiomáticas). Analisado em 21/12/2026: com B2, 1 estrela do Nether paga 64 Parcimônias; recomendação de manter os valores em `docs/E2_BALANCE.md`.
- **Aceite:** nenhum teorema com custo zero por cast; nenhum spam sem limite; GameTests cobrindo cooldown, durabilidade e não renovação.

## E3 — Constantes dimensionais (novo, pedido do autor)

Cada dimensão tem um **perfil de constantes** declarativo, carregado pelo mesmo pipeline de snapshot e last-known-good do P11/P13 (o P13 já tem camadas por dimensão em `environment/dimensions/`).

- [ ] **E3.1** Formato `data/<ns>/mathmod/dimension_constants/<dim>.json`, com:
  - `range_scale`: multiplica os envelopes de alcance (raio de consulta, raio de região, alcance de raio e blink). Sugestão inicial: Overworld 1,0; **Nether 2,0**; **End 0,5**.
  - `magnitude_scale` opcional por grandeza (ex.: `energia` ×1,25 no Nether).
  - `blocked_aspects`: aspectos que não funcionam (ex.: Nether bloqueia `aquático`).
  - `amplified_aspects` / `weakened_aspects` com fator (ex.: Nether amplifica `ígneo`; End amplifica `espacial`, enfraquece `vital`).
  - `gravity_scale` reservado para a D2 (força sustentada), sem efeito até lá.
- [x] **E3.2** Perfis padrão para Overworld, Nether e End; dimensões sem perfil herdam o Overworld. Modpacks (ATM10) podem adicionar perfis por datapack ou KubeJS (só declarativo).
- [x] **E3.3** Aplicação no servidor: o envelope efetivo = envelope base × `range_scale`, sempre com o **teto de segurança** do servidor (MR-L4); nada passa dele.
- [x] **E3.4** Validação: prova com aspecto bloqueado falha **antes** de qualquer efeito, sem consumir nada, com mensagem clara ("magias aquáticas não se sustentam no Nether").
- [x] **E3.5** Livro-Razão mostra a linha "Constantes do Nether: alcance ×2,0" e a faixa de envelope já escalada.
- [ ] **E3.6** Lore: uma entrada de manual e um manuscrito sobre "constantes locais" (a Convergência responde a relações, e as relações dependem do lugar).
- [x] **E3.7** GameTests: mesma prova em três dimensões dá três envelopes; aspecto bloqueado falha sem custo; teto de segurança respeitado.
- **Decisão do autor (2026-12-22):** o `range_scale` multiplica também o alcance escrito na prova, com o mesmo custo em todas as dimensões. Tamanho de regiões e sólidos não cresce.
- **Falta na E3:** `magnitude_scale` e aspectos amplificados/enfraquecidos (E3.1, aceitos no arquivo mas sem efeito) e o manuscrito (E3.6; a entrada do manual já existe). Detalhes em `docs/E3_DIMENSION_CONSTANTS.md`.
- **Aceite:** jogador vê, antes do cast, que alcance e regras mudaram por estar em outra dimensão.

## E4 — Blocos mágicos

- [x] **E4.1** **Mesa de Demonstração funcional**: abre a Mesa de Prova; inscrever tier ≥ II só nela; mostra Livro-Razão completo; tem nível (T1–T4) calculado pelos blocos ao redor (o cálculo de nível vem da E6, aqui só o gancho). Feito em 22/12/2026.
- [x] **E4.2** **Pedestal de Testemunha**: segura um item; catalisadores não consumidos só valem em pedestal num raio da Mesa ou Âncora; o Livro-Razão lista o pedestal como origem. Feito em 22/12/2026, com uma mudança do autor: o pedestal é vantagem, não exigência. O catalisador continua valendo no inventário e se desgasta pela metade no pedestal.
- [x] **E4.3** **Resto** (recurso próprio): excedente de atributo pago vira Resto, guardado na Cisterna mais próxima; sem Cisterna, se perde como hoje. Feito em 22/12/2026: metade do excedente vira Resto.
- [ ] **E4.4** **Cisterna do Resto**: armazena Resto (capacidade fixa), mostra o nível, entrega Resto a rituais e à Âncora num raio; comparador lê o nível.
- [ ] **E4.5** **Gnômon (gerador ambiental, exceção da invariante 9)**: gera Resto devagar conforme o campo ambiental local (canal `resonance`: dimensão, bioma, altura, hora). Limites: taxa máxima por bloco, **um Gnômon ativo por chunk** (ou rendimento decrescente), só com chunk carregado normalmente, nada de force-load. Também lê o campo por redstone.
- [x] **E4.6** **Prensa de Testemunhas**: converte materiais em testemunhas preparadas de uma grandeza, sem mudar o valor total (só reduz a variedade no inventário). Feito em 22/12/2026.
- [x] **E4.7** Âncora Rúnica consome Resto como alternativa a sacrifício de ametista.
- [x] **E4.8** Receitas, texturas, loot de aldeão matemágico, entradas Patchouli e EN/PT-BR para cada bloco. Feito em 22/12/2026, com trocas do aldeão matemágico no lugar de loot.
- **Primeira parte pronta:** Gnômon, Cisterna e Âncora paga com Resto. E4.4 e E4.5 seguem abertas pelos rituais (E7) e pela hora do dia. Ritmo, capacidade e preço já são dados. Detalhes em `docs/E4_MAGIC_BLOCKS.md`.
- **Aceite:** um jogador de sobrevivência monta Mesa + 2 Pedestais + Cisterna + Gnômon e vê o Resto acumular e ser gasto, com tudo explicado no Livro-Razão.

## E5 — Glifos de giz

- [x] **E5.1** Bloco fino `chalk_glyph` colocado pelo Giz (gasta um giz por bloco, em vez de durabilidade), que conecta com vizinhos como redstone. Regras em `docs/E5_CHALK_GLYPHS.md`.
- [x] **E5.2** Giz tingido por grandeza. A cor diz como pagar: uma figura colorida aceita os materiais da grandeza dela no lugar da ametista, sem ficar mais forte (decidido em 23/12/2026).
- [x] **E5.3** Reconhecimento de figura no servidor: círculo com *n* vértices → C*n*; raio → raio de região; estrela {n/k} → passo de composição; com tolerância declarada.
- [x] **E5.4** Traço de gatilho ligado à Âncora: dispara uma vez por entidade que pisa. Feito com pó de redstone em um traço, que chama a Âncora diretamente, porque ela não tem entrada de redstone. Não é programa temporal.
- [x] **E5.5** Interação com o mundo: chuva apaga glifo exposto ao céu; fogo queima. **No Nether, glifos não são lavados (sem chuva), mas magia aquática não funciona** (liga com E3). Não há giz aquático, porque as cores são grandezas (E5.2): quem segue a regra é o círculo, que falha sem gastar nada onde a dimensão proíbe um aspecto dele.
- [x] **E5.6** GameTests de reconhecimento (figura certa, figura torta, figura incompleta).
- [x] **E5.7** Linguagem geométrica (decidida em 23/12/2026). Só vale o que régua, compasso e esquadro constroem. O número de vértices é o número de perguntas: linha leva, triângulo empurra, quadrado mantém um estado, pentágono mede. Os símbolos do mod ficam nos vértices e no centro. Lê-se de fora para dentro, seguindo o traço. Em quatro partes: traçar no chão com os três instrumentos (feito), pôr os símbolos (feito), ler o círculo como fórmula (feito), figuras aprendidas (feito).
- **Aceite:** desenhar um hexágono de giz ao redor da Âncora dá C6 à prova, e o inspetor mostra de onde veio.

## E6 — Motor de estruturas + tiers

- [x] **E6.1** Formato declarativo de estrutura (`data/<ns>/mathmod/structures/*.json`): padrão de blocos ou tags, simetria exigida, tolerância, bloco-núcleo (Mesa ou Âncora). Feito em 23/12/2026: a regra pede simetria, peso e blocos, não uma planta. Detalhes em `docs/E6_STRUCTURES.md`.
- [x] **E6.2** Valor dos blocos derivado do **perfil físico P11** (densidade, resistência, elasticidade, resistência mágica), não de lista fixa; blocos de outros mods ganham valor automaticamente. Feito em 23/12/2026: vale o peso do perfil físico.
- [x] **E6.3** Validador no servidor com mensagem que aponta o bloco errado; cache invalidado por mudança de bloco na área. Feito em 23/12/2026, sem cache: a área é lida na hora.
- [x] **E6.4** **Tiers por estrutura** (estilo Blood Magic): nível da Mesa T2 (pedestais), T3 (altar simétrico), T4 (arquivo + selo). Provas T3+ só inscrevem/executam em Mesa do nível certo. Feito em 23/12/2026, com uma mudança: o altar livre e simétrico foi escolhido pelo autor, a Mesa sozinha fica no T2, e só inscrever pede o altar.
- [x] **E6.5** Página de multibloco no Patchouli gerada a partir do mesmo JSON, com o "fantasma" no mundo. Feito em 23/12/2026: a página tem um exemplo por nível, conferido por GameTest.
- [x] **E6.6** Constantes dimensionais (E3) podem exigir variação da estrutura (ex.: no End, o mesmo altar precisa de raio menor, coerente com `range_scale`). Feito em 23/12/2026: a área do altar é multiplicada pelo `range_scale`, 8 blocos no Nether e 2 no End.
- **Aceite:** uma estrutura nova é adicionada só com JSON + página Patchouli, sem Java novo.

## E7 — Rituais (um por tradição)

Ordem sugerida, do mais simples ao mais complexo:

- [x] **E7.1** **Altar de Correspondência** (Compounders): 4 pedestais em C4; alquimia de área e longa duração, estilo beacon. Primeiro ritual. O círculo de giz é a fórmula, e o altar aumenta a escala. Detalhes em `docs/E7_RITUALS.md`.
- [ ] **E7.2** **Arquivo do Resto** (Keepers): Parcimônia e Conservação viram propriedade de um raio, não poção pessoal.
- [x] **E7.3** **Coro Harmônico** (Harmonic Correspondence): blocos de nota em razões harmônicas; amplia magias de seno/cosseno. Quatro notas que combinam duas a duas aumentam até 4 vezes a força dos empurrões medidos por uma onda, no círculo de giz ou em um talismã lançado ali. Detalhes em `docs/E7_RITUALS.md`.
- [x] **E7.4** **Gnômon de Eratóstenes** (Horizon Measurers): sombra medida em dois horários; epifania de ângulo; Blink de longo alcance. Usa o Gnômon da E4.5. A parte da volta entre as duas horas diz quantas vezes a linha de giz cabe na viagem, de 64 a 1024 blocos. Detalhes em `docs/E7_RITUALS.md`.
- [x] **E7.5** **Triangulação** (Horizon + Boundary): três Âncoras em triângulo; rede de Blink entre elas, mesma dimensão. A viagem carrega o destino por um momento, como um portal, porque a essa distância ele quase nunca estaria carregado. O alcance segue `range_scale` (rede maior no Nether, menor no End). Detalhes em `docs/E7_RITUALS.md`.
- [x] **E7.6** **Torno de Cavalieri** (Boundary Builders): construtos e regiões maiores; depois do P14, *Euclidean Bore*. O desenho de giz é a fatia, meio molde de blocos é o perfil, e o Torno ergue a peça em volta da Âncora com os blocos do baú. Talismãs que moldam blocos crescem dentro dele. Falta só a parte que escava, que espera o P14. Detalhes em `docs/E7_RITUALS.md`.
- Cada ritual: estrutura (E6), Livro-Razão, falha sem custo antes do efeito, página Patchouli, manuscrito de descoberta, GameTest.

## E8 — Ponder opcional

- [ ] **E8.1** Integração opcional com a biblioteca Ponder (só carrega se presente; ATM10 já traz).
- [ ] **E8.2** Cenas animadas para Coro Harmônico e Triangulação.
- **Aceite:** o mod funciona igual sem Ponder.

## E9 — Matemagia como lógica (adotada em 24/12/2026)

Proposta completa: https://claude.ai/artifact/PfLAUr5Qjzc8uud6gL3L3g. Começa depois dos rituais (E7), com o transporte antes da lógica.

- [x] **E9.1** **Leitura:** matéria, hexágono e Juízo reconhecidos pelo leitor de círculos, com testes fora do jogo.
- [ ] **E9.2** **Transporte:** Centro, Folha, linha, triângulo e quadrado com matéria. Pronto quando uma fornalha se alimenta sozinha na sobrevivência.
- [ ] **E9.3** **Quadro:** procurar, guardar e retirar; lista de frases com o motivo de cada parada.
- [ ] **E9.4** **Lógica:** pentágono de matéria, Juízo, fio com valor de 0 a 8, Sinete e memória.
- [ ] **E9.5** **Receitas:** hexágono em bancadas e fornalhas.
- [ ] **E9.6** **Líquidos, energia e blocos:** Faísca, Líquido, leitura e escrita de estados, inventário na Prensa e na Âncora.
- [ ] **E9.7** **Rede grande:** Centros unidos por triângulos.
- **Ligação com a E7.2:** o Arquivo do Resto passa a ser o Centro da rede, e não um ritual separado de Parcimônia e Conservação.

---

## Perguntas que ainda vão aparecer (não bloqueiam agora)

- Valores exatos de `range_scale` e dos aspectos por dimensão (proposta inicial em E3.1).
- Taxa de geração do Gnômon e capacidade da Cisterna (decidir com o Livro-Razão pronto).
- Se as dimensões de outros mods do ATM10 ganham perfis próprios no pacote padrão ou ficam para o modpack.
