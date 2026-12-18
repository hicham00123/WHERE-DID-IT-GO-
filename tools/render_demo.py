import math
import os
import subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
FFMPEG = next(Path(os.environ['TEMP']).glob('money-demo-tools/imageio_ffmpeg/binaries/*.exe'))
FONT = Path('C:/Windows/Fonts')
BG = '#242628'
CARD = '#323436'
TEXT = '#dedfe1'
MUTED = '#a8abb0'
LINE = '#3c3e41'
WHITE = '#e0e1e3'
GREEN = '#72d4ac'


def font(size, bold=False):
    return ImageFont.truetype(str(FONT / ('segoeuib.ttf' if bold else 'segoeui.ttf')), size)


def label(d, xy, text, size=16, color=TEXT, bold=False, anchor=None):
    d.text(xy, text, font=font(size, bold), fill=color, anchor=anchor)


def card(d, box, fill=CARD, radius=18, outline=LINE):
    d.rounded_rectangle(box, radius, fill=fill, outline=outline, width=1)


def nav(d, active):
    card(d, (20, 730, 340, 785), '#2c2e30', 28)
    for x, icon, name in [(75, '↔', 'Transactions'), (180, '◴', 'Analytics'), (285, '⚙', 'Settings')]:
        if name == active:
            card(d, (x-49, 734, x+49, 781), '#222426', 23, '#292b2d')
        label(d, (x, 744), icon, 19, TEXT if name == active else MUTED, True, 'mm')
        label(d, (x, 766), name, 11, TEXT if name == active else MUTED, True, 'mm')


def base():
    im = Image.new('RGB', (360, 800), BG)
    d = ImageDraw.Draw(im)
    label(d, (18, 12), '9:41', 13, TEXT, True)
    label(d, (342, 12), '▰  ▮', 13, TEXT, True, 'ra')
    return im, d


def analytics():
    im, d = base()
    label(d, (18, 48), 'Analytics', 30, TEXT, True)
    label(d, (320, 55), '+  ≋', 19, MUTED, True, 'ra')
    card(d, (16, 101, 344, 143), '#2b2d2f', 20)
    label(d, (30, 111), 'Oct     Nov     Dec 2026     Jan', 15, MUTED, True)
    label(d, (180, 171), 'Total balance', 15, MUTED, anchor='mm')
    label(d, (180, 205), '8,350 MAD', 32, TEXT, True, 'mm')
    label(d, (180, 238), '▲  1,240 MAD', 14, GREEN, True, 'mm')
    card(d, (16, 266, 344, 409))
    points = [(32, 369), (72, 360), (112, 370), (150, 331), (190, 343), (233, 311), (275, 320), (326, 286)]
    for y in (302, 335, 369):
        d.line((32, y, 327, y), fill=LINE)
    d.line(points, fill=WHITE, width=3, joint='curve')
    label(d, (32, 384), 'Jul        Aug        Sep        Oct        Nov        Dec', 10, MUTED)
    card(d, (16, 424, 344, 555))
    label(d, (30, 436), 'Income vs expenses', 17, TEXT, True)
    for y, title, width, amount in [(472, 'Income', 250, '10,850 MAD'), (513, 'Expenses', 90, '3,520 MAD')]:
        label(d, (30, y), title, 12, MUTED)
        label(d, (327, y), amount, 12, TEXT, True, 'ra')
        card(d, (30, y+18, 328, y+25), '#414345', 4, '#414345')
        card(d, (30, y+18, 30+width, y+25), '#bfc2c5', 4, '#bfc2c5')
    card(d, (16, 570, 344, 700))
    label(d, (30, 582), 'Spending by category', 17, TEXT, True)
    for y, name, val in [(614, 'Food', '225 MAD'), (651, 'Transport', '222 MAD')]:
        label(d, (32, y), '●  ' + name, 15, MUTED)
        label(d, (326, y), val, 15, TEXT, True, 'ra')
    nav(d, 'Analytics')
    return im


