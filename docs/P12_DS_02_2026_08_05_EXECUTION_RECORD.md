# P12-DS-02 Execution Record — Batch 2026-08-03-b153579f

**Date:** 2026-08-05  
**Owner:** Sol + operator  
**State:** `DONE` (`ACCEPT`)  
**Predecessor:** DS-01 `DONE` (`ACCEPT`)  
**Downstream:** DS-03 is `READY`; DS-04, DS-05 and DS-07 through DS-09 remain
blocked; DS-06 remains `P12-DS-MP BACKLOG`

## 1. Frozen identity

```text
commit: b153579fe96315b76094232f39ec2ceff98b596c
batch: 2026-08-03-b153579f
MathMod JAR SHA-256: 3ADA2D5D79640EC3304C58E4B95DC2CEAAA818B3F5F9570C4A8533E42630FD8D
world: p12_ds02_b153579f
configuration: baseline
```

Frozen artifact, server and active three-mod client copies independently
matched the JAR hash. The repository delta remained documentation-only.

## 2. DS-02 inputs

The exact committed DS-02 files and SHA-256 values are:

| Input | SHA-256 |
|---|---|
| valid `pack.mcmeta` | `0C4C78A05D7456080163629737A9C32FB7C210CC0CF7B07C12670564668E13D7` |
| valid `vital_correspondence.json` | `76161F38B173E81F0C74B3462A5E812E8AB9280F4E32C41C67FD32300ABE4A5D` |
| malformed `pack.mcmeta` | `66BD731AC7A5190C148C54A724F9E18EEB86F98A15E7A06D45B2C7660DB30DFC` |
| malformed `vital_correspondence.json` | `B4336D7306754BAB20DDFBBE7D232314953AF1ED9ADC7D86288AAC354F9C04CB` |

The external fixture copies matched the repository files before
materialization. Only the valid pack was copied into the fresh world before
startup; its materialized files were rehashed and exact. The malformed pack
was not installed or enabled.

## 3. Initial authoritative state

The server reported a new world, discovered `file/p12-ds02-valid`, published
one coherent knowledge generation, reached `Done` and produced zero MathMod
errors. An ordinary `datapack list enabled` observation proved the valid pack
enabled and the malformed pack absent. No player had joined at this checkpoint.

## 4. Frozen live sequence

DS-02 uses the parameterized calculus preset **Quadrature Leap / Salto por
quadratura**, whose graph contains explicit Simpson bounds and samples and
terminates in the ordinary push effect.

1. Join the fresh valid-pack world.
2. Provision one programmed talisman and inscribe Quadrature Leap.
3. Record the complete graph/parameter components and authoritative resource
   plan; provision only the exact witnesses selected by that plan.
4. Cast once and prove exact witness consumption plus item preservation.
5. Leave and stop cleanly; copy the whole world as the mandatory pre-reload
   checkpoint, never a partial world.
6. Restart, run ordinary `/reload`, reconnect and cast the same proof again.
7. Install and enable the higher-priority malformed pack, reload and prove the
   valid snapshot is retained without item corruption; repeat the cast.
8. Disable the malformed override, reload, then disable the valid override and
   reload; prove each authoritative transition and repeat the proof/resource
   checks under the resulting built-in state.
9. Stop cleanly and preserve raw evidence outside Git.

No aggregate publication count may be misrepresented as direct proof of
`successful_casts=3`; the distinguishing value must remain tied to the frozen
fixture plus the accepted exact-value runtime GameTest, while this dedicated
row proves the real packaged reload/rejection and player/item boundaries.

## 5. Result

The sequence completed with four successful operator-observed casts: initial
valid state, post-restart/reload/reconnect, retained state after malformed
candidate rejection, and built-in state after ordered pack removal. Every
authoritative recheck preserved the same talisman hash, consumed exactly one
copper plus one Feather, retained two quartz, and kept the client connected.

The malformed reload produced its schema rejection without advancing the
knowledge-publication count. Ordered removal produced coherent publications.
The whole-world checkpoint matched its source digest, and both server phases
stopped cleanly with exit code zero.

Sol's full review is recorded in
`docs/P12_DS_02_2026_08_05_GATE_ACCEPTANCE.md`. DS-02 is `DONE` with `ACCEPT`;
DS-03 alone is `READY`.
