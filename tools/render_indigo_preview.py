import math
import os
import subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
FONTS = ROOT / 'app/src/main/res/font'
S = 2
BG = '#121522'
CARD = '#1D2232'
TEXT = '#F0F1FA'
MUTED = '#A4ACC5'
PURPLE = '#AAA0FF'
MINT = '#91F0CD'
CORAL = '#FFB9A9'


def font(size, title=False):
    return ImageFont.truetype(str(FONTS / ('poppins.ttf' if title else 'inter.ttf')), round(size * S))


def box(d, xy, radius, fill, outline=None):
    d.rounded_rectangle(tuple(round(v*S) for v in xy), radius=round(radius*S), fill=fill,
                        outline=outline, width=S)


def line(d, points, fill, width=1):
    d.line([(round(x*S), round(y*S)) for x, y in points], fill=fill, width=round(width*S), joint='curve')


def txt(d, xy, value, size=13, fill=TEXT, title=False):
    d.text((round(xy[0]*S), round(xy[1]*S)), value, font=font(size, title), fill=fill, anchor='lt')


def circle(d, x, y, r, fill, outline=None):
    d.ellipse(tuple(round(v*S) for v in (x-r,y-r,x+r,y+r)), fill=fill, outline=outline, width=S)


def icon(d, x, y, kind, color=PURPLE, r=20):
    circle(d,x,y,r,'#252B3E','#30374D')
    k=r/20
    def ln(p, w=2): line(d,[(x+a*k,y+b*k) for a,b in p],color,w*k)
    def circ(a,b,rr): circle(d,x+a*k,y+b*k,rr*k,color)
    if kind == 'wallet':
        ln([(-9,-6),(8,-6),(9,7),(-9,7),(-9,-6)]); ln([(4,0),(9,0)]); circ(4,0,1.5)
    elif kind == 'food':
        ln([(-8,-8),(-8,-2),(-5,0),(-5,8)]); ln([(-5,-8),(-5,-2)]); ln([(6,-8),(3,-3),(3,8)])
    elif kind == 'bag':
        ln([(-8,-3),(8,-3),(9,8),(-9,8),(-8,-3)]); ln([(-4,-3),(-4,-7),(4,-7),(4,-3)])
    elif kind == 'car':
        ln([(-9,4),(-8,-2),(-5,-7),(5,-7),(8,-2),(9,4),(-9,4)]); circ(-5,6,2); circ(5,6,2)
    elif kind == 'income':
        ln([(0,-9),(0,8),(-6,2)]); ln([(0,8),(6,2)])
    elif kind == 'home':
        ln([(-9,0),(0,-8),(9,0)]); ln([(-6,-1),(-6,8),(6,8),(6,-1)])
    elif kind == 'chart':
        ln([(-8,7),(-8,-7)]); ln([(-8,7),(8,7)]); ln([(-5,2),(-1,-2),(3,0),(8,-7)])
    else:
        ln([(-7,0),(7,0)]); ln([(0,-7),(0,7)])


def gradient(im, xy, colors, radius):
    x,y,xx,yy=[round(v*S) for v in xy]; w,h=xx-x,yy-y
    from PIL import ImageColor
    a,b=map(ImageColor.getrgb,colors)
    g=Image.new('RGB',(w,h)); gd=ImageDraw.Draw(g)
    for i in range(w):
        t=i/max(1,w-1); c=tuple(round(a[j]*(1-t)+b[j]*t) for j in range(3))
        gd.line((i,0,i,h),fill=c)
    mask=Image.new('L',(w,h)); ImageDraw.Draw(mask).rounded_rectangle((0,0,w-1,h-1),radius*S,fill=255)
    im.paste(g,(x,y),mask)


def base():
    im=Image.new('RGB',(360*S,720*S),BG); d=ImageDraw.Draw(im)
    txt(d,(20,12),'9:41',11); txt(d,(296,12),'●  ▰',11,MUTED)
    return im,d


def nav(d, selected=0):
    box(d,(24,658,336,706),24,CARD,'#30374D')
    for i,(label,kind) in enumerate([('Transactions','home'),('Analytics','chart'),('Settings','plus')]):
        x=76+i*104
        if i==selected: box(d,(x-49,662,x+49,702),20,'#343254')
        icon(d,x,674,kind,PURPLE if i==selected else MUTED,9)
        f=font(9); width=d.textlength(label,font=f)/S
        txt(d,(x-width/2,686),label,9,PURPLE if i==selected else MUTED)


