# P12-DS-02 Gate Acceptance — Batch 2026-08-03-b153579f

**Date:** 2026-08-05  
**Reviewer:** Sol  
**Decision:** `ACCEPT`  
**Task:** `P12-DS` remains `IN_PROGRESS`; DS-02 is `DONE` with `ACCEPT`  
**Downstream:** DS-03 is `READY`; DS-04, DS-05 and DS-07 through DS-09 remain
blocked; DS-06 remains `P12-DS-MP BACKLOG`

## 1. Immutable identity and fixture

```text
commit: b153579fe96315b76094232f39ec2ceff98b596c
batch: 2026-08-03-b153579f
MathMod JAR SHA-256: 3ADA2D5D79640EC3304C58E4B95DC2CEAAA818B3F5F9570C4A8533E42630FD8D
world: p12_ds02_b153579f
configuration: baseline
parameterized proof: Quadrature Leap / Salto por quadratura
```

The active three-mod client, standalone server and frozen artifact copies
matched the JAR identity. The materialized valid and malformed datapack files
matched their committed hashes recorded in
`docs/P12_DS_02_2026_08_05_EXECUTION_RECORD.md`. No Java, resource, schema,
networking, client/UI or public API changed during this execution.

## 2. Parameterized proof and baseline cast

The real client inscribed Quadrature Leap. Authoritative item data proved:

```text
budget: 24
Simpson nodes: explicit start, midpoint, end and width bindings
parameters: 0, 0.7853981633974483, 1.5707963267948966, 0.5
resource plan: copper 1, feather 1, quartz 2
talisman component-content SHA-256:
5B655A0302F723DF65B7554DB557211431011A4800CA7417180E5CFDE9D1686A
```

The operator observed the expected vertical effect. Server state proved copper
and Feather consumed `1 -> 0`, quartz retained `2 -> 2`, the talisman hash
unchanged, the client connected and zero MathMod errors.

## 3. Whole-world pre-reload checkpoint

After the operator's normal departure, Sol saved and stopped the server with
exit code zero before copying anything. The entire world, never a partial
directory, was copied outside Git:

```text
files: 30
bytes: 13,204,349
source tree SHA-256: DC3E991A204348566B740B9FCA3FDC57D600A82EF5EBEEC56E4A9EB51B562548
checkpoint tree SHA-256: DC3E991A204348566B740B9FCA3FDC57D600A82EF5EBEEC56E4A9EB51B562548
```

The server restarted over the existing world. The valid pack remained enabled
and ordinary `/reload` produced a new coherent knowledge publication with no
rejection. After reconnect, the talisman hash and two retained quartz were
exact; copper and Feather remained absent. Replenishing only those two
consumables produced a second successful observed cast and the same exact
consumption result.

## 4. Malformed candidate retention

Sol copied the exact malformed higher-priority pack into the live world's
datapack directory and ran ordinary `/reload`. The enabled-pack observation
contained both DS-02 packs. The server rejected the winning same-resource
candidate with `Unsupported schema_version`; the knowledge-publication count
did not advance across that rejected reload. This proves rejection before
publication rather than fallback or a mixed generation.

The talisman remained exact and the client remained connected. After
replenishing only copper and Feather, the operator observed the third successful
cast. Authoritative inventory state again proved exact consumable depletion,
quartz retention and unchanged item components.

The live aggregate log is not misrepresented as a direct inspector of
`successful_casts=3`. That distinguishing value is tied to the frozen valid
fixture and the already accepted exact-value real-load GameTest in
`docs/P12_TM_03_FINAL_GATE_ACCEPTANCE.md`; this DS row independently proves
that the packaged dedicated runtime took the rejection/no-publication path and
retained usable player/item state.

## 5. Removal sequence and final cast

The malformed pack was disabled first. Its implicit reload and a following
explicit `/reload` each published coherently while the valid pack remained
enabled. Sol then disabled the valid pack; its implicit reload and the explicit
reload each published coherently under the built-in state. Final enabled-pack
observation contained neither DS-02 pack.

The same talisman hash and resource plan remained exact. The fourth observed
cast succeeded under the built-in state; copper and Feather again depleted
exactly and both quartz remained. The operator normally departed only after
the item and connection rechecks.

One spruce log was incidentally collected between the second and third
inventory observations. It was neither selected by the persisted resource
plan nor consumed by any cast. Exact item-content hashing and named material
counts isolate it from the acceptance evidence; no world or item was edited to
hide the deviation.

## 6. Preserved external evidence

Raw logs remain outside Git because they contain runtime/account material.

| Evidence | Bytes | SHA-256 |
|---|---:|---|
| `ds02-initial-valid.log` | 21,665 | `368DE07A67C50B9AD3F2B1B2DE0759B6C72FE9CC0575361C4C4454FA0A504ED7` |
| `ds02-initial-control-output.log` | 18,957 | `2236EA996F5FA674281AEF2F790A3F8BFCD976A028D0B2555410D7FF5DF2AB3C` |
| `ds02-initial-control-error.log` | 0 | `E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855` |
| `ds02-reload-malformed-removal.log` | 44,299 | `F16A0D016B7808E1F45EABA0F814A091FF5FD781636B2DFB6D46127FC3DADABE` |
| `ds02-reload-control-output.log` | 39,750 | `2ED14CEF5D82B2DD3E6D1BA5879915E989D4F231059BAB0C7125603798E073AC` |
| `ds02-reload-control-error.log` | 0 | `E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855` |

The initial and final server phases each recorded one normal authenticated
join and one operator-initiated departure. No reload or rejected candidate
disconnected the client.

## 7. Shutdown and decision

After the final normal departure, Sol issued `save-all flush` and stopped the
server through the controller. The process returned exit code zero; player,
world/chunk and all-dimensions saves were present; the listener closed; final
MathMod error count was zero.

DS-02 is therefore `DONE` with `ACCEPT`. Parameters, graph, knowledge
publication authority and resource accounting remained coherent across disk
checkpoint, restart, reload, reconnect, malformed rejection and pack removal.
Only DS-03 becomes `READY`; no later row is implicitly accepted.
