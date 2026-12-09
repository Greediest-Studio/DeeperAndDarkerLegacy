# DAD 2.0.0 generation parity audit

Baseline: `fabric-1.20.x-2.0.0s`, commit `4a7ed88290f02dec11a98867b1f1ef7ef7924e1e`.
This is an implementation audit, **not a declaration of completed parity**.

## Required host adaptations

- Source Otherside Y=0..127 is translated to Core source Y=-64..63, then to physical world Y.
- Core retains equal-weight 3D biome ownership, the common dimension, underground coating cap, and addon boundaries.
- The user's requirement to prevent floating structures remains applicable to placement eligibility.
- These differences must remain explicit; algorithms must not silently reduce feature size, attempts, stages or probabilities.

## Implemented and exercised

- The four configured carvers use source branching, ellipsoids and first-writer masks. Darklands noodles replace air and eligible stone with sculk tissue. The palette-only fixture separates natural floor coatings from noodle output.
- Cave features use the source placement graph, step indices and layer scans. The feature runner includes ore ellipsoids, disks, deltas, vegetation patches, pools, floes, fossils, vines, roots, tendrils, cones, boulders, icicles, columns and surface freezing.
- Cherry and spruce trees use their configured trunk and foliage rules. The test fixtures check that ore, pools and tree crowns extend across chunk borders.
- Both mazes use the Wilson layout, share a weighted structure set, and contribute terrain adjustment per piece. The smoke tests assemble all seven source structures and exercise the source templates.
- The latest dedicated-server runs passed 224669 assertions in legacy height with ASL and disabled FFD raw ores, and 276652 assertions in modern height without ASL. A separate mixed-addon run sampled 133 terrain chunks and 64 decoration jobs. Decoration did not generate additional chunks in that run.

## Outstanding parity differences

- FFD still assembles jigsaw structures through its own planner. Its collision envelope, projection handling and processor pipeline need an end-to-end source audit. Structure writes occur during chunk assembly, before the live feature pass. Upstream interleaves them with features by decoration step.
- Maze wall generation, loot seeds and slot orientation have working legacy implementations. Cross-chunk chest facing and structure ordering at overlaps still need verification against the source rules.
- Fossil placement uses the 1.12 fossil templates. Template contents and processor order need verification against the 1.20.1 assets. Waterlogged states, leaf decay and feature postprocessing still use legacy block storage and update rules.
- The surface palette and height tests cover Core's integration constraints. The fixtures do not establish complete equivalence for each configured feature or each structure's final block states.

Vanilla algorithms are checked against the official Minecraft 1.20.1 server and mappings matching this DAD branch; downloaded references stay under ignored `build/reference-1.20.1`.
