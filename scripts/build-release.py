#!/usr/bin/env python3
"""Build, align, sign and verify an APK without exposing signing passwords."""
from pathlib import Path
import hashlib
import json
import os
import secrets
import subprocess
import tempfile

root = Path(__file__).resolve().parents[1]
sdk = Path(os.environ.get('ANDROID_HOME', str(Path.home() / 'Library/Android/sdk')))
versions = sorted((sdk / 'build-tools').glob('*'), key=lambda p: tuple(int(x) for x in p.name.split('.') if x.isdigit()))
if not versions:
    raise SystemExit('Install Android SDK build-tools first.')
tools = versions[-1]
private = root / '.private-signing'
private.mkdir(mode=0o700, exist_ok=True)
private.chmod(0o700)
settings = private / 'signing.json'
keystore = private / 'tapsaath-release.jks'
if not settings.exists():
    if keystore.exists():
        raise SystemExit('Signing password file is missing. Restore it from your private backup.')
    fd = os.open(settings, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    with os.fdopen(fd, 'w') as f:
        json.dump({'password': secrets.token_urlsafe(36), 'alias': 'tapsaath'}, f)
settings.chmod(0o600)
config = json.loads(settings.read_text())
sign_env = dict(os.environ, TAPSAATH_SIGNING_PASSWORD=config['password'])
if not keystore.exists():
    subprocess.run(['keytool', '-genkeypair', '-keystore', str(keystore),
                    '-storetype', 'JKS', '-storepass:env', 'TAPSAATH_SIGNING_PASSWORD',
                    '-keypass:env', 'TAPSAATH_SIGNING_PASSWORD', '-alias', config['alias'],
                    '-keyalg', 'RSA', '-keysize', '3072', '-validity', '10000',
                    '-dname', 'CN=TapSaath Prototype', '-noprompt'], env=sign_env, check=True)
keystore.chmod(0o600)
subprocess.run([str(root / 'gradlew'), ':app:assembleRelease', '--no-daemon', '--max-workers=2'], cwd=root, check=True)
unsigned = Path.home() / 'Library/Caches/TapSaath/app-build/outputs/apk/release/app-release-unsigned.apk'
output = root / 'dist'
output.mkdir(exist_ok=True)
apk = output / 'TapSaath-prototype.apk'
with tempfile.TemporaryDirectory(prefix='tapsaath-sign-') as temp:
    aligned = Path(temp) / 'aligned.apk'
    subprocess.run([str(tools / 'zipalign'), '-P', '16', '-f', '4', str(unsigned), str(aligned)], check=True)
    subprocess.run([str(tools / 'apksigner'), 'sign', '--ks', str(keystore),
                    '--ks-key-alias', config['alias'], '--ks-pass', 'env:TAPSAATH_SIGNING_PASSWORD',
                    '--key-pass', 'env:TAPSAATH_SIGNING_PASSWORD', '--out', str(apk), str(aligned)],
                   env=sign_env, check=True)
subprocess.run([str(tools / 'apksigner'), 'verify', '--verbose', str(apk)], check=True)
subprocess.run([str(tools / 'zipalign'), '-c', '-P', '16', '4', str(apk)], check=True)
digest = hashlib.sha256(apk.read_bytes()).hexdigest()
(output / 'TapSaath-prototype.apk.sha256').write_text(digest + '  ' + apk.name + '\n')
print(f'\nReady to share: {apk} ({apk.stat().st_size / 1024**2:.1f} MB)')
print('Keep .private-signing private and back it up securely; reuse it for future updates.')
print('AI connection details are configured separately in app Settings; no credentials were embedded.')
