# MathMod — Compilado de recursos, requisitos e lista de tarefas

**Gerado em:** 06/12/2026, a partir da leitura da pasta `MathMod` (código, recursos e `docs/`).
**Estado do repositório na leitura:** último commit `b153579` (03/08/2026); há 4 documentos modificados e 5 novos em `docs/` ainda **não commitados** (registros DS-01/DS-02 de 05/08).
**Este arquivo não altera nenhum documento existente.** Ele resume o que já está nos contratos; quando houver conflito, o contrato em `docs/` continua sendo a autoridade.

---

## 1. Objetivo principal do projeto

MathMod é um mod de Minecraft **1.21.1 / NeoForge 21.1** em que a magia é uma **linguagem funcional pequena, tipada e limitada**: o jogador descobre conhecimento matemático, monta uma prova (grafo de runas tipadas), inspeciona e corrige, prepara os recursos (testemunhas materiais), inscreve num talismã e executa com segurança no servidor.

A promessa da versão `1.0.0` (de `MATHMOD_PRODUCT_ARCHITECTURE_DELIVERY_SOURCE_OF_TRUTH.md`):

> Um jogador consegue descobrir conhecimento matemático, construir uma prova tipada, inspecioná-la e corrigi-la, preparar seus recursos, inscrevê-la, executá-la com segurança e compartilhar ou reabrir sua fonte, sem precisar conhecer a implementação Java do mod.

As seis camadas da experiência: **computação pura → observação do mundo → planejamento do efeito → validação de recursos → execução atômica no servidor → inspeção e refinamento.**

O que o projeto quer evitar: (1) nomes acadêmicos escondendo feitiços fixos e opacos; (2) programação irrestrita que fure limites de custo, autoridade ou segurança. Regra de ouro: **uma primitiva matemática só vale se servir a mais de uma prova.**

Lore de apoio: a *Convergência* — várias tradições fictícias independentes descobriram que o mundo responde a relações válidas. Matemagia não é mana; é provar uma construção e sustentá-la com testemunhas materiais.

---

## 2. Recursos existentes (inventário)

### 2.1 Base técnica

| Item | Valor |
|---|---|
| Plataforma | Minecraft 1.21.1, NeoForge 21.1.234, Java 21, Gradle (`net.neoforged.gradle.userdev` 7.1.38) |
| Versão do mod | `0.2.0-beta.1` (licença: All Rights Reserved) |
| Código principal | 347 arquivos Java, ~38,7 mil linhas, em 23 pacotes |
| Testes | 136 arquivos de teste; últimos números registrados: 533 JUnit e 60 GameTests passando |
| Maiores pacotes | `client` (~12,7k linhas, telas/UI), `program` (~11k, execução, custos, persistência, construtos), `knowledge` (~2,4k), `runes` (~1,9k) |
| Repositório | `github.com/IanCurtis4/MathMod` |
| Particularidade de build | caminho com acento (`João Pedro`) faz o build ir para `C:/mathmod-build/MathMod` (ou `MATHMOD_BUILD_DIR`) |
| Integrações | Patchouli (manual), KubeJS (só declarativo), JEI; modpack-alvo ATM10 |
| Ferramentas | `tools/GenerateBasisIcons.java`, `GenerateObservableIcons.java`; modo de pré-visualização de UI via `MATHMOD_UI_PREVIEW` |

### 2.2 Conteúdo jogável

