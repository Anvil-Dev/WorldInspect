# WorldInspect

Carpet & TIS **World Inspection Commands** port for Minecraft **26.4.1** / NeoForge **26.4.1.5-beta**, built on **RollingGate 1.2.0** and **AnvilLib 2.0.1** with **0 Mixins**.

## Commands (governed by `@RGServerRules("world_inspect")`)
- `/info block <pos>` & `/info entity <targets>`
- `/spawn mobcaps [dim]`, `/spawn list <pos>`, `/spawn entities [category]`, `/spawn tracking [start|stop|restart]`, `/spawn rates`, `/spawn test [ticks]`
- `/perimeterinfo [pos]` — 128-block radius spawnable-spot scanner
- `/distance from <pos> [to <pos>]` — spherical, cylindrical, and Manhattan distance calculator with clickable TP marker
- `/draw sphere|ball|cylinder|diamond|pyramid|cuboid <center> <radius> <block>`
- `/raycast block|entity <length>`
- `/raid list|tracking`
- `/manipulate block|entity|chunk`
- `/track <entity>` — MobAI running goals, target, and navigation path inspection
- `carpets` rule — right-click a block with any wool carpet to print `/info block` summary