def dashboard():
    im,d=base(); txt(d,(20,40),'TRANSACTIONS',10,PURPLE,True); txt(d,(20,56),'December 2026',23,TEXT,True)
    icon(d,323,66,'plus',PURPLE,17)
    gradient(im,(20,100,340,260),('#6555E8','#292D83'),25)
    d=ImageDraw.Draw(im)
    txt(d,(38,116),'Total balance',13,'#E4DFFF'); txt(d,(38,137),'8,350 MAD',26,'#FFFFFF',True)
    txt(d,(38,173),'Across all accounts',10,'#DDD8FF')
    line(d,[(235,166),(248,157),(259,161),(270,149),(280,152),(292,139),(304,145),(322,126)],MINT,2)
    line(d,[(38,192),(322,192)],'#7770D1')
    txt(d,(38,204),'↓  Income',11,'#D8FFF0'); txt(d,(38,222),'10,850 MAD',15,'#FFFFFF',True)
    txt(d,(190,204),'↑  Expenses',11,'#FFE0D7'); txt(d,(190,222),'3,520 MAD',15,'#FFFFFF',True)
    for y,heading,items in [(282,'Income sources',[('Salary','10,850 MAD','income'),('Add','','plus')]),
                            (390,'Accounts',[('Cash','1,250 MAD','wallet'),('Bank','7,100 MAD','wallet'),('Add','','plus')]),
                            (500,'Expenses',[('Food','1,420 MAD','food'),('Shopping','980 MAD','bag'),('Transport','620 MAD','car'),('Add','','plus')])]:
        txt(d,(20,y),heading,15,TEXT,True)
        for i,(label,amount,kind) in enumerate(items):
            x=51+i*79; icon(d,x,y+43,kind,[MINT,PURPLE,CORAL,MUTED][i],20)
            for yy,st,sz,col in [(y+68,label,10,TEXT),(y+81,amount,8,MUTED)]:
                if st: txt(d,(x-d.textlength(st,font=font(sz))/S/2,yy),st,sz,col)
    nav(d); return im


