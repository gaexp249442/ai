import subprocess,sys,time,re,os
import xml.etree.ElementTree as ET
pkg,out=sys.argv[1:3]
def sh(*a): return subprocess.run(['adb','shell',*a],capture_output=True,text=True).stdout
n=0
def shot(name):
    global n; n+=1
    p=f'{out}/{n:02d}-{name}'
    open(p+'.png','wb').write(subprocess.run(['adb','exec-out','screencap','-p'],capture_output=True).stdout)
    sh('uiautomator','dump','/sdcard/u.xml')
    x=sh('cat','/sdcard/u.xml'); open(p+'.xml','w').write(x); return x
def dump():
    sh('uiautomator','dump','/sdcard/u.xml'); return sh('cat','/sdcard/u.xml')
def tap(*texts,idx=0,exact=True):
    x=dump()
    try: r=ET.fromstring(x)
    except Exception as e: print('dump fail',e); return False
    for t in texts:
        hits=[e for e in r.iter('node') if (e.get('text')==t or e.get('content-desc')==t) or (not exact and (t in e.get('text','') or t in e.get('content-desc','')))]
        if len(hits)>idx:
            a,b,c,d=map(int,re.findall(r'\d+',hits[idx].get('bounds')))
            sh('input','tap',str((a+c)//2),str((b+d)//2)); time.sleep(2); return True
    print('not found',texts); return False
def tapxy(x,y): sh('input','tap',str(x),str(y)); time.sleep(2)
def swipe(): sh('input','swipe','540','1800','540','700','300'); time.sleep(1.5)
def back(): sh('input','keyevent','4'); time.sleep(1.5)
exec(open('ci/steps.py',encoding='utf8').read())
