# OpenHiggs Studio

An Android-first client for **FreeField**, the open-source ComfyUI video-effects project.

OpenHiggs is intended to let a user choose an effect, upload a photo or clip from an Android phone, follow the render, and view the result. The heavy AI models run on a separate ComfyUI/FreeField server; the Android app is a client, not a replacement for that GPU backend.

## Current status

- [x] Android project scaffold and GitHub Actions APK build workflow
- [x] FreeField API integration for listing presets, uploading media, checking run progress, and opening generated outputs
- [ ] Configure and deploy a reachable HTTPS FreeField backend
- [ ] Verify the APK on a physical Android device
- [ ] Add account/authentication, secure server-side job limits, and production hosting

**This is an early development build, not a finished hosted AI service.** The app will not generate videos until a compatible FreeField backend is configured and running.

## Architecture

```
Android phone (OpenHiggs app)
  ├── GET  /api/presets
  ├── POST /api/runs          (multipart: preset, photo, optional seed/text)
  ├── GET  /api/runs/{run_id} (poll status/progress/results)
  └── GET  /runs/{run_id}/... (download/view output)
                 │ HTTPS
                 ▼
FreeField server (Python / aiohttp)
                 │ Comfy SDK / Comfy API v2
                 ▼
ComfyUI + compatible GPU runtime / Comfy Cloud
```

## Build the Android app

The repository includes a GitHub Actions workflow at `.github/workflows/android.yml`. Push a commit to `main` or run the workflow manually from the Actions tab. When the workflow succeeds, download the APK from its workflow artifacts.

For a local build with Android SDK and JDK 17 installed:

```bash
gradle --no-daemon :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Connect a backend

1. Deploy the original FreeField server on a machine/service with the required Python dependencies and GPU access, or use a compatible Comfy Cloud configuration.
2. Make the FreeField HTTP server reachable over **HTTPS**.
3. Open OpenHiggs and enter the server's base URL (for example, `https://your-server.example`).
4. Refresh effects, choose a preset, select a supported photo/clip, and submit.

The upstream FreeField server exposes `/api/presets`, `/api/runs`, and `/api/runs/{id}`. OpenHiggs uses these endpoints. Do not expose an unauthenticated GPU server publicly: add authentication, upload limits, rate limits, and access controls before production use.

## Upstream project and attribution

OpenHiggs is an independent Android client/adaptation and is not affiliated with or endorsed by Higgsfield or Comfy. The upstream engine and workflow reference is [phatstraws/freefield](https://github.com/phatstraws/freefield). Its source is MIT-licensed; the upstream MIT notice is included in this repository. Preserve upstream notices when redistributing adapted upstream code or assets.

- Upstream project: https://github.com/phatstraws/freefield
- Upstream license: MIT
- Upstream architecture and preset documentation: [docs/UPSTREAM_NOTES.md](docs/UPSTREAM_NOTES.md)

## Important limitations

- The Android app does not contain the large diffusion models and cannot perform the full video-generation workload locally.
- Some upstream presets require an 8 GB GPU; some require a 24 GB GPU; Iris Reveal has a CPU path. Actual performance depends on the backend hardware and installed models.
- A free backend with unlimited GPU generation is not assumed. GPU hosting may have quotas or costs.
- Never upload another person's photo/video without their permission.
- OpenHiggs currently has no user accounts or private job isolation. Do not treat an early test server as suitable for sensitive uploads.

## License

The upstream FreeField MIT license notice is retained in [LICENSE](LICENSE). New OpenHiggs-specific Android code is also offered under MIT unless a file states otherwise.
