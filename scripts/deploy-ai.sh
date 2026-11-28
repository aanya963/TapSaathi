#!/bin/bash
set -euo pipefail
project_dir=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$project_dir/backend"
export WRANGLER_SEND_METRICS=false
if [[ ! -f .dev.vars ]]; then echo 'Run scripts/configure-ai.sh first.' >&2; exit 1; fi
# First deployment is fail-closed until secrets are installed.
npx wrangler deploy > .deploy-result.txt
python3 -c '
import json
from pathlib import Path
values={}
for line in Path(".dev.vars").read_text().splitlines():
    if not line or line.startswith("#") or "=" not in line:continue
    key,value=line.split("=",1)
    values[key]=json.loads(value) if value.startswith("\"") else value
assert values.get("FREE_TIER_CONFIRMED")=="true", "Free tier not confirmed"
assert len(values.get("PRIVATE_ACCESS_TOKEN",""))>=32
print(json.dumps({key:values[key] for key in ["GEMINI_API_KEY","PRIVATE_ACCESS_TOKEN"]}))
' | npx wrangler secret bulk
npx wrangler deploy --var FREE_TIER_CONFIRMED:true > .deploy-result.txt
python3 -c '
import json,re
from pathlib import Path
text=Path(".deploy-result.txt").read_text()
match=re.search(r"https://[a-zA-Z0-9.-]+\.workers\.dev",text)
if not match:raise SystemExit("Deployment finished; inspect backend/.deploy-result.txt for the Worker URL.")
Path(".connection.json").write_text(json.dumps({"endpoint":match.group(0)}))
print("Private Worker deployed:",match.group(0))
'
