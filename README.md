# Bliss Fabric native preview 0.2.0
Independent server-side recreation targeting Minecraft Java 26.3 / Fabric Loader 0.20.1+ / Fabric API / Java 25. This is not the official Paper plugin or a feature-identical port. No client mod or custom registry content.
## Install
Remove all previous bliss_fabric JARs (and any separately installed old Bliss datapack). Download the native build from Actions only after compilation and smoke test pass. Use a disposable test world first. Official texture pack (separate, not verified): https://github.com/ItzJustNett/blissgems/releases/download/resourcepack-latest/BlissGems-Full-Resourcepack.zip
## Commands
- /bliss diagnose — native command system status
- /bliss give speed 2 — OP, give tier-2 Speed gem; other types astra/fire/flux/life/puff/strength/wealth
- /bliss info — held gem, controls, individual cooldowns
- /bliss ability 1 through 4 — non-OP manual fallback
- Right click / sneak-right-click with gem in the active hand; F / sneak-F with gem equipped, cancels hand swap
- /bliss pvp on (OP; off by default; vanilla team and PvP checks apply)
- /bliss resetcooldowns (OP)
- /bliss selftest (OP/console)
## Scope and limitations
All 16 normal gem items use the original nautilus shell base and original pristine model numbers. Basic passive effects, 26 of 32 activation routes with native server effects, independent cooldowns, chat info, and actual F interception. The implementations are approximations, not the original mechanics: no charged projectiles, stored lightning charges, exact animations, permanent world edits, custom GUI, energy, mythics, ownership, progression, Gold Gem, trust lists, crafting, or death retention. Six unsupported slots report not ported. Tier 1 is provisionally primary only. Cooldowns and PvP switch reset on restart. Puff passive uses slow falling as an approximation. The smoke test creates a non-persisted server-world pig and checks that Terminal Velocity and Frailer apply their configured effects. It does not test player input packets. Do not treat a successful smoke test as full gameplay validation.
