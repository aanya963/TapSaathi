#!/usr/bin/env python3
"""Structural checks only; this is not an Android build or runtime test."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET
root = Path(__file__).resolve().parents[1]
resources = {}
for language in ('values', 'values-hi'):
    path = root / 'app/src/main/res' / language / 'strings.xml'
    entries = ET.parse(path).getroot().findall('string')
    resources[language] = {entry.attrib['name']: entry.text or '' for entry in entries}
    assert len(entries) == len(resources[language]), f'Duplicate strings in {path}'
assert resources['values'].keys() == resources['values-hi'].keys(), 'Localization keys differ'
for name, text in resources['values'].items():
    assert re.findall(r'%\d+\$[ds]', text) == re.findall(r'%\d+\$[ds]', resources['values-hi'][name]), name
for source in (root / 'app/src/main/java').rglob('*.kt'):
    for key in re.findall(r'R\.string\.(\w+)', source.read_text()):
        assert key in resources['values'], f'Missing resource {key} in {source}'
for prefix, count in [('photo', 6), ('size', 4), ('understand', 2)]:
    for step in range(1, count + 1):
        for suffix in ('instruction', 'screen', 'help'):
            assert f'{prefix}_{step}_{suffix}' in resources['values']
manifest = ET.parse(root / 'app/src/main/AndroidManifest.xml').getroot()
permissions = [p.attrib['{http://schemas.android.com/apk/res/android}name'] for p in manifest.findall('uses-permission')]
assert set(permissions) == {'android.permission.RECORD_AUDIO', 'android.permission.SYSTEM_ALERT_WINDOW', 'android.permission.FOREGROUND_SERVICE', 'android.permission.FOREGROUND_SERVICE_SPECIAL_USE', 'android.permission.POST_NOTIFICATIONS', 'android.permission.INTERNET', 'android.permission.FOREGROUND_SERVICE_MICROPHONE', 'android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION'}, permissions
print(f'PASS: {len(resources["values"])} bilingual strings, format arguments, workflow content, and declared voice/overlay permissions')
