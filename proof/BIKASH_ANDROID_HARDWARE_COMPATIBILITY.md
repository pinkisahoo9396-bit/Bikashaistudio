# BIKASH Android Hardware Compatibility

`AndroidWorkstationProfiler` reads real OS telemetry (`ActivityManager.MemoryInfo.totalMem`, `StatFs`, `BatteryManager`, `PowerManager.currentThermalStatus`, OpenGL ES, Vulkan) — it never assumes 256 GB RAM and explicitly warns that OEM "Virtual RAM / RAM Plus" is flash swap, not physical LPDDR memory.

| Physical RAM Tier | Recommended Local Model | Max Parallel Heavy Jobs |
|---|---|---|
| `≤ 4 GB` (`LOW_MEMORY_SAFE`) | `≤ 1.5B INT4` + Pure-Kotlin DSP | `1` |
| `4–8 GB` (`BALANCED_MOBILE`) | `≤ 3B INT4` + Pure-Kotlin DSP | `1` |
| `8–16 GB` (`HIGH_END_FLAGSHIP`) | `≤ 7B INT4` + Media3/DSP | `2` |
| `> 16 GB` (`EXTREME_PRO_DEVICE`) | `≤ 14B–32B INT4` (thermal-gated) | `3` |
