# 1.8.5 — Copycats+ index visibility

Continue from [1.8.4](NOTES-1.8.4.md) with copycats-3.0.11+mc.1.21.1-neoforge.jar in libs/ for compilation. Client scope only.

Under EMI 1.1.24, the render thread applied a late Copycats config refresh via a retained registry while the EMI worker iterated invalidators and stacks. This reproduced an exception and a second index build. Keep normal item entries, register an immutable snapshot of disabled items with EMI during plugin registration and request a regular EMI reload only if a later config update changes the snapshot. Do not reuse the live index on the render thread. JEI and creative tab handling are unchanged.

A cold start with all features on produced 45 distinct entries. Temporarily disabling only copycat_block in a test profile produced 44. The wall remained available and the block disappeared. Neither run had a cross-thread registry write, duplicate stack or automatic reload retry. Both runs also read back all seven electrical ingredient aliases with the expected strings through JEI. Revisit these hooks on an EMI or Copycats update.