def sheet(kind):
    im=dashboard(); overlay=Image.new('RGB',im.size,'#080A12'); im=Image.blend(im,overlay,.55); d=ImageDraw.Draw(im)
    box(d,(8,165,352,714),26,CARD,'#30374D'); box(d,(157,175,203,179),2,'#596079')
    if kind=='expense':
        txt(d,(25,197),'Create Expense',19,TEXT,True); icon(d,140,259,'wallet',PURPLE,23)
        txt(d,(175,253),'→',17,MUTED); icon(d,218,259,'food',CORAL,23)
        txt(d,(28,300),'20 MAD',30,TEXT,True)
        for y,label,value in [(359,'Date','Today'),(401,'Subcategory','Lunch'),(443,'Comment','Tagine')]:
            txt(d,(28,y),label,12,MUTED); txt(d,(235,y),value,12); line(d,[(28,y+24),(330,y+24)],'#30374D')
        for i,key in enumerate(['1','2','3','4','5','6','7','8','9','.','0','⌫']):
            x=28+(i%3)*102; y=485+(i//3)*48; box(d,(x,y,x+94,y+41),12,'#292F43'); txt(d,(x+42,y+12),key,16)
    else:
        txt(d,(26,199),'Voice entry',19,TEXT,True); txt(d,(26,233),'Review your transaction',12,MUTED)
        for i in range(37):
            h=8+28*abs(math.sin(i*1.73))*abs(math.sin(i*.31))
            box(d,(30+i*8,294-h/2,34+i*8,294+h/2),2,PURPLE)
        txt(d,(28,332),'“I ate tagine for 20 dirhams”',13,TEXT)
        for y,label,value in [(390,'From','Cash'),(444,'To','Food · Tagine'),(498,'Amount','20 MAD')]:
            box(d,(26,y,334,y+46),13,'#252B3E'); txt(d,(40,y+15),label,12,MUTED); txt(d,(200,y+15),value,13)
        box(d,(26,609,334,660),25,PURPLE); txt(d,(116,626),'Create transaction',13,'#17152C',True)
    return im


def analytics():
    im,d=base(); txt(d,(20,42),'OVERVIEW',10,PURPLE,True); txt(d,(20,58),'Analytics',24,TEXT,True)
    box(d,(20,104,340,144),20,CARD)
    for i,m in enumerate(['Oct','Nov','Dec','Jan']):
        x=29+i*77
        if i==2: box(d,(x,110,x+68,138),14,'#393460')
        txt(d,(x+22,117),m,11,PURPLE if i==2 else MUTED)
    box(d,(20,158,340,358),22,CARD,'#30374D'); txt(d,(37,175),'Balance trend',13,MUTED)
    txt(d,(37,194),'8,350 MAD',23,TEXT,True)
    for y in [249,277,305,333]: line(d,[(38,y),(321,y)],'#30374D')
    line(d,[(39,320),(69,310),(92,315),(122,287),(146,292),(176,268),(203,280),(232,254),(261,263),(290,235),(320,226)],PURPLE,3)
    for y,label,amount,col in [(376,'Income','10,850 MAD',MINT),(438,'Expenses','3,520 MAD',CORAL)]:
        box(d,(20,y,340,y+52),16,CARD); icon(d,45,y+26,'income',col,14); txt(d,(67,y+17),label,12,MUTED); txt(d,(222,y+17),amount,13,TEXT,True)
    txt(d,(20,516),'Expense categories',15,TEXT,True)
    for y,label,amount,kind in [(544,'Food','1,420 MAD','food'),(598,'Shopping','980 MAD','bag')]:
        box(d,(20,y,340,y+46),14,CARD); icon(d,42,y+23,kind,PURPLE,14); txt(d,(64,y+15),label,12); txt(d,(238,y+15),amount,11,MUTED)
    nav(d,1); return im


def launch():
    im=Image.new('RGB',(360*S,720*S)); gradient(im,(0,0,360,720),('#6555E8','#292D83'),0); d=ImageDraw.Draw(im)
    circle(d,180,330,53,'#8275F2'); icon(d,180,330,'wallet','#FFFFFF',38)
    label='Where Did It Go?'; w=d.textlength(label,font=font(21,True))/S
    txt(d,(180-w/2,399),label,21,'#FFFFFF',True); return im


def main():
    scenes=[('Welcome','A calmer start',launch()),('Dashboard','Your money at a glance',dashboard()),
            ('Create expense','Every detail in one place',sheet('expense')),('Voice entry','Speak, review and save',sheet('voice')),
            ('Analytics','See the bigger picture',analytics()),('Dashboard','Back to your overview',dashboard())]
    frames=[]
    for label,caption,screen in scenes:
        canvas=Image.new('RGB',(720,1280),'#10121F'); d=ImageDraw.Draw(canvas)
        # Subtle ambient light behind the device.
        for y in range(1280):
            t=max(0,1-abs(y-550)/650); d.line((0,y,720,y),fill=(16+int(8*t),18+int(6*t),31+int(22*t)))
        d.text((36,24),'WHERE DID IT GO?  /  UI PREVIEW',font=ImageFont.truetype(str(FONTS/'inter.ttf'),16),fill=PURPLE)
        d.rounded_rectangle((94,87,626,1145),radius=36,fill='#080A12',outline='#44435D',width=2)
        mask=Image.new('L',(510,1020)); ImageDraw.Draw(mask).rounded_rectangle((0,0,509,1019),radius=27,fill=255)
        canvas.paste(screen.resize((510,1020),Image.Resampling.LANCZOS),(105,104),mask)
        d=ImageDraw.Draw(canvas); f=ImageFont.truetype(str(FONTS/'poppins.ttf'),30)
        d.text((36,1161),label,font=f,fill=TEXT)
        d.text((36,1206),caption+'  ·  Sample data',font=ImageFont.truetype(str(FONTS/'inter.ttf'),18),fill=MUTED)
        frames.append(canvas)
    ff=Path(os.environ['TEMP'])/'money-demo-tools/imageio_ffmpeg/binaries/ffmpeg-win-x86_64-v9.0.2.exe'
    out=ROOT/'Where-Did-It-Go-Indigo-Preview.mp4'
    cmd=[str(ff),'-y','-f','rawvideo','-pix_fmt','rgb24','-s','720x1280','-r','24','-i','-',
         '-c:v','libx264','-threads','4','-preset','fast','-crf','20','-pix_fmt','yuv420p','-movflags','+faststart',str(out)]
    p=subprocess.Popen(cmd,stdin=subprocess.PIPE,stderr=subprocess.DEVNULL)
    duration=72; total=duration*len(frames)
    for n in range(total):
        idx=n//duration; pos=n%duration; im=frames[idx].copy()
        if idx and pos<12:
            t=pos/12; t=t*t*(3-2*t); im=Image.blend(frames[idx-1],im,t)
        if idx==3 and pos>=12:
            d=ImageDraw.Draw(im)
            # Animate the voice waveform inside the preview device.
            d.rectangle((140,498,577,541),fill=CARD)
            for j in range(37):
                h=4+17*abs(math.sin(j*.82+pos*.22))*abs(math.sin(j*.31+pos*.09))
                x=149+j*11.3
                d.rounded_rectangle((x,519-h,x+4,519+h),radius=2,fill=PURPLE)
        if idx in (1,2,4) and 18<=pos<=38:
            t=(pos-18)/20; x,y={1:(563,198),2:(415,470),4:(421,335)}[idx]
            layer=Image.new('RGBA',im.size); d=ImageDraw.Draw(layer)
            r=6+24*t; d.ellipse((x-r,y-r,x+r,y+r),outline=(170,160,255,round(160*(1-t))),width=3)
            im=Image.alpha_composite(im.convert('RGBA'),layer).convert('RGB')
        d=ImageDraw.Draw(im); d.rounded_rectangle((36,1250,684,1254),2,fill='#303047')
        d.rounded_rectangle((36,1250,36+648*(n+1)/total,1254),2,fill=PURPLE)
        p.stdin.write(im.tobytes())
    p.stdin.close()
    if p.wait(): raise RuntimeError('Video encoding failed')


if __name__=='__main__': main()
