#!/bin/bash
set -euo pipefail
project_dir=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$project_dir/backend"
umask 077
if [[ "${1:-}" == "--clipboard" ]]; then
    gemini_key=$(pbpaste)
else
    read -r -s -p 'Paste the full Gemini API key, then press Enter (input is hidden): ' gemini_key
    printf '\n'
fi
access_token=$(openssl rand -hex 24)
# Secrets are passed through stdin, not command arguments or terminal output.
printf '%s\0%s' "$gemini_key" "$access_token" | python3 -c '
import sys,json,urllib.request,urllib.error
from pathlib import Path
parts=sys.stdin.buffer.read().split(b"\0",1)
key=parts[0].decode("utf-8").strip()
for prefix in ("GEMINI_API_KEY=","GOOGLE_API_KEY="):
    if key.startswith(prefix):key=key[len(prefix):].strip()
key=key.strip("\"\x27").strip()
if not key or len(key)>4096 or "\n" in key or "\r" in key:
    sys.exit("No complete key received. Use the AI Studio Copy button, then rerun with --clipboard. Nothing was saved.")
if "..." in key or "\u2022" in key or "\u2026" in key:
    sys.exit("That appears to be a shortened or masked key. Use the Copy button beside the full API key. Nothing was saved.")
request=urllib.request.Request("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite",headers={"x-goog-api-key":key})
try:
    with urllib.request.urlopen(request,timeout=20) as response:model=json.load(response)
    if "generateContent" not in model.get("supportedGenerationMethods",[]):sys.exit("The selected model is not available to this key. Nothing was saved.")
except urllib.error.HTTPError as error:
    sys.exit("Google rejected the key/model check (HTTP %s). Copy the full AI Studio key and verify project access. Nothing was saved." % error.code)
except Exception:
    sys.exit("Could not connect to Google to verify the key. Check your connection. Nothing was saved.")
token=parts[1].decode("ascii")
Path(".dev.vars").write_text("GEMINI_API_KEY="+json.dumps(key)+"\nPRIVATE_ACCESS_TOKEN="+json.dumps(token)+"\nFREE_TIER_CONFIRMED=true\nGEMINI_MODEL=gemini-3.5-flash-lite\n")
print("Key verified; saved privately to backend/.dev.vars. The key was not displayed.")
'
unset gemini_key access_token
