# Private TapSaath Gemini Worker

POST `/api/guide`: bounded JPEG screenshot + task/current instruction/language,
returns validated structured guidance. GET `/api/status`: authenticated model
availability probe. All endpoints fail closed without a >=32-character access
token, configured model, and explicit FREE_TIER_CONFIRMED=true.

Selected model: `gemini-3.5-flash-lite`. Google 2.5 Flash metadata was visible but
inference returned 404 for a new account; 3.8 Flash timed out. The faster 3.5
Flash-Lite was verified in Google's current free-tier pricing, available to this
account, and returned valid guidance for a generated dummy image. It is the
configured choice, not an automatic fallback. Keep paid billing off. Metadata
availability alone does not establish inference access or free-tier eligibility.

```sh
npm ci
npm run check
npm test
# From the project root, with a confirmed free-tier account:
./scripts/configure-ai.sh --clipboard
# Authorize Cloudflare once if needed:
cd backend && npx wrangler login
# From project root:
./scripts/deploy-ai.sh
python3 scripts/pair-ai.py
```

`configure-ai.sh` reads the copied key privately, verifies model metadata and writes
the ignored `.dev.vars`. Deploy installs only the two necessary Worker secrets and
sets the explicit free-tier confirmation. Pairing writes only the private access
token and URL into the debug app, never the Gemini key. Do not publish `.dev.vars`,
`.connection.json` or token values. Revoke the token if the APK/device is shared.

No images are logged or stored by Worker code. Observability is disabled. Input
stream size, actual JPEG dimensions, JSON types and bounds are validated. There is
a 35-second upstream timeout, error handling for quota/rate limits and malformed
responses, and a native 4/minute limiter. Limits are approximate and per location;
this is not production-wide quota isolation or strong public-client authentication.
Do not remove token protection or deploy an anonymous AI proxy.

Default tests use fake upstream responses. Explicit `node test-worker.mjs` uploads
only `test/fixtures/demo-settings.jpg` to the configured service; it is a live
request and must only run after free-tier verification. Do not use real phone data
for that fixture. `test-live.mjs` is a troubleshooting tool for the same fixture.

Sources:
- https://ai.google.dev/gemini-api/docs/pricing#gemini-3.5-flash-lite
- https://developers.cloudflare.com/workers/runtime-apis/bindings/rate-limit/