- **95 runas** (`BuiltInRunes`): números e trigonometria, vetores (soma, produto escalar/vetorial, projeção, reflexão), regiões (caixa, esfera, união, interseção, diferença, sólido de revolução), consultas de entidades e blocos, campos (densidade de vida, gradiente, diferença finita, integral de Simpson), grupo cíclico, construtos físicos (materializar, lançar, girar, comprimir), planos alquímicos (cura, resistência, invisibilidade, wither etc.), metamagia (conservação, parcimônia), campo ambiental e Levantamento Dimensional.
- **34 teoremas prontos** em 5 categorias: Movimento 13 (Hop, Dash, Arc Leap, Blink, Factored Leap…), Alquimia 11, Controle 5, Sensoriamento 3, Metamagia 2.
- **67 Rune Forms** (modo guiado do Laboratório) em 11 categorias congeladas.
- **Itens:** Talismã Programado, Giz, Âncora Rúnica (bloco + block entity), Field Ledger, Field Manuscript e 9 materiais alquímicos (Axiomatic Ink, Binding Resin, Grave Salt, Homuncular Matrix, Mercurial Draught, Noctilucent Lens, Recursive Seal, Umbral Powder, Vital Salt).
- **Dados (datapack):** 4 manuscritos + regras de aquisição, 4 tradições, 3 descobertas, 3 epifanias, 6 perfis físicos de material + 1 política, 1 canal ambiental (`resonance`) com camadas de dimensão/bioma/altura.
- **Mundo:** profissão de aldeão *Mathemagician* com trocas, loot em baús, casa de campo opcional (desativada por padrão).
- **Manual Patchouli:** 41 arquivos por idioma (básico, programação, lore, ambiente, roadmap).
- **Localização:** 854 chaves em EN-US e PT-BR, paridade total.

### 2.3 Sistemas já aceitos (com evidência)

| Trilha | O que está pronto |
|---|---|
| P0–P11 | escalares, persistência de modo, snapshots de manuscritos, linguagem de funções, campos e cálculo escalar, KubeJS de manuscritos, regiões construtivas com rollback, alquimia, aquisição de manuscritos, física derivada de blocos |
| P13 | campo ambiental determinístico (segredo do mundo, `salted_value_v1`, Levantamento Dimensional) — **experimental** |
| A0 | registro de metadados de autoria, adaptador legado, apresentação guiada orientada a registro (35 itens aceitos, 10 adiados) |
| A1 | inspetor de grafo somente leitura (zoom, pan, sockets, narração) |
| L0 | fonte funcional com escopo: compilação pura, codec, serviço de compilação no servidor, persistência atômica, projeção somente leitura e o teorema **Factored Leap** jogável |
| P12 | GameTests automatizados (TM-01 a TM-05), fixture de servidor dedicado, DS-01 e DS-02 aceitos |

---

## 3. Requisitos (o que não pode ser quebrado)

Invariantes do documento-fonte, válidos para qualquer trabalho novo:

1. **`ProgramGraph` é a única autoridade executável** em toda a série 1.x. Posição no canvas, notação, comentários e nomes nunca afetam execução ou custo.
2. **Cliente nunca autoriza** execução, progressão, mutação ou escrita em item. Tudo é decidido no servidor.
3. **Tudo é limitado:** sem recursão irrestrita, sem ciclos no grafo, sem iteração ilimitada, sem lambdas com efeito (na primeira geração), sem force-load de chunk.
4. **Efeitos são explícitos e terminais**; não se escondem atrás de vocabulário matemático.
5. **Persistência versionada e fail-closed**: cada artefato tem seu schema; dado desconhecido ou malformado nunca desativa um grafo válido.
6. **Identidades estáveis e com namespace** (runa, teorema, forma, disciplina, manuscrito). Nunca usar ordinal de enum, glifo ou nome traduzido como identidade.
7. **Sem callbacks arbitrários** (KubeJS e datapack são só declarativos; executores são Java confiável).
8. **Mutação de terreno só com fronteira transacional** (P14) — nada destrutivo antes disso.
9. **Valores ambientais (P13) são observação, não mana**: não pagam itens, catalisadores nem escrow.
10. **Produto:** cada épico entrega uma fatia visível ao jogador, com rota de descoberta, feedback de sucesso/falha e superfície de ensino. Compilar não é "pronto".

