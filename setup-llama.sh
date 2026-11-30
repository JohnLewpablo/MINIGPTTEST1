#!/usr/bin/env bash
set -euo pipefail
mkdir -p external
if [ ! -d external/llama.cpp ]; then
  git clone --depth 1 https://github.com/ggml-org/llama.cpp.git external/llama.cpp
else
  echo "external/llama.cpp already exists; leaving it unchanged"
fi