def voice():
    im, d = base()
    label(d, (18, 49), 'December 2026', 28, '#777a7d', True)
    for y in (113, 200, 287, 374):
        card(d, (18, y, 342, y+64), '#292b2d', 16, '#292b2d')
    veil = Image.new('RGBA', im.size, (0, 0, 0, 105))
    im = Image.alpha_composite(im.convert('RGBA'), veil).convert('RGB')
    d = ImageDraw.Draw(im)
    card(d, (0, 420, 360, 810), CARD, 26)
    card(d, (153, 431, 207, 435), MUTED, 2, MUTED)
    for x in range(88, 274, 5):
        if 157 < x < 203:
            continue
        h = 4 + int(8 * abs(math.sin(x * .18)))
        d.line((x, 474-h//2, x, 474+h//2), fill=MUTED, width=2)
    card(d, (161, 455, 199, 493), '#4050ff', 12, '#4050ff')
    label(d, (180, 474), '≋', 22, 'white', True, 'mm')
    card(d, (113, 507, 247, 541), '#292b2d', 16)
    label(d, (180, 523), 'الدارجة · Darija ▾', 14, TEXT, True, 'mm')
    label(d, (180, 561), 'Describe the transaction', 18, TEXT, True, 'mm')
    label(d, (180, 597), 'كليت طاجين ب 20 درهم بالكاش', 16, MUTED, False, 'mm')
    label(d, (180, 630), 'Type instead     Review', 14, TEXT, True, 'mm')
    card(d, (20, 663, 340, 705), WHITE, 22, WHITE)
    label(d, (180, 684), 'Review transaction', 15, BG, True, 'mm')
    return im


def debts():
    im, d = base()
    label(d, (18, 48), '‹', 30, MUTED, True)
    label(d, (18, 91), 'Debt & owed', 29, TEXT, True)
    label(d, (18, 134), 'Loans, unpaid purchases and repayments', 13, MUTED)
    card(d, (16, 165, 174, 247))
    card(d, (186, 165, 344, 247))
    label(d, (29, 177), 'Owed to you', 13, MUTED)
    label(d, (29, 199), '60 MAD', 21, TEXT, True)
    label(d, (199, 177), 'You owe', 13, MUTED)
    label(d, (199, 199), '100 MAD', 21, TEXT, True)
    card(d, (16, 263, 344, 307), WHITE, 22, WHITE)
    label(d, (180, 285), 'Add debt or receivable', 15, BG, True, 'mm')
    for x, text in [(44, 'All'), (113, 'Owed to you'), (240, 'You owe')]:
        label(d, (x, 332), text, 14, MUTED, True, 'mm')
    for y, name, desc in [(362, 'Youssef', '1 record · Owed to you 60 MAD'), (452, 'Sara', '1 record · You owe 100 MAD')]:
        card(d, (16, y, 344, y+76))
        label(d, (30, y+9), name, 19, TEXT, True)
        label(d, (30, y+39), desc, 13, MUTED)
        label(d, (326, y+35), '›', 22, MUTED, True, 'mm')
    card(d, (16, 550, 344, 685))
    label(d, (30, 564), 'Salary', 18, TEXT, True)
    label(d, (30, 597), 'Tagged for repayments', 14, MUTED)
    label(d, (30, 626), 'Track payments and history', 14, TEXT)
    nav(d, 'Transactions')
    return im


def frame(screen, title, subtitle, index, progress):
    w, h = 720, 1280
    out = Image.new('RGB', (w, h), '#17191b')
    glow = Image.new('RGBA', (w, h))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((70, 220, 650, 1020), fill=(65, 83, 82, 95))
    glow = glow.filter(ImageFilter.GaussianBlur(90))
    out = Image.alpha_composite(out.convert('RGBA'), glow).convert('RGB')
    d = ImageDraw.Draw(out)
    label(d, (360, 36), 'WHERE DID IT GO?', 15, MUTED, True, 'ma')
    label(d, (360, 70), title, 34, TEXT, True, 'ma')
    ph = 866
    pw = round(ph * 360/800)
    x, y = (w-pw)//2, 145
    d.rounded_rectangle((x-9, y-9, x+pw+9, y+ph+9), 32, fill='#111315', outline='#505355', width=2)
    resized = screen.resize((pw, ph), Image.Resampling.LANCZOS)
    mask = Image.new('L', (pw, ph))
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, pw-1, ph-1), 24, fill=255)
    out.paste(resized, (x, y), mask)
    d = ImageDraw.Draw(out)
    label(d, (360, 1050), subtitle, 20, TEXT, False, 'ma')
    label(d, (360, 1100), 'Animated walkthrough', 14, MUTED, False, 'ma')
    for i in range(4):
        xx = 284 + i*40
        d.rounded_rectangle((xx, 1150, xx+28, 1155), 3, fill=WHITE if i <= index else LINE)
    d.rounded_rectangle((60, 1200, 660, 1205), 3, fill=LINE)
    if progress > 0:
        d.rounded_rectangle((60, 1200, 60+int(600*progress), 1205), 3, fill=WHITE)
    return out


def main():
    home = Image.open(ROOT / 'design-preview.png').convert('RGB').resize((360, 800), Image.Resampling.LANCZOS)
    scenes = [home, voice(), analytics(), debts()]
    titles = ['Your dashboard', 'Add by voice', 'Explore analytics', 'Track debts']
    subtitles = ['See income, accounts and expenses.', 'Review the name, amount and account.', 'Compare spending and balance trends.', 'Follow people and repayments.']
    output = ROOT / 'Where-Did-It-Go-Demo.mp4'
    cmd = [str(FFMPEG), '-y', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-s', '720x1280', '-r', '24', '-i', '-', '-c:v', 'libx264', '-threads', '4', '-preset', 'fast', '-crf', '21', '-pix_fmt', 'yuv420p', '-movflags', '+faststart', str(output)]
    proc = subprocess.Popen(cmd, stdin=subprocess.PIPE, stderr=subprocess.DEVNULL)
    for n in range(480):
        index = min(3, n//120)
        current = frame(scenes[index], titles[index], subtitles[index], index, n/479)
        local = n % 120
        if index > 0 and local < 10:
            previous = frame(scenes[index-1], titles[index-1], subtitles[index-1], index-1, n/479)
            current = Image.blend(previous, current, (local+1)/10)
        proc.stdin.write(current.tobytes())
    proc.stdin.close()
    if proc.wait() != 0:
        raise RuntimeError('Video encoding failed')
    print(output)


if __name__ == '__main__':
    main()
