# P12-DS-01 Gate Acceptance — Batch 2026-08-03-b153579f

**Date:** 2026-08-05  
**Reviewer:** Sol  
**Decision:** `ACCEPT`  
**Task:** `P12-DS` remains `IN_PROGRESS`; DS-01 is `DONE` with `ACCEPT`  
**Downstream:** DS-02 is `READY`; DS-03 through DS-05 and DS-07 through DS-09
remain blocked; DS-06 remains `P12-DS-MP BACKLOG`

## 1. Immutable evidence identity

```text
commit: b153579fe96315b76094232f39ec2ceff98b596c
batch: 2026-08-03-b153579f
MathMod JAR SHA-256: 3ADA2D5D79640EC3304C58E4B95DC2CEAAA818B3F5F9570C4A8533E42630FD8D
baseline configuration SHA-256: 86E69BF1828A97179919139858C67E5303330DC9043F4FE1CAC14985C24BEE77
world: p12_ds01_b153579f_r2
```

The first prepared world had no player data but lacked clean-stop markers after
its environment session ended. Sol preserved it and created the `r2` world
from the approved baseline. The active client, standalone server and frozen
artifact copies independently matched the JAR identity above. The client used
exactly the accepted three-mod MathMod/KubeJS/Rhino profile.

## 2. Runtime sequence reproduced

The authenticated client joined the new dedicated-server world normally. Sol
provisioned two unstackable programmed talismans through the authoritative
server console. The operator inscribed Hop into the original, closed the menu
and reopened its Laboratory. Hovering `Self player` rendered normally without
the former client crash.

While that menu remained open, Sol copied the original Hop talisman to another
slot, replaced the held target with the component-distinct empty talisman and
removed the intermediate copy. Both item contents matched their pre-swap
hashes before the stale action:

```text
original Hop component-content SHA-256:
37098B25556C73A0CDFA95F0D6294B6B075B8F772387865A64C7A309CB2B297B

empty replacement component-content SHA-256:
4358F2CF8AA7C286EB85AD5BE7EC13890CD7A52771D70AC9D71EA97E813AA4C3
```

The operator then clicked `Self player` once in the stale open menu. The menu
remained open. Its local projection displayed one Self node, an invalid Player
output and disabled `Inscribe`; it did not display or send false success.
Immediately after that click, authoritative inventory observation proved both
item-content hashes unchanged, the client still connected and zero MathMod
errors.

After the operator closed the menu, both hashes remained unchanged and the
empty replacement had no persisted program component. Reopening the currently
held replacement produced an empty Laboratory, proving the rejected local Self
workspace was not restored or persisted. The operator then closed the menu and
left normally.

## 3. Preserved external evidence

Raw logs and the screenshot remain outside Git because they contain runtime
and account material. Their immutable evidence labels are:

| Evidence | Bytes | SHA-256 |
|---|---:|---|
| `ds01-open-stale-menu-local-self-rejected.png` | 41,425 | `757BABA48D96D3B4577209F21F4C65615E818C147D01C9AB07A545277904EDD8` |
| `ds01-server-latest.log` | 19,630 | `D3308617F4833FD15A7F1A0C7B5EA42EE1E75F433B2BF53369C4AED99C079C23` |
| `ds01-control-output.log` | 17,056 | `03B246226E2BC066FEE003A56F0C7B94BF446923C95FC484942D73B12DB71B14` |
| `ds01-control-error.log` | 0 | `E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855` |

The screenshot is `1024x797`. The log records one ordinary join and one
operator-initiated normal departure. No disconnect occurred during the stale
mutation or its open/closed-menu rechecks.

## 4. Shutdown and gate decision

After the normal client departure, Sol issued `save-all flush` and stopped the
server through the control bridge. The controller returned exit code zero; the
server recorded stopping, player save, world/chunk saves and two
all-dimensions-saved markers. The listener closed and the final MathMod error
count was zero.

DS-01 therefore closes with `ACCEPT`:

- repeated explicit Self no longer crashes the real client preview;
- a component-distinct replacement cannot gain stale mutation authority;
- source item and replacement remain exact;
- no false success or persistent local workspace is produced;
- the player remains connected throughout the attempted stale mutation;
- the dedicated checkpoint is saved and stopped cleanly.

Only DS-02 becomes `READY` from this gate. No later row is implicitly accepted
or authorized, and the multiplayer deferral remains unchanged.
