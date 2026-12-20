# P12-DS-01 Execution Record — Batch 2026-08-03-b153579f

**Date:** 2026-08-03; fixture retry 2026-08-05  
**Owner:** Sol + operator  
**State:** `DONE` (`ACCEPT`)  
**Artifact:** `FROZEN`  
**Downstream:** DS-02 is `READY`; DS-03 through DS-05 and DS-07 through DS-09
remain blocked; DS-06 remains `P12-DS-MP BACKLOG`

## 1. Immutable identity

```text
commit: b153579fe96315b76094232f39ec2ceff98b596c
batch: 2026-08-03-b153579f
MathMod: 0.2.0-beta.1
MathMod JAR SHA-256: 3ADA2D5D79640EC3304C58E4B95DC2CEAAA818B3F5F9570C4A8533E42630FD8D
Minecraft: 1.21.1
NeoForge: 21.1.234
Java: Oracle 21.0.8+12-LTS-250
baseline configuration SHA-256: 86E69BF1828A97179919139858C67E5303330DC9043F4FE1CAC14985C24BEE77
```

The frozen artifact, standalone-server copy and active minimal-client copy
were independently hashed immediately before fixture creation. All three
matched the SHA-256 above. The active client profile contained exactly the
three accepted MathMod, KubeJS and Rhino artifacts.

## 2. Clean checkpoint

Sol initially created the neutral world identifier `p12_ds01_b153579f`. No
player joined it, but the 2026-08-03 server log contained no clean-stop and
save markers after startup. On 2026-08-05 Sol therefore refused to reuse that
checkpoint and preserved it intact as an environmental incomplete run.

The active retry uses the new neutral world identifier
`p12_ds01_b153579f_r2`. The target did not exist before preparation. Only the
approved baseline server configuration was copied into its initial
`serverconfig`; no earlier DS world, player data, seed or checkpoint was reused.

The standalone server then produced all required startup observations:

```text
launch world argument: p12_ds01_b153579f_r2
MathMod discovered: 0.2.0-beta.1
registered rune definitions: 104
KubeJS startup scripts: 1/1, 0 errors, 0 warnings
world observation: No existing world data, creating new world
baseline override: found for the new world's serverconfig
server ready: Done (6.258s)
startup-side MathMod errors: 0
```

The server was active for the authenticated client observation and later
stopped cleanly with exit code zero. Raw logs, account identity, address, port
and seed remain outside Git.

## 3. Client-control boundary

Sol attempted to inspect the CurseForge window through the approved
Windows-control boundary on both 2026-08-03 and 2026-08-05. Windows returned
`0x80004002` (`interface not supported`) while capturing the window. Sol
stopped before blind input; no launcher or authentication action was
fabricated. The 2026-08-05 attempt did successfully start the installed
CurseForge application before the capture boundary failed.

This was an operator-action boundary, not a product failure. The operator
manually launched the prepared minimal profile and joined with the already
whitelisted authenticated account.

## 4. Required live sequence

After the join, execute DS-01 in full:

1. provision two programmed talismans using ordinary authoritative server
   commands;
2. inscribe a known baseline proof into the original talisman, close the menu,
   and record its visible identity and state;
3. reopen the Rune Programmer and prepare a Laboratory edit without submitting;
4. preserve the original in another inventory slot and replace the held target
   with the component-distinct second talisman;
5. submit from the still-open stale menu;
6. verify the player remains connected and both talismans are byte/state exact;
7. repeat the closed-menu transition and the same before/after observations;
8. stop the server cleanly and preserve a sanitized evidence log.

Acceptance requires stale rejection, no disconnect and exact preservation of
both original and replacement talismans. Server readiness, a closed screen or
the absence of an exception cannot substitute for the item observations.

## 5. Runtime result and gate decision

The sequence completed in full. The stale `Self player` click left the menu
open but produced no persistent mutation or false success. The exact original
and replacement item hashes remained unchanged immediately after the click and
after closing the menu. Reopening the replacement showed an empty Laboratory;
the client remained connected until the operator's normal departure. The
server then saved and stopped cleanly with exit code zero and no MathMod error.

Sol's full evidence review and decision are recorded in
`docs/P12_DS_01_2026_08_05_GATE_ACCEPTANCE.md`. DS-01 is `DONE` with `ACCEPT`;
DS-02 alone is `READY`.
