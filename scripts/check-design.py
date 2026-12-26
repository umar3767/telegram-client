"""Check the actual built-in Android and Telegram X palettes with WCAG sRGB contrast."""
from pathlib import Path
from xml.etree import ElementTree

src = Path(__file__).resolve().parents[1] / 'app/src/main'


def luminance(color):
    assert color[0] == '#' and len(color) == 7, color
    channels = [int(color[i:i+2], 16) / 255 for i in (1, 3, 5)]
    linear = [c / 12.92 if c <= .04045 else ((c + .055) / 1.055) ** 2.4 for c in channels]
    return sum(c * weight for c, weight in zip(linear, (.2126, .7152, .0722)))


def contrast(colors, pairs):
    for foreground, background in pairs:
        low, high = sorted(luminance(colors[key]) for key in (foreground, background))
        ratio = (high + .05) / (low + .05)
        assert ratio >= 4.5, (foreground, background, ratio)


for folder, name in [('values', 'Classic'), ('values-night', 'Night Blue')]:
    android = {c.get('name').removeprefix('orvio_'): c.text for c in
               ElementTree.parse(src / 'res' / folder / 'orvio.xml').findall('color')}
    contrast(android, [('title', 'canvas'), ('muted', 'canvas'), ('muted', 'surface'),
                       ('error', 'canvas'), ('accent', 'canvas'), ('on_accent', 'accent')])
    colors = {}
    theme = (src / 'other/themes' / (name + '.tgx-theme')).read_text()
    for row in theme.split('\n#\n')[1].splitlines():
        keys, value = row.split(': ')
        for key in keys.split(', '):
            assert key not in colors, key
            colors[key] = value
    contrast(colors, [('text', 'filling'), ('textLight', 'filling'), ('chatListAction', 'filling'),
                      ('textPlaceholder', 'background'), ('textLink', 'filling'),
                      ('headerText', 'headerBackground'), ('headerTabInactiveText', 'headerBackground'),
                      ('headerTabActiveText', 'headerBackground'), ('headerLightText', 'headerLightBackground'),
                      ('badgeText', 'badge'), ('badgeMutedText', 'badgeMuted'), ('promoContent', 'promo'),
                      ('bubbleIn_text', 'bubbleIn_background'), ('bubbleIn_time', 'bubbleIn_background'),
                      ('bubbleOut_text', 'bubbleOut_background'), ('bubbleOut_time', 'bubbleOut_background'),
                      ('bubbleOut_textLink', 'bubbleOut_background'),
                      ('bubbleIn_blockQuoteText', 'bubbleIn_background'), ('bubbleOut_blockQuoteText', 'bubbleOut_background'),
                      ('textNegative', 'filling'), ('textSecure', 'filling'), ('inputActive', 'filling'),
                      ('background_text', 'background'), ('background_textLight', 'background'),
                      ('snackbarUpdateText', 'snackbarUpdate'), ('snackbarUpdateAction', 'snackbarUpdate'),
                      ('tooltip_text', 'tooltip'), ('tooltip_textLink', 'tooltip'), ('fileContent', 'file'),
                      ('badgeFailedText', 'badgeFailed'), ('bubbleOut_fileContent', 'bubbleOut_file')])
    for gate, client in [('canvas', 'background'), ('title', 'text'), ('accent', 'promo'),
                         ('muted', 'textLight'), ('surface', 'filling'), ('error', 'textNegative')]:
        assert android[gate] == colors[client], (name, gate, client)
    print(name, 'setup and client text contrast passed')
