# HONOR 200 Pro tuning profile

- SoC: Snapdragon 8s Gen 3 (1× Cortex-X4 + 4× Cortex-A720 + 3× Cortex-A520)
- GPU: Adreno 735
- RAM: 12 GB
- ABI: arm64-v8a
- Recommended first model: Qwen3-4B Q5_K_M (~2.89 GB)
- Context: 4,096 tokens
- CPU threads: 5
- Prompt batch / micro-batch: 256 / 128
- Response cap: 384 tokens
- GPU offload: disabled until Vulkan is verified on-device

This is a conservative initial profile, not a benchmark result. If memory pressure or heat occurs, use Q4_K_M and/or 2,048 context. Try Q6_K only after Q5_K_M is stable.