Requisitos de release `1.0.0`: jornada de sobrevivência completa; IDs e saves estáveis; compilação/execução no servidor; erros compreensíveis; edição direta de grafo; autoria funcional; DSL textual; 3 Disciplinas; perfis de notação; operações limitadas de coleção/decisão; APIs de extensão documentadas; evidência de migração, reconexão, reload, servidor dedicado, acessibilidade e EN/PT-BR.

Fora do escopo da 1.0: programas temporais, eventos irrestritos, memória persistente geral, callbacks JS, TeX completo, classes customizadas irrestritas, destruição ampla de terreno.

---

## 4. Onde o projeto parou

- **Fase atual:** `0.2.x` Foundation Beta — fechamento do **P12** (prontidão para sobrevivência).
- **Próxima tarefa liberada no quadro:** `P12-DS`, linha **DS-03** (prova funcional rebaixada + reconexão, em mundo novo, servidor dedicado, um cliente).
- **Bloqueadas atrás dela:** DS-04, DS-05, DS-07, DS-08, DS-09; testes manuais M-01 a M-03.
- **Backlog explícito:** DS-06 (precisa de duas contas autenticadas), A0-6 (fontes externas de metadados), P14/P15.
- O projeto ficou parado ~4 meses (último commit em 03/08/2026).

### Observação sobre o processo

O trabalho foi conduzido por quatro conversas Codex com papéis fixos (Sol, Terra High, Terra Medium, Luna) e um ciclo de contrato → revisão → implementação → gate. Isso gerou ~180 documentos em `docs/` (quase metade são revisões e aceites de gate) e várias rodadas de correção para fatias pequenas (por exemplo L0-TM-04 até F5). As invariantes são valiosas; a cerimônia, provavelmente, é mais pesada do que um time de uma pessoa precisa. Ver a tarefa **0.4** abaixo.

---

## 5. Para fazer (priorizado)

Legenda: 🔴 bloqueia o próximo marco · 🟠 importante · 🟢 pode esperar

### 0. Arrumação imediata (antes de qualquer código novo)

- [ ] 🔴 **0.1** Commitar os 9 arquivos de `docs/` pendentes (DS-01/DS-02 de 05/08) para o histórico refletir o estado real.
- [ ] 🔴 **0.2** Rodar de novo `gradlew test` e `gradlew runGameTestServer` e confirmar que os números registrados (533 JUnit / 60 GameTests) ainda batem. *(Esta análise não executou o build.)*
- [ ] 🟠 **0.3** Criar um `README.md` na raiz: o que é o mod, como compilar (incluindo o detalhe do caminho com acento), como rodar testes e onde está o índice de documentos.
- [ ] 🟠 **0.4** Decidir o processo daqui pra frente: manter o pipeline de 4 papéis ou adotar algo mais leve (por exemplo: 1 documento por épico com contrato + checklist de aceite + evidência de teste, mantendo as invariantes da seção 3).
- [ ] 🟢 **0.5** Atualizar documentos que ficaram para trás: `PRIORITY_ASSESSMENT.md` ainda diz que P12-TM-01F é o ativo; o documento-fonte §7.1 e o contrato P12 §6 também; `FUNCTIONAL_LANGUAGE.md` precisa separar o que já existe do que falta.
- [ ] 🟢 **0.6** Arquivar revisões de gate fechadas em `docs/archive/` e deixar em `docs/` só contratos vivos + quadro.

### 1. Fechar a `0.2.x` Foundation Beta (P12)

