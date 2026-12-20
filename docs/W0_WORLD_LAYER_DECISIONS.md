# W0 — World Layer Design Decisions

**Status:** `ACCEPTED` by the project owner on 2026-12-19
**Scope:** product and design boundary only; no code is changed by this record
**Plan:** `../PLANO_MUNDO_MAGICO.md` (steps E0–E8, Portuguese)
**Analysis:** "MathMod: magia no mundo, não só no talismã" (Claude Doc, 2026-12-19)

This record freezes three owner decisions. Where it conflicts with an older
contract, this record wins and the older contract is amended to point here.

---

## 1. The carrier/place rule

> **The talisman states *what*. The place decides *how much, where, and for how long*.**

| The talisman keeps | A built place owns |
|---|---|
| personal, instantaneous effects (movement, blink, short sensing) | area effects beyond the talisman envelope |
| low magnitude (impulse ≤ 1.0, heal ≤ 4, duration ≤ 30 s) | high magnitude and long duration |
| rune tiers I and II | rune tiers III and IV, gated by structure level |
| proofs the player carries | autonomous proofs (anchor, glyph triggers) and metamagic as a property of a place |

Consequences:

- The talisman ceiling stays deliberately low. Balancing the talisman does not
  need to account for structures.
- A structure is a server-validated **observation** that precedes the effect.
  It never authorizes from the client and never bypasses envelopes.
- Instant pocket casting (Hop, Blink) must remain available; it is the entry
  point and must never become a ritual.
- The exact talisman envelope numbers above are starting values; they are
  frozen only when the Cost Ledger (MR-04) lands.

## 2. Dimensional constants

Each dimension carries a declarative **constants profile**. The world
"responds to relations", and the relations depend on the place.

- `range_scale` multiplies range envelopes (target query radius, region
  radius, raycast and blink range). Starting values: Overworld `1.0`,
  Nether `2.0`, End `0.5`.
- Optional per-quantity `magnitude_scale`.
- `blocked_aspects`: aspect tags that cannot be sustained in that dimension.
  Starting rule: the Nether blocks `aquatic`.
- `amplified_aspects` / `weakened_aspects` with factors (for example, Nether
  amplifies `igneous`; End amplifies `spatial` and weakens `vital`).
- `gravity_scale` is reserved for sustained dynamics (MR-10) and has no effect
  until then.

Rules:

1. Profiles are datapack data loaded through the same snapshot and
   last-known-good pipeline as P11/P13. KubeJS may add profiles declaratively.
2. A dimension without a profile inherits the Overworld profile.
3. The effective envelope is `base × range_scale`, always capped by the
   server safety ceiling (MR-L4). No profile can raise a value above it.
4. A proof that uses a blocked aspect fails **before** any effect and consumes
   nothing, with a player-readable reason.
5. The Cost Ledger shows the dimensional line and the already scaled envelope
   before inscription and before casting.
6. Aspect tags (introduced with the 8 quantities, MR-06) are the only way to
   express "water magic"; there is no hard-coded rune list per dimension.

## 3. Ambient resource generation (exception to the ambient rule)

The previous rule said ambient attributes are observations, never mana, and
never payment. It is amended to:

> **Ambient values read by a proof are observations and never pay costs
> directly. The ambient field may *generate* the mod's own resource
> (Remainder) only through dedicated generator blocks, at a bounded rate per
> block and per chunk, decided by the server.**

Constraints on any generator:

- bounded rate per block, and at most one active generator per chunk (or
  strictly diminishing returns), declared as data;
- runs only while its chunk is loaded normally; never force-loads;
- output goes into a storage block (Remainder Cistern) with fixed capacity;
- the generated resource is ordinary material once stored: it appears in the
  Cost Ledger as a witness line with its origin;
- environmental readings inside a proof still never pay, discount, or replace
  fixed witnesses, catalysts, exact items, or escrow.

## 4. Balance fixes wait for the Cost Ledger

The balance corrections B1–B6 (per-proof cooldown, catalyst durability,
percentage Parsimony, non-refreshable Absorption/Resistance, declared rune
tiers, early-game Demonstration Table recipe) ship together with MR-04 and
MR-05, not as an isolated `0.2.x` change.

## 5. Delivery

The work is tracked on `DELIVERY_BOARD.md` as `W1`–`W8`, mirroring plan
steps E1–E8. Invariants in the source of truth §5 remain in force; this record
only adds §5.7 and amends the ambient deferral.
