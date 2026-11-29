#!/usr/bin/env python3
"""Pair a debug APK without displaying the private access token or upstream key."""
from pathlib import Path
import json,subprocess,sys,urllib.request
# Optional: -d for a USB phone, -e for an emulator. Without it, adb uses the only connected device.
target=sys.argv[1:]
if target not in ([],['-d'],['-e']):raise SystemExit('Usage: pair-ai.py [-d|-e]')
root=Path(__file__).resolve().parents[1]
endpoint=json.loads((root/'backend/.connection.json').read_text())['endpoint']
values={}
for line in (root/'backend/.dev.vars').read_text().splitlines():
    if '=' in line and not line.startswith('#'):
        name,value=line.split('=',1)
        values[name]=json.loads(value) if value.startswith('"') else value
access=values['PRIVATE_ACCESS_TOKEN']
req=urllib.request.Request(endpoint+'/api/status',headers={'Authorization':'Bearer '+access,'User-Agent':'TapSaath-Setup/1.0'})
with urllib.request.urlopen(req,timeout=20) as response:
    status=json.load(response)
assert status.get('ready') is True
adb=str(Path.home()/'Library/Android/sdk/platform-tools/adb')
subprocess.run([adb,*target,'shell','run-as','in.tapsaath','mkdir','-p','files'],check=True,capture_output=True)
data=json.dumps({'endpoint':endpoint,'token':access,'freeTierVerified':True}).encode()
p=subprocess.run([adb,*target,'shell','run-as','in.tapsaath','sh','-c',"'cat > files/pairing.json'"],input=data,capture_output=True)
if p.returncode:raise SystemExit('Pairing failed; install the debug APK and retry. No secret was printed.')
print('Private AI connection ready; pairing file written to the debug app. No secret was printed.')
