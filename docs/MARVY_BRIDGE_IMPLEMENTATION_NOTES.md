# Marvy Bridge: implementation notes

This document records source-verified integration points for the separate Marvy-compatible Cl0udly fork. It is not a claim that the bridge is implemented.

## Verified upstream structure

- Android application module: `app`; Kotlin namespace: `app.ocmobile`; current application ID: `app.ocmobile`.
- OpenCode is started by `RuntimeController.supervise()` as `opencode serve --hostname 127.0.0.1 --port <Prefs.serverPort>`.
- The OpenCode process receives `OPENCODE_SERVER_PASSWORD` from `Prefs.serverPassword`.
- `OpenCodeApi` sends HTTP Basic authentication as username `opencode` and the private server password.
- `Graph` in `OcApp.kt` owns the app-wide `Prefs`, `OpenCodeApi`, runtime, chat hub, and related services.
- `Prefs` stores the current model as `providerId`, `modelId`, and `variant`; it also stores `defaultModel` as a provider/model/variant tuple. Per-chat model selection is enabled by default, and chat-specific selections are stored separately by session ID.
- `OpenCodeApi.createSession(directory, title, permission)` creates a session. `promptAsync` accepts explicit provider/model/variant values and posts to `/session/{id}/prompt_async`. `abort` cancels a session request.

## Security and behavior requirements

1. Keep this fork separate from the original app. Change the fork's application ID before producing an installable APK; do not alter the upstream repository.
2. Keep the OpenCode server bound to loopback. The Marvy bridge must also bind only to `127.0.0.1`; never expose either listener on `0.0.0.0`.
3. Do not return, log, persist in Marvy, or otherwise disclose `Prefs.serverPassword`, provider API keys, OAuth tokens, or private runtime paths.
4. Pair using a short-lived, single-use random code. Exchange it for a separate high-entropy bearer token. Rate-limit failed pairing attempts and revoke/reset pairing from the Cl0udly UI.
5. Every bridge request must authenticate with the bridge token and validate method, path, body size, and session ownership.
6. The bridge should own a dedicated Marvy session and explicitly pass the selected provider/model/variant when prompting. Do not silently use a different or paid fallback.
7. Resolve the actual selected model deliberately: if the selected Marvy chat session has an explicit chat model, honor that; otherwise use the current default selection. Return a clear model-not-selected or provider-auth-required error rather than guessing.
8. Initially expose only health/status, pairing, bounded chat context, prompt, and cancel. Do not expose arbitrary OpenCode tools, shell, filesystem, phone-control, or general MCP access to Minecraft.
9. Minecraft actions must later use a versioned allow-listed JSON action schema, with strict local validation and bounded movement/combat/build limits. Model output is untrusted input.
10. Use structured errors for server-not-running, model-not-selected, provider-auth-required, rate-limited, unsupported-model, invalid-token, and incompatible-version states.

## Implemented in this branch (first bridge milestone)

- [x] Separate package ID and app label for the fork.
- [x] Add an embedded HTTP listener bound to `127.0.0.1:4097`.
- [x] Add one-time six-digit pairing codes with a two-minute expiry and failed-attempt cooldown.
- [x] Exchange the code for a 256-bit bearer token; store it only in Cl0udly's private preferences.
- [x] Add bearer-authenticated status and revoke endpoints.
- [x] Add bounded chat-only inference endpoint using Cl0udly's selected default model.
- [x] Create a dedicated Marvy OpenCode session with wildcard-deny tool permissions and the read-only `plan` agent.
- [x] Return assistant text only; no model-provided Minecraft actions are executed.
- [x] Add a Settings entry that displays/copies the pairing code and can revoke pairing.
- [ ] Build and unit-test this exact revision in CI; the run is pending.
- [ ] Implement prompt/session proxying and the Marvy-side Fabric client.

The first chat inference path is implemented but still awaiting CI and device validation. Minecraft chat replies are text-only; no movement, combat, mining, crafting, or building actions are wired or permitted.

## Proposed protocol (v1)

- `GET /marvy/v1/status`: bridge version, OpenCode readiness, selected model identifier, and model revision. Never include credentials.
- `POST /marvy/v1/pair`: exchange the one-time code for the bridge bearer token.
- `POST /marvy/v1/sessions`: create or return the dedicated Marvy session.
- `POST /marvy/v1/sessions/{id}/prompt`: accept bounded Minecraft context and a user/companion message.
- `POST /marvy/v1/sessions/{id}/cancel`: cancel only the paired Marvy session's active request.

The protocol and port are provisional until implemented and tested. A suggested dedicated bridge port is 4097; it must not be treated as a fixed compatibility guarantee yet.

## Validation still required

- [x] Add the fork-specific application ID (`app.ocmobile.marvy`) and distinct app label.
- [x] Add a fork-specific GitHub Actions workflow for unit tests and a debug APK artifact.
- [ ] Implement pairing UI, token lifecycle, loopback HTTP server, and protocol handlers.
- Implement a Marvy-side HTTP/SSE client in the Fabric mod.
- Add unit tests for pairing expiry/replay/rate limiting, authentication, model resolution, body limits, and action-schema validation.
- Build both projects in CI and test on a physical Android 16 device with both apps installed. CI success alone does not establish Android process/loopback compatibility.
