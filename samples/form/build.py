"""Makes after.pdf (tagged, fillable) from form.html. Needs: pip install weasyprint pikepdf"""
import re, pikepdf
from weasyprint import HTML
from pikepdf import Name, String, Dictionary, Array
HTML('form.html').write_pdf('raw.pdf', pdf_variant='pdf/ua-1', pdf_forms=True)
src = open('form.html', encoding='utf8').read()
labels = {}
for i, body in re.findall(r'<label for="([^"]+)">(.*?)</label>', src, re.S):
    n = re.search(r'id="%s" name="([^"]+)"' % i, src).group(1)
    say = re.sub(r'\s+', ' ', re.sub('<[^>]+>', ' ', re.sub(r' <span class="h"[^>]*>', '. ', body))).strip()
    if i in ('i1', 'i2', 'i3', 'i4', 'i5'): say = 'Choose up to three items: ' + say
    labels[n] = say
pdf = pikepdf.open('raw.pdf')
form = pdf.Root.AcroForm
zapf = pdf.make_indirect(Dictionary(Type=Name.Font, Subtype=Name.Type1, BaseFont=Name.ZapfDingbats))
if '/DR' not in form: form.DR = Dictionary()
if '/Font' not in form.DR: form.DR.Font = Dictionary()
form.DR.Font.ZaDb = zapf
BOX = 13.04  # 4.6 mm, the size of the drawn box
for p in pdf.pages: p.obj.Tabs = Name.S
for f in form.Fields:
    n = str(f.T)
    f.TU = String(labels[n])
    if re.search(r'name="%s"[^>]* required' % n, src): f.Ff = int(f.get('/Ff', 0)) | 2
    if f.FT == Name.Btn:  # a tick that every viewer draws, and the whole box answers a click
        x0, y0, x1, y1 = [float(v) for v in f.Rect]; cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
        f.Rect = Array([round(v, 3) for v in (cx - BOX/2, cy - BOX/2, cx + BOX/2, cy + BOX/2)])
        on = [k for k in f.AP.N.keys() if k != '/Off'][0]
        def look(ops):
            s = pdf.make_stream(ops); s.Type = Name.XObject; s.Subtype = Name.Form
            s.BBox = Array([0, 0, BOX, BOX]); s.Resources = Dictionary(Font=Dictionary(ZaDb=zapf)); return s
        f.AP = Dictionary(N=Dictionary({on: look(b'q BT /ZaDb 11 Tf 0 g 1.9 2.7 Td (4) Tj ET Q'), '/Off': look(b'')}))
        f.DA = String('/ZaDb 0 Tf 0 g'); f.MK = Dictionary(CA=String('4'))
# The file has not been through a PDF/UA validator, so it does not claim to conform.
x = pdf.Root.Metadata.read_bytes().decode('utf8')
x = re.sub(r'<rdf:Description[^>]*>\s*<(\w+:)?part>1</(\w+:)?part>\s*</rdf:Description>|\s\w+:part="1"|<pdfuaid:part>1</pdfuaid:part>', '', x)
pdf.Root.Metadata = pdf.make_stream(x.encode('utf8'), Type=Name.Metadata, Subtype=Name.XML)
# typed text uses plain Helvetica, which every reader has, instead of a cut-down embedded font
form = pdf.Root.AcroForm
form.DR.Font.Helv = pdf.make_indirect(Dictionary(Type=Name.Font, Subtype=Name.Type1, BaseFont=Name.Helvetica, Encoding=Name.WinAnsiEncoding))
form.DA = String('/Helv 11 Tf 0 g')
for f in form.Fields:
    if f.get('/FT') == Name.Tx: f.DA = String('/Helv 11 Tf 0 g')
pdf.save('after.pdf')
