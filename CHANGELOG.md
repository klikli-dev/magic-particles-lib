# Changelog
All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [release/v26.4-1.11.3] - 2026-12-26
### :bug: Bug Fixes
- [`9f02fec`](https://github.com/klikli-dev/magic-particles-lib/commit/9f02fecb2a1f227ab7d98ca8ec3000e89f8fd8da) - essentia stream shader failing to compile on 26.4 *(commit by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.4-1.11.2] - 2026-12-14
### :wrench: Chores
- [`79a86e6`](https://github.com/klikli-dev/magic-particles-lib/commit/79a86e6db03ad8673c3054694fa5886174f8bcf2) - update NeoForge to 26.4.0.32-beta *(commit by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.4-1.11.0] - 2026-12-08
### :wrench: Chores
- [`9cd690b`](https://github.com/klikli-dev/magic-particles-lib/commit/9cd690b52825dc3e4fc0b52c2cc1e563baab74a3) - update to Minecraft 26.4 *(PR [#16](https://github.com/klikli-dev/magic-particles-lib/pull/16) by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.3-1.11.0] - 2026-12-03
### :sparkles: New Features
- [`c81e331`](https://github.com/klikli-dev/magic-particles-lib/commit/c81e33132ac7a489b21b1aadf970804bf409cd09) - **essentia-stream**: waypoint reach, leg stiffness, body cap and twirls *(PR [#15](https://github.com/klikli-dev/magic-particles-lib/pull/15) by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.3-1.10.0] - 2026-11-25
### :sparkles: New Features
- [`2bd01c3`](https://github.com/klikli-dev/magic-particles-lib/commit/2bd01c3bfe5f3e052d79343ca58dca789836529d) - essentia stream *(PR [#14](https://github.com/klikli-dev/magic-particles-lib/pull/14) by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.3-1.9.1] - 2026-11-12
### :bug: Bug Fixes
- [`455ebc5`](https://github.com/klikli-dev/magic-particles-lib/commit/455ebc50714dad82e2480d01c653e129a318c4d8) - specify OIT pipeline set for no-depth glow particle layer to prevent crash with Fabulous graphics *(commit by [@klikli-dev](https://github.com/klikli-dev))*

### :wrench: Chores
- [`74191e7`](https://github.com/klikli-dev/magic-particles-lib/commit/74191e774597a1e4f3c014619eb820438595fc07) - ignore datagen cache and mark generated files as auto-generated *(commit by [@klikli-dev](https://github.com/klikli-dev))*
- [`0698312`](https://github.com/klikli-dev/magic-particles-lib/commit/06983122a197df353d7626dc513d36badd8ec87b) - **ci**: update GitHub Actions to latest versions *(commit by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.3-1.9.0] - 2026-10-06
### :sparkles: New Features
- [`86ad675`](https://github.com/klikli-dev/magic-particles-lib/commit/86ad6757ed7bcdcd224c7a3f66713a244c4d5883) - update to NeoForge 26.3.0.51-beta, JEI 31.9.0.58 and migrate config type to LOCAL *(commit by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.3-1.8.0] - 2026-09-18
### :bug: Bug Fixes
- [`e5f13a4`](https://github.com/klikli-dev/magic-particles-lib/commit/e5f13a4bb16aa3b2c97925cb371d2c765af09e2f) - move render pipeline imports from blaze3d to renderpearl for 26.3 *(commit by [@klikli-dev](https://github.com/klikli-dev))*
- [`f1a81f4`](https://github.com/klikli-dev/magic-particles-lib/commit/f1a81f4efe1acb106708ab4917f71597543ac987) - migrate custom shaders to 26.3 renderpearl format *(commit by [@klikli-dev](https://github.com/klikli-dev))*

### :wrench: Chores
- [`8d99c1c`](https://github.com/klikli-dev/magic-particles-lib/commit/8d99c1c10f6a1f15cc8dbdcef43589e0b6d39fe4) - update dependencies to 26.3 *(commit by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.2-1.8.0] - 2026-08-19
### :sparkles: New Features
- [`1d4ec54`](https://github.com/klikli-dev/magic-particles-lib/commit/1d4ec547e3a432c630dc4349978943998315bc04) - add aura node *(PR [#12](https://github.com/klikli-dev/magic-particles-lib/pull/12) by [@klikli-dev](https://github.com/klikli-dev))*
  - :arrow_lower_right: *addresses issue [#7](https://github.com/klikli-dev/magic-particles-lib/issues/7) opened by [@AlexInCube](https://github.com/AlexInCube)*


## [release/v26.2-1.7.0] - 2026-08-16
### :sparkles: New Features
- [`39565da`](https://github.com/klikli-dev/magic-particles-lib/commit/39565da45a8d96e0939460a3cd0c89a4dde7afea) - add nitor particle *(PR [#10](https://github.com/klikli-dev/magic-particles-lib/pull/10) by [@klikli-dev](https://github.com/klikli-dev))*
  - :arrow_lower_right: *addresses issue [#8](https://github.com/klikli-dev/magic-particles-lib/issues/8) opened by [@AlexInCube](https://github.com/AlexInCube)*

### :bug: Bug Fixes
- [`56da810`](https://github.com/klikli-dev/magic-particles-lib/commit/56da810f57426d3b9c28e07787e2a8ed841d7ab6) - **render**: resolve particle atlas via AtlasManager *(commit by [@klikli-dev](https://github.com/klikli-dev))*

### :wrench: Chores
- [`a1271ff`](https://github.com/klikli-dev/magic-particles-lib/commit/a1271ff85829edda0d8dcc84b920bbef261f6aaf) - update jei *(commit by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.2-1.6.0] - 2026-08-08
### :wrench: Chores
- [`6834fe2`](https://github.com/klikli-dev/magic-particles-lib/commit/6834fe2e24ccf101d52c4da726ae29afc4bb0127) - update to latest neo mod info system *(commit by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.2-1.5.1] - 2026-07-31
### :bug: Bug Fixes
- [`530ec47`](https://github.com/klikli-dev/magic-particles-lib/commit/530ec479024def8e20ccd3b3db4a1d94a7efcf74) - **visual-entity**: assign client-side entity ID before addEntity for MC 26.2 *(commit by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.2-1.5.0] - 2026-07-30
### :sparkles: New Features
- [`ac35a3b`](https://github.com/klikli-dev/magic-particles-lib/commit/ac35a3b48f0d63b7f16bf83f90c65a7ff630ff88) - update to 26.2 *(PR [#9](https://github.com/klikli-dev/magic-particles-lib/pull/9) by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.1.2-1.5.0] - 2026-05-27
### :sparkles: New Features
- [`7cc3a22`](https://github.com/klikli-dev/magic-particles-lib/commit/7cc3a2215aa337a581857e04ea4a013d50905b30) - update docs and logo *(commit by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.1.2-1.4.0] - 2026-05-19
### :wrench: Chores
- [`ca61552`](https://github.com/klikli-dev/magic-particles-lib/commit/ca615520afd23de078c256b3a47a086c22456a4c) - move licensing info from shader files into REUSE.toml *(commit by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.1.2-1.3.0] - 2026-05-18
### :sparkles: New Features
- [`7adc2be`](https://github.com/klikli-dev/magic-particles-lib/commit/7adc2be72ddc64abec1d701f7ae3f1d2888c8c62) - add lightning particle *(PR [#6](https://github.com/klikli-dev/magic-particles-lib/pull/6) by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.1.2-1.2.0] - 2026-05-18
### :sparkles: New Features
- [`df863cd`](https://github.com/klikli-dev/magic-particles-lib/commit/df863cd162167aaf6efe15c5c6f29063643f8abf) - add electric arc particle *(PR [#5](https://github.com/klikli-dev/magic-particles-lib/pull/5) by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.1.2-1.1.0] - 2026-05-17
### :sparkles: New Features
- [`122ee79`](https://github.com/klikli-dev/magic-particles-lib/commit/122ee79df60abc0abf025a41f9a28c5c5aaeef92) - add thaumcraft-like rift effect *(PR [#4](https://github.com/klikli-dev/magic-particles-lib/pull/4) by [@klikli-dev](https://github.com/klikli-dev))*


## [release/v26.1.2-1.0.0] - 2026-05-14
### :sparkles: New Features
- [`605a6c0`](https://github.com/klikli-dev/magic-particles-lib/commit/605a6c089638a70673932b202d95e83ea709f65c) - port glextrusion extrusion engine *(commit by [@klikli-dev](https://github.com/klikli-dev))*
- [`0d4a3da`](https://github.com/klikli-dev/magic-particles-lib/commit/0d4a3da599725200dbf07a850f9c6a961a65a5f0) - glow particle *(PR [#1](https://github.com/klikli-dev/magic-particles-lib/pull/1) by [@klikli-dev](https://github.com/klikli-dev))*
- [`029fcac`](https://github.com/klikli-dev/magic-particles-lib/commit/029fcac78a3069587a03d61c8a540b76d294ae92) - glow trail projectile *(PR [#2](https://github.com/klikli-dev/magic-particles-lib/pull/2) by [@klikli-dev](https://github.com/klikli-dev))*
- [`d356ccf`](https://github.com/klikli-dev/magic-particles-lib/commit/d356ccf7451ab81088ae6d3e71546a8e68817408) - builder style api and better package structure *(PR [#3](https://github.com/klikli-dev/magic-particles-lib/pull/3) by [@klikli-dev](https://github.com/klikli-dev))*

[release/v26.1.2-1.0.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.1.2-0.0.0...release/v26.1.2-1.0.0
[release/v26.1.2-1.1.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.1.2-1.0.0...release/v26.1.2-1.1.0
[release/v26.1.2-1.2.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.1.2-1.1.0...release/v26.1.2-1.2.0
[release/v26.1.2-1.3.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.1.2-1.2.0...release/v26.1.2-1.3.0
[release/v26.1.2-1.4.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.1.2-1.3.0...release/v26.1.2-1.4.0
[release/v26.1.2-1.5.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.1.2-1.4.0...release/v26.1.2-1.5.0
[release/v26.2-1.5.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.2-0.0.0...release/v26.2-1.5.0
[release/v26.2-1.5.1]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.2-1.5.0...release/v26.2-1.5.1
[release/v26.2-1.6.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.2-1.5.1...release/v26.2-1.6.0
[release/v26.2-1.7.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.2-1.6.0...release/v26.2-1.7.0
[release/v26.2-1.8.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.2-1.7.0...release/v26.2-1.8.0
[release/v26.3-1.8.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.3-0.0.0...release/v26.3-1.8.0
[release/v26.3-1.9.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.3-1.8.0...release/v26.3-1.9.0
[release/v26.3-1.9.1]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.3-1.9.0...release/v26.3-1.9.1
[release/v26.3-1.10.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.3-1.9.1...release/v26.3-1.10.0
[release/v26.3-1.11.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.3-1.10.0...release/v26.3-1.11.0
[release/v26.4-1.11.0]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.4-0.0.0...release/v26.4-1.11.0
[release/v26.4-1.11.2]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.4-1.11.1...release/v26.4-1.11.2
[release/v26.4-1.11.3]: https://github.com/klikli-dev/magic-particles-lib/compare/release/v26.4-1.11.2...release/v26.4-1.11.3
