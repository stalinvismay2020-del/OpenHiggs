# Upstream FreeField: implementation notes

Source project: https://github.com/phatstraws/freefield  
License: MIT (see the copied upstream notice in `LICENSE`).

## What the upstream project contains

FreeField is a Python application and a collection of ComfyUI workflows/presets. It uses open-weight models through the Comfy SDK. It is not an Android app and it is not a hosted GPU service by itself.

The upstream repository includes:
- Python package code under `freefield/` (CLI, aiohttp server, preset loader, workflow runner, compositing effects, validation/checks, and effect builder).
- ComfyUI graphs and API workflows under `freefield/graphs/` and `workflows/`.
- Effect presets under `freefield/presets/`, each described by a `preset.json` manifest and workflow bindings.
- Example inputs and generated example clips under `examples/`.
- Automated tests under `tests/`, evaluation fixtures under `eval/`, setup scripts under `scripts/`, and technical docs under `docs/`.

## API contract used by OpenHiggs

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/presets` | Returns available presets and any broken-preset diagnostics |
| POST | `/api/runs` | Starts a render; multipart form includes `preset`, `photo`, optional `seed`, and text inputs |
| GET | `/api/runs/{id}` | Returns queued/running/succeeded/failed state, progress, warnings, and result file paths |
| GET | `/runs/{id}/{file path}` | Serves a generated output file |
| GET | `/api/health` | Reports the Comfy API health check |

The upstream server validates media and preset bindings, queues one run worker, submits the graph through the Comfy SDK, and reports outputs/checks. OpenHiggs should treat the server response as untrusted input and display failures rather than claiming a render succeeded.

## Presets and models

A preset consists of a ComfyUI API-format graph plus a manifest describing user inputs, fixed values, parameters, outputs, models, licenses, credits, and optional pipeline behavior. Some effects use extra Python compositing after ComfyUI generates frames.

The upstream README documents these effect families and their hardware needs. The 8 GB and 24 GB labels are upstream guidance, not a guarantee that every GPU with that memory will work. The actual server must have compatible drivers, custom nodes, model files, disk space, and runtime dependencies.

## Android adaptation decisions

- Keep AI execution on the server. The Android app is a remote client.
- Use HTTPS for remote server URLs; do not ship a hard-coded API key or GPU-server password in the APK.
- Display queued/running/failed/succeeded states and warnings returned by the backend.
- Use Android's system document picker for user-selected media.
- Keep the upstream MIT copyright and permission notice when redistributing upstream code.
- Do not copy upstream model weights or large binary example media into the Android APK. They are backend assets and may have separate licenses/terms.