- [ ] 🔴 **1.1** DS-03 — prova funcional rebaixada (Factored Leap) antes/depois de reconectar, em servidor dedicado.
- [ ] 🔴 **1.2** DS-04 — amostragem com chunk carregado vs. descarregado/fora do raio.
- [ ] 🔴 **1.3** DS-05 — inicialização a frio com KubeJS, reload válido e rejeitado.
- [ ] 🔴 **1.4** DS-07 — progressão de novato, reload com menu aberto e fechado.
- [ ] 🔴 **1.5** DS-08 — controle limpo + cada flag (loot, profissão, trocas, casa) desativada.
- [ ] 🔴 **1.6** DS-09 — lançamento N, reload, lançamento N+1, colisão/descarregado.
- [ ] 🟠 **1.7** DS-06 — multiplayer real (duas contas): alvo próprio, hostil, âncora, vazio, resistência repetida.
- [ ] 🔴 **1.8** M-01 — jogador independente faz o primeiro feitiço (Hop) sem ajuda; medir tempo e primeiro bloqueio.
- [ ] 🔴 **1.9** M-02 — ATM10 real, escala de GUI real, EN e PT-BR com JEI.
- [ ] 🔴 **1.10** M-03 — teclado + narrador no leitor, inspetor, recursos e cast falho.
- [ ] 🔴 **1.11** Classificar cada sistema como *pronto para sobrevivência*, *experimental*, *admin* ou *desativado* (exigência de saída da 0.2.x).
- [ ] 🟠 **1.12** Publicar `0.2.x` final (JAR imutável + notas de versão).

### 2. `0.3.0` — Matemática inspecionável

- [ ] 🔴 **2.1** Auditoria de lacunas da 0.3.0 (prevista no contrato P12): comparar o A1 somente leitura com os critérios de saída.
- [ ] 🟠 **2.2** Canvas lógico com sockets nomeados e inspeção local de custo, tipo, pureza e dependência por nó.
- [ ] 🟠 **2.3** Layout matemático estruturado inicial (frações, expoentes, somatório) só para exibição.
- [ ] 🟠 **2.4** Generalizar literais tipados (hoje só NUMBER tem caminho confiável).
- [ ] 🟢 **2.5** A0-6: carregadores externos de metadados (datapack/KubeJS) e reload com last-known-good.

### 3. `0.4.0` — Construção direta (A1 mutável)

- [ ] 🟠 **3.1** Contrato da superfície editável (cópia de trabalho, validação local, nunca ativa se inválida).
- [ ] 🟠 **3.2** Edição de parâmetros tipados → criar/duplicar/mover/apagar nós → criar/trocar arestas → escolher saída.
- [ ] 🟠 **3.3** Desfazer/refazer; persistência do workspace avançado (schema próprio).
- [ ] 🟠 **3.4** Conversão explícita Guiado → Avançado; equivalência teclado/mouse.

### 4. `0.5.0` — Provas funcionais (L0 já adiantou boa parte)

- [ ] 🟠 **4.1** Expor `let`, lambda, aplicação e aplicação parcial na UI (hoje só existe o Factored Leap como teorema funcional).
- [ ] 🟠 **4.2** Inspetor mostrando fonte, forma reduzida e grafo rebaixado lado a lado (base somente leitura já existe).
- [ ] 🟢 **4.3** Segundo e terceiro teoremas de função reutilizável, com descoberta e ensino.

### 5. `0.6.0` a `0.8.0` — Identidade e linguagem

- [ ] 🟠 **5.1** D0: `PlayerDisciplineProfile` separado de `PlayerKnowledge`; Disciplinas Matemática, Física e Computacional com rituais de adoção e rotas próprias.
- [ ] 🟠 **5.2** S0: perfis de notação (clássica, funcional, física/engenharia, arcana convergente) com árvore de layout controlada.
- [ ] 🟠 **5.3** L1: DSL textual (lexer, parser, pretty-printer determinístico, source maps, import/export). Critério: `parse(print(src))` semanticamente igual a `src`.
- [ ] 🟠 **5.4** F0: fluxo limitado (select, map, filter, fold, repeat) com custo de trabalho máximo cobrado antes da inscrição.

### 6. Trilha de mundo (em paralelo só quando as fronteiras forem independentes)

- [ ] 🟢 **6.1** P13: endurecer o campo ambiental (sair de experimental), mais canais além de `resonance`.
- [ ] 🟢 **6.2** P14: contrato de mutação transacional de blocos; primeiro teorema *Euclidean Bore* (escavação curta). Só depois do P8 aceito no P12.
- [ ] 🟢 **6.3** P15-A: tipo `VectorField`, divergência e rotacional executáveis; teoremas não destrutivos *Gravitational Well*, *Ferric Recall*, *Divergent Pulse*.
- [ ] 🟢 **6.4** P15-B: *Controlled Nova* (destrutivo), só depois do P14.

