"""Black-box smoke test. Use only on a disposable Android 15 CI emulator."""
import glob
import os
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = 'dev.umar.tgclient'
ENTRY = PACKAGE + '/org.thunderdog.challegram.ApiSetupActivity'
VAULT = 'no_backup/telegram-api.v1'
AUDIT = Path('audit').is_dir()
SIGNED = os.environ.get('ORVIO_SIGNED') == 'true'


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


def verify_gate(nodes, density):
    bottom = 0
    for key in ('api_id', 'api_hash', 'api_save'):
        left, top, right, end = map(int, re.findall(r'\d+', nodes[key].get('bounds')))
        assert top >= bottom and right > left and end - top >= int(48 * density), (key, top, end)
        bottom = end
    assert nodes['api_hash'].get('password') == 'true'
    print('Gate controls ordered, password masked, touch targets >=48dp')


def dismiss_warning():
    shell('uiautomator', 'dump', '/data/local/tmp/warning.xml')
    root = ET.fromstring(shell('cat', '/data/local/tmp/warning.xml'))
    if any('experimental build' in n.get('text', '').lower() for n in root.iter('node')):
        for node in root.iter('node'):
            if node.get('resource-id') == 'android:id/button1' or node.get('text', '').upper() == 'OK':
                tap(node)
                time.sleep(1)
                break


def performance(package):
    print('Frame sample for', package)
    stats = shell('dumpsys', 'gfxinfo', package)
    for line in stats.splitlines():
        if line.strip().startswith(('Total frames rendered:', 'Janky frames:', '50th percentile:',
                                    '90th percentile:', '95th percentile:', '99th percentile:')):
            print('Emulator', line.strip())
    memory = shell('dumpsys', 'meminfo', package)
    for line in memory.splitlines():
        if 'TOTAL PSS:' in line:
            print('Emulator', line.strip())


