# BlissGems 5.2.6 — Fabric port status
Target: Java 26.3 Fabric; static validation only. No server runtime test.
This is a limited data-driven test JAR, NOT the requested feature-identical native Fabric port.

Original source: https://github.com/ItzJustNett/blissgems
Official resource pack: https://github.com/ItzJustNett/blissgems/releases/download/resourcepack-latest/BlissGems-Full-Resourcepack.zip
The pack has not been downloaded/tested; original numeric model data assigned to 16 tiered gems (pristine variants).

## Test instructions
Install only on a backed-up test Fabric 26.3 server with Fabric API and Java 25. /datapack list then /function bliss_fabric:diagnose. Give /function bliss_fabric:give/speed_gem_t2; hold it and /trigger bliss_power set 3. Try F afterward. Flux 3 and Strength 2 need another consenting survival player and /function bliss_fabric:pvp_on. /function bliss_fabric:pvp_off disables them. Manual command is the baseline test. F swaps hands, unlike original cancellation. Right-click detection relies on vanilla advancement, not native events.

## Scope
16 gem items with original model numbers; direct held-item passives (Fire resistance, Speed, Strength, Luck). Three active effect tests use source-configured cooldowns/durations, with approximate targeting and no original team rules. The original visual assets, GUI, exact tier-1 ability unlocks, ownership, anti-dupe, energy, upgrades, rituals, crafting, Gold, original animations, projectiles, combat hooks, progression and native events are not implemented. No placeholder damage for unsupported abilities.

## Ability mapping reference (provisional slot mapping; source config cooldowns)
| Gem | Slot | Ability | Cooldown seconds | Status |
|---|---:|---|---:|---|
| astra | 1 | astra-daggers | 90 | not ported |
| astra | 2 | astra-projection | 300 | not ported |
| astra | 3 | astra-drift | 45 | not ported |
| astra | 4 | astra-void | 150 | not ported |
| fire | 1 | fire-fireball | 75 | not ported |
| fire | 2 | fire-campfire | 600 | not ported |
| fire | 3 | fire-crisp | 42 | not ported |
| fire | 4 | fire-meteor-shower | 75 | not ported |
| flux | 1 | flux-beam | 30 | not ported |
| flux | 2 | flux-ground | 30 | not ported |
| flux | 3 | flux-flashbang | 45 | limited test |
| flux | 4 | flux-kinetic-burst | 30 | not ported |
| life | 1 | life-drainer | 75 | not ported |
| life | 2 | life-circle-of-life | 180 | not ported |
| life | 3 | life-vitality-vortex | 45 | not ported |
| life | 4 | life-heart-lock | 75 | not ported |
| puff | 1 | puff-dash | 40 | not ported |
| puff | 2 | puff-breezy-bash | 75 | not ported |
| puff | 3 | puff-breezy-bash | 75 | not ported |
| puff | 4 | puff-updraft | 10 | not ported |
| speed | 1 | speed-blur | 90 | not ported |
| speed | 2 | speed-storm | 20 | not ported |
| speed | 3 | speed-terminal | 50 | limited test |
| speed | 4 | speed-gale-clouds | 45 | not ported |
| strength | 1 | strength-chad | 150 | not ported |
| strength | 2 | strength-frailer | 240 | limited test |
| strength | 3 | strength-shadow-stalker | 300 | not ported |
| strength | 4 | strength-nullify | 240 | not ported |
| wealth | 1 | wealth-unfortunate | 200 | not ported |
| wealth | 2 | wealth-rich-rush | 420 | not ported |
| wealth | 3 | wealth-item-lock | 200 | not ported |
| wealth | 4 | wealth-amplification | 420 | not ported |

## Original recipe reference (not registered in this test)
### gem_fragment
Output: 4
```
DAD
EIE
DAD
```
D = DIAMOND, A = AMETHYST_CLUSTER, E = EMERALD, I = IRON_BLOCK
### gem_trader
Output: 1
```
BDB
DSD
BDB
```
B = DIAMOND_BLOCK, D = DRAGON_BREATH, S = SCULK_CATALYST
### repair_kit
Output: 1
```
FAF
NTN
FAF
```
F = blissgems:gem_fragment, A = ANVIL, N = NETHERITE_INGOT, T = NETHERITE_UPGRADE_SMITHING_TEMPLATE
### revive_beacon
Output: 1
```
ETE
TBT
ETE
```
E = ECHO_SHARD, T = TOTEM_OF_UNDYING, B = BEACON
### restoration_book
Output: 1
```
FTF
ENE
FBF
```
F = blissgems:gem_fragment, T = TOTEM_OF_UNDYING, E = ECHO_SHARD, N = NETHER_STAR, B = BOOK
### prismatic_edge
Output: 1
```
 F 
 S 
ENE
```
F = blissgems:gem_fragment, S = NETHERITE_SWORD, E = ECHO_SHARD, N = NETHER_STAR
### gem_upgrader
Output: 1
```
BBB
BSB
BBB
```
B = DIAMOND_BLOCK, S = NETHER_STAR
### gold_gem
Output: 1
```
WWW
WCW
W W
```
W = blissgems:wire_fragment, C = blissgems:fragment_core

## Build artifact
The experimental JAR is not committed yet. Expected filename: `bliss-fabric-0.0.1-mc26.3-TEST.jar`.

SHA-256: `d7201eb23f2d898719f56b8ba84ca84e0f9dc97c2db57177f7ab64c5216de058`.
