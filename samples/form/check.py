"""Reads after.pdf and fails loudly if a basic part of an accessible form is missing. Not a full PDF/UA validator."""
import sys, pikepdf
from collections import Counter
pdf = pikepdf.open(sys.argv[1]); R = pdf.Root; bad = []; tags = Counter(); order = []; objr = set()
def walk(e, path):
    if isinstance(e, pikepdf.Array):
        for k in e: walk(k, path)
    elif isinstance(e, pikepdf.Dictionary):
        if e.get('/Type') == '/OBJR':
            objr.add(e.Obj.objgen); order.append(str(e.Obj.get('/T'))); 
            if path[-1] != '/Form': bad.append('field %s is under %s' % (e.Obj.get('/T'), path[-1]))
        elif '/S' in e:
            tags[str(e.S)] += 1
            if '/K' in e: walk(e.K, path + [str(e.S)])
if '/StructTreeRoot' not in R: sys.exit('NOT TAGGED: a screen reader gets no headings, no lists, no order')
walk(R.StructTreeRoot.K, ['root'])
if not R.get('/Lang'): bad.append('no language')
if not pdf.docinfo.get('/Title'): bad.append('no title')
if not (R.get('/ViewerPreferences') or {}).get('/DisplayDocTitle'): bad.append('title not shown')
names = []
for f in R.AcroForm.Fields:
    names.append(str(f.T))
    if not f.get('/TU'): bad.append('no spoken name: %s' % f.T)
    if f.objgen not in objr: bad.append('field outside the tag tree: %s' % f.T)
print('tags', dict(tags)); print('fields in reading order', order); print('order matches', order == names)
print('FAULTS', bad) if bad else print('PASS', len(names), 'fields')
