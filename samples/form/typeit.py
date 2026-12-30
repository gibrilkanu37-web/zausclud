"""Types into every text box the way Chrome's PDF engine does (click, then keys) and saves pictures."""
import sys, ctypes, pypdfium2 as P, pypdfium2.raw as R, pikepdf
f,out,text=sys.argv[1],sys.argv[2],sys.argv[3]
rects={}; pk=pikepdf.open(f)
for i,p in enumerate(pk.pages):
    for a in p.obj.get('/Annots',[]):
        if a.get('/FT')=='/Tx': rects.setdefault(i,[]).append([float(v) for v in a.Rect])
d=P.PdfDocument(f); d.init_forms(); fe=d.formenv
for i in range(len(d)):
    p=d[i]; w,h=p.get_size()
    R.FORM_OnAfterLoadPage(p.raw,fe.raw)
    for r in rects.get(i,[]):
        x,y=(r[0]+r[2])/2,(r[1]+r[3])/2
        R.FORM_OnMouseMove(fe.raw,p.raw,0,x,y); R.FORM_OnLButtonDown(fe.raw,p.raw,0,x,y); R.FORM_OnLButtonUp(fe.raw,p.raw,0,x,y)
        for c in text[:max(2,int((r[2]-r[0])/7))]: R.FORM_OnChar(fe.raw,p.raw,ord(c),0)
    R.FORM_ForceToKillFocus(fe.raw)
    p.render(scale=1.1,may_draw_forms=True).to_pil().save(f'{out}-{i+1}.png')