### 7. `0.9.0` → `1.0.0`

- [ ] 🟢 **7.1** Congelar IDs públicos, terminologia, semântica do grafo, formatos de save, DSL v1, KubeJS v1, datapack v1 e limites padrão.
- [ ] 🟢 **7.2** Só estabilização: bugs, desempenho, migração, acessibilidade, localização, balanceamento, compatibilidade com modpacks.
- [ ] 🟢 **7.3** Documentar APIs de extensão para autores de modpack.

---

## 6. Novos conceitos sugeridos (dentro do objetivo)

Ideias para discutir, todas reaproveitando primitivas que já existem e respeitando a regra "uma primitiva, várias provas". Nenhuma foi aprovada; são pontos de partida.

1. **Matrizes e mapas afins** (já listado em `ADVANCED_MATHEMATICS.md` §B). Uma runa `matrix3` + `apply_affine` serve a: girar construtos, espelhar regiões de construção e mudar referencial de um dash. Teorema-semente: *Reflexão de Householder* (espelhar um construto por um plano).
2. **Solucionador limitado** (roadmap Epic 16). Um passo de Newton com no máximo N iterações cobradas no orçamento. Usos: prever onde um projétil cai, achar a altura em que o campo ambiental cruza um valor, mirar um Blink num ponto de equilíbrio.
3. **Unidades e dimensões no tipo** (roadmap §6). Distinguir comprimento, velocidade e massa no checador de tipos dá erros melhores ("somou velocidade com posição") e é um diferencial didático. Pode entrar como anotação opcional antes de virar regra.
4. **Distribuições e integração** (Epic 15). Média ponderada de posições já existe; uma runa de amostragem estratificada sobre uma região permite "centroide de minérios ponderado" e "centro de massa de construto", sem aleatoriedade escondida.
5. **Teorema de abertura por Disciplina.** Um primeiro feitiço diferente para cada Disciplina (D0): Matemática com Factored Leap, Física com um impulso calculado por massa (P11), Computacional com um fold limitado (F0). Isso amarra D0, L0 e F0 numa jornada só.
6. **Prova compartilhável como item.** Quando a L1 existir, um *Manuscrito do Jogador* que guarda a fonte textual. Outro jogador lê, aprende a notação, mas precisa das próprias testemunhas para executar. Encaixa na lore (registros não lançam feitiços sozinhos).

---

## 7. Mapa rápido dos documentos

| Para saber… | Leia |
|---|---|
| visão, invariantes e caminho até a 1.0 | `docs/MATHMOD_PRODUCT_ARCHITECTURE_DELIVERY_SOURCE_OF_TRUTH.md` |
| estado de cada tarefa | `docs/DELIVERY_BOARD.md` §3 |
| ordem de prioridades (parcialmente desatualizada) | `docs/PRIORITY_ASSESSMENT.md`, `docs/P12_P15_EVOLUTION_PLAN.md` |
| épicos históricos | `docs/EPICS.md` |
| fechamento da beta | `docs/P12_FOUNDATION_BETA_COMPLETION_CONTRACT.md`, `docs/P12_SURVIVAL_READINESS_CONTRACT.md`, `docs/P12_DS_SINGLE_CLIENT_EXECUTION_RECORD.md` |
| lore e tom | `docs/LORE.md`, `docs/MANUSCRIPTS.md`, `docs/PROGRESSION.md` |
| matemática futura | `docs/ADVANCED_MATHEMATICS.md`, `docs/MATHEMATICAL_GAMEPLAY_ROADMAP.md` |
| segurança | `docs/SAFETY.md` |
| UI e acessibilidade | `docs/UX_AUDIT.md`, `docs/UI_PREVIEWS.md` |