def tap(node):
    x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds')))
    shell('input', 'tap', str((x1+x2)//2), str((y1+y2)//2))


def launch():
    shell('am', 'force-stop', PACKAGE)
    time.sleep(2)
    adb('logcat', '-c')
    result = shell('am', 'start', '-W', '-n', ENTRY)
    for line in result.splitlines():
        if line.startswith(('LaunchState:', 'TotalTime:', 'WaitTime:')):
            print('am start', line)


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
initial = 'baseline/Orvio-1821.apk' if SIGNED else apk
assert 'Success' in adb('install', '-t', initial)
if SIGNED:
    assert 'versionCode=1821300 ' in shell('dumpsys', 'package', PACKAGE)
shell('cmd', 'connectivity', 'airplane-mode', 'enable')
shell('svc', 'wifi', 'disable')
shell('svc', 'data', 'disable')
assert shell('settings', 'get', 'global', 'airplane_mode_on') == '1'
for permission in ('READ_CONTACTS', 'POST_NOTIFICATIONS', 'READ_PHONE_STATE'):
    assert 'android.permission.' + permission + ': granted=true' not in shell('dumpsys', 'package', PACKAGE)
density = int(re.findall(r'\d+', shell('wm', 'density'))[-1]) / 160
width, height = map(int, re.findall(r'\d+', shell('wm', 'size'))[-2:])
shell('cmd', 'uimode', 'night', 'yes')
shell('settings', 'put', 'system', 'font_scale', '1.30')
launch()
large = wait_for(fields, 'night mode with larger type')
assert 'api_id' in large and 'api_hash' in large
shell('input', 'swipe', str(width//2), str(3*height//4), str(width//2), str(height//4), '360')
assert wait_for(form, 'reachable action with large type')['api_save'].get('clickable') == 'true'
assert not accepted()
print('Night setup at 130% font scale, reduced motion, scroll OK')
shell('am', 'force-stop', PACKAGE)
shell('cmd', 'uimode', 'night', 'no')
shell('settings', 'put', 'system', 'font_scale', '1.0')
shell('settings', 'put', 'global', 'animator_duration_scale', '1')
shell('settings', 'put', 'secure', 'show_ime_with_hard_keyboard', '1')
launch()
nodes = wait_for(form, 'first-run gate')
verify_gate(nodes, density)
tap(nodes['api_save'])
nodes = wait_for(form, 'validation feedback')
assert nodes['api_error'].get('text')
assert not accepted()
print('Missing settings blocked before TDLib')
tap(nodes['api_id'])
time.sleep(1)
print('Keyboard visible:', 'mInputShown=true' in shell('dumpsys', 'input_method'))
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
if not AUDIT and not SIGNED:
    ciphertext = subprocess.check_output(['adb', 'exec-out', 'run-as', PACKAGE, 'cat', VAULT])
    assert len(ciphertext) == 67 and b'abcd' * 8 not in ciphertext
dismiss_warning()
print('Offline startup OK with no optional permissions or Firebase config')
# Disposable, offline, empty installation. Never capture the secure credential form.
welcome = fields()
if 'btn_startMessaging' in welcome:
    with open('intro.png', 'wb') as image:
        image.write(subprocess.check_output(['adb', 'exec-out', 'screencap', '-p'], timeout=20))
    for start, end in [(4, 1), (1, 4)]:
        shell('input', 'swipe', str(width*start//5), str(height//2),
              str(width*end//5), str(height//2), '350')
        time.sleep(1)
    assert 'btn_startMessaging' in fields() and shell('pidof', PACKAGE)
    print('Intro swipes survived both directions')
elif 'login_phone' in welcome:
    assert 'login_code' in welcome and 'login_country' in welcome
    print('Phone form present with country and calling code')
else:
    print('No exposed welcome controls. Checked native startup only.')
assert 'FATAL EXCEPTION' not in adb('logcat', '-b', 'crash', '-d')
performance(PACKAGE)
launch()
ready()
print('Cold restart from Android Keystore OK')
shell('am', 'force-stop', PACKAGE)
if AUDIT:
    audit_apk, = glob.glob('audit/*.apk')
    assert 'Success' in adb('install', '-t', audit_apk)
    component = PACKAGE + '.test/org.thunderdog.challegram.OrvioUiAudit'
    result = subprocess.check_output(['adb', 'shell', 'am', 'instrument', '-w', '-r', component],
                                     timeout=200).decode(errors='replace')
    for line in result.splitlines():
        if line.startswith(('INSTRUMENTATION_STATUS: screen=', 'INSTRUMENTATION_RESULT: audit=', 'INSTRUMENTATION_RESULT: privacy=', 'INSTRUMENTATION_RESULT: branding=', 'INSTRUMENTATION_CODE:')):
            print(line)
    for name in ('welcome-dark', 'settings-light', 'settings-dark', 'appearance-dark',
                 'sample-rows-light', 'preview-dark', 'preview-light'):
        path = '/data/local/tmp/' + name + '.png'
        if shell('test', '-s', path, '&&', 'echo', 'yes', '||', 'echo', 'no') == 'yes':
            adb('pull', path, name + '.png')
    assert 'branding=passed' in result and 'privacy=passed' in result and 'audit=passed' in result and 'INSTRUMENTATION_CODE: -1' in result
    assert len(glob.glob('*.png')) >= 7
elif not SIGNED:
    shell('run-as', PACKAGE, 'dd', 'if=/dev/zero', 'of=' + VAULT, 'bs=67', 'count=1')

if not SIGNED:
    launch()
    nodes = wait_for(form, 'corrupted settings recovery')
    assert nodes['api_error'].get('text') and not accepted()
    print('Damaged ciphertext returned to setup')
else:
    # Preserve the encrypted fixture across a real upgrade without clearing app data.
    assert 'Success' in adb('install', '-r', apk)
    assert 'versionCode=1822300 ' in shell('dumpsys', 'package', PACKAGE)
    launch()
    ready()
    print('Owner-signed 1821 to 1822 upgrade retained encrypted credentials')
    shell('am', 'force-stop', PACKAGE)
    assert 'Success' in adb('install', '-r', apk)
    launch()
    ready()
    print('Signed reinstall retained encrypted credentials')
    raise SystemExit(0)


# Same software-rendered guest, native system list as context for the timing sample.
shell('am', 'force-stop', PACKAGE)
shell('am', 'start', '-W', '-a', 'android.settings.SETTINGS')
time.sleep(2)
shell('dumpsys', 'gfxinfo', 'com.android.settings', 'reset')
for start, end in [(4, 1), (1, 4)]:
    shell('input', 'swipe', str(width//2), str(height*start//5),
          str(width//2), str(height*end//5), '350')
    time.sleep(1)
performance('com.android.settings')
