"""Black-box smoke test. Use only on a disposable Android 15 CI emulator."""
import glob
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = 'dev.umar.tgclient'
ENTRY = PACKAGE + '/org.thunderdog.challegram.ApiSetupActivity'
VAULT = 'no_backup/telegram-api.v1'


def adb(*args):
    return subprocess.check_output(['adb', *args], timeout=60).decode(errors='replace').strip()


def shell(*args):
    return adb('shell', *args)


def wait_for(check, description, timeout=50):
    end = time.monotonic() + timeout
    while time.monotonic() < end:
        result = check()
        if result:
            return result
        time.sleep(1)
    raise RuntimeError('Timed out: ' + description)


def fields():
    shell('uiautomator', 'dump', '/data/local/tmp/setup.xml')
    xml = shell('cat', '/data/local/tmp/setup.xml')
    return {node.get('resource-id').split('/')[-1]: node for node in ET.fromstring(xml).iter('node')
            if node.get('resource-id', '').startswith(PACKAGE + ':id/')}


def form():
    nodes = fields()
    return nodes if 'api_save' in nodes and nodes['api_save'].get('enabled') == 'true' else None


def tap(node):
    x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds')))
    shell('input', 'tap', str((x1+x2)//2), str((y1+y2)//2))


def launch():
    shell('am', 'force-stop', PACKAGE)
    time.sleep(2)
    adb('logcat', '-c')
    shell('am', 'start', '-W', '-n', ENTRY)


def accepted():
    return 'TDLib parameters accepted' in adb('logcat', '-d', '-s', 'TgxStartup:I')


def ready():
    wait_for(accepted, 'native TDLib accepting the local parameters')
    wait_for(lambda: 'challegram.MainActivity' in shell('dumpsys', 'activity', 'activities'),
             'main activity')
    time.sleep(3)
    assert shell('pidof', PACKAGE)
    assert 'FATAL EXCEPTION' not in adb('logcat', '-b', 'crash', '-d')


assert shell('getprop', 'ro.kernel.qemu') == '1'
assert shell('getprop', 'ro.build.version.sdk') == '35'
print('Emulator ABIs:', shell('getprop', 'ro.product.cpu.abilist'))
apk, = glob.glob('*.apk')
assert 'Success' in adb('install', '-t', apk)
shell('cmd', 'connectivity', 'airplane-mode', 'enable')
shell('svc', 'wifi', 'disable')
shell('svc', 'data', 'disable')
assert shell('settings', 'get', 'global', 'airplane_mode_on') == '1'
for permission in ('READ_CONTACTS', 'POST_NOTIFICATIONS', 'READ_PHONE_STATE'):
    assert 'android.permission.' + permission + ': granted=true' not in shell('dumpsys', 'package', PACKAGE)
launch()
nodes = wait_for(form, 'first-run gate')
tap(nodes['api_save'])
nodes = wait_for(form, 'validation feedback')
assert nodes['api_error'].get('text')
assert not accepted()
print('Missing settings blocked before TDLib')
tap(nodes['api_id'])
shell('input', 'text', '123456')
if 'mInputShown=true' in shell('dumpsys', 'input_method'):
    shell('input', 'keyevent', 'KEYCODE_BACK')
nodes = wait_for(form, 'ID field')
tap(nodes['api_hash'])
shell('input', 'text', 'abcd')
if 'mInputShown=true' in shell('dumpsys', 'input_method'):
    shell('input', 'keyevent', 'KEYCODE_BACK')
nodes = wait_for(form, 'short hash')
tap(nodes['api_save'])
nodes = wait_for(form, 'validation feedback')
assert nodes['api_error'].get('text') and not accepted()
print('Malformed hash blocked')
# Public synthetic fixture only. Never send an authentication request.
tap(nodes['api_hash'])
shell('input', 'keyevent', 'KEYCODE_MOVE_END')
shell('input', 'text', 'abcd' * 7)
if 'mInputShown=true' in shell('dumpsys', 'input_method'):
    shell('input', 'keyevent', 'KEYCODE_BACK')
tap(wait_for(form, 'save button')['api_save'])
ready()
ciphertext = subprocess.check_output(['adb', 'exec-out', 'run-as', PACKAGE, 'cat', VAULT])
assert len(ciphertext) == 67 and b'abcd' * 8 not in ciphertext
print('Offline startup OK with no optional permissions or Firebase config')
launch()
ready()
print('Cold restart from Android Keystore OK')
shell('am', 'force-stop', PACKAGE)
shell('run-as', PACKAGE, 'dd', 'if=/dev/zero', 'of=' + VAULT, 'bs=67', 'count=1')
launch()
nodes = wait_for(form, 'corrupted settings recovery')
assert nodes['api_error'].get('text') and not accepted()
print('Damaged ciphertext returned to setup')
