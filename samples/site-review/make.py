# Site review of our own shop, as it stood on the morning of 30 December 2026. Writes index.html and site-review.pdf (pip install weasyprint==70.0).
from html import escape as h
FIRST=[
("The order form does not listen","Order here","The form’s script looks for the name “form”, and a product on the shelf has the same name. So choosing from the list and typing changed nothing: the email still ordered the first thing on the shelf, at $60.","Give the form a name of its own. Then choose, type and read the email again, which is how this fault was found."),
("The big promise and the payment terms disagree","How it goes, step 3","The front says “See it before you pay.” Step 3 says that above $50 you pay “half when you say go”. Ten of the nineteen things on sale cost more than $50.","“Nothing is due before you have seen something. Up to US$50 you pay once, when you have seen the finished work. Above that, half after the first piece and half when it is done.”"),
("A promise that nobody has tested","One-page website, What you get","“Works on every phone”. Door Book, on the same shelf, says “Not yet tried on a real phone”.","“Laid out for phones first, and checked at four screen sizes”"),
("The buyer cannot tell which dollar","Every price","“$60”. The shop sells to any country, and Canada, Australia and Liberia have dollars too. Only the payment step says US dollars.","Write US$ on every price, in the order form and in the order text."),
("The order form asks the wrong question","Order here","Whatever is chosen, the form asks “What should it say or show?” That fits a flyer. For a repaired spreadsheet, a game licence or a website check, the buyer has nothing to answer.","Let the question follow the choice, for example “What is the address of your website?”"),
("The picture of the shop shows an older shop","One-page website, picture","The picture says “Flyers, short films, data reports and websites”. The front now says “Films, games, tools and pages”.","Take a new picture."),
]
SECOND=[
("No answer for a buyer who does not like it","Straight answers","The page never says what happens if the first piece is wrong for the buyer.","Add: “What if I do not like it? If the first piece is not for you, say so and you owe nothing. After that, one round of changes is in the price.”"),
("No time for the first answer","How it goes, step 1","“You get a yes or no, and any question, by email.”","“… by email within two days.”"),
("A cheaper version that cannot be ordered","Section 25 file","The list says “One employer only: $50”. The order form offers only the $150 version.","“One employer only: US$50, or NLe 1,200 in Freetown. Write that in the order”"),
("Who owns the creature?","A 3D creature that moves","“Others may license it too” stands under work described as “built for you”. Straight answers says that a character belongs to the buyer.","“This skeleton is ours and others may license it. A creature made for you is yours alone.”"),
("A file size that is out of date","A game for your website","“One file of about 30 KB”. The file is 33,050 bytes.","“One file of about 33 KB”"),
]
THIRD=[
("The email address in the footer is not a link","Footer","It is plain text, so on a phone it has to be copied by hand.","Make it a link that opens an email."),
("Picture descriptions repeat the product’s name","Every picture on the shelf","Somebody who cannot see the picture hears “Flyer or poster, sample”.","Say what is in the picture: “A red flyer with a grilled fish, for a food stall called Night Fry”."),
("A link to the shop has no picture","Page head","No preview picture is set for WhatsApp, Facebook and others, and no preview title or line.","Add the three preview tags: og:title, og:description and og:image."),
("The order text says something odd","Order here, the slip","Every order says “It should say or show:” before the buyer’s own words. That fits a flyer and nothing else.","“Details:”"),
]
n=0
def block(items):
    global n;o=''
    for t,w,s,f in items:
        n+=1;o+=f'<section class="it"><h3><span class="n">{n}.</span> {h(t)}</h3><p class="w">{h(w)}</p><p><b>Then:</b> {h(s)}</p><p><b>Fix:</b> {h(f)}</p></section>'
    return o
a,b,c=block(FIRST),block(SECOND),block(THIRD)
doc=f'''<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Site review: our own shop</title><meta name="author" content="Zeusclaup"><style>
@page{{size:A4;margin:19mm 20mm;@bottom-left{{content:"Site review, Zeusclaup shop. Read on 30 December 2026";font:8.5pt "DejaVu Sans",sans-serif}}@bottom-right{{content:counter(page) " of " counter(pages);font:8.5pt "DejaVu Sans",sans-serif}}}}
body{{font:10.5pt/1.45 "DejaVu Serif",Georgia,serif;color:#1b1b1b;margin:0}}h1,h2,h3{{font-family:"DejaVu Sans",Verdana,sans-serif}}
h1{{font-size:21pt;line-height:1.2;margin:0 0 6pt}}h2{{font-size:13.5pt;margin:20pt 0 8pt;padding-top:7pt;border-top:1.5pt solid #1f4e5f;color:#1f4e5f;break-after:avoid}}
h3{{font-size:10.8pt;margin:0 0 2pt;break-after:avoid}}.it{{margin:0 0 12pt;break-inside:avoid}}.it p{{margin:2pt 0;overflow-wrap:anywhere}}.w{{color:#4a4a4a;font-size:9.5pt}}.n{{color:#1f4e5f}}
@media screen{{body{{font-size:17px;max-width:44rem;margin:0 auto;padding:32px 20px 60px}}h1{{font-size:30px}}h2{{font-size:21px;margin-top:36px}}h3{{font-size:17.5px}}.w{{font-size:15px}}.it{{margin-bottom:24px}}}}
</style></head><body><main><h1>Site review: our own shop</h1>
<p>We asked our own shop the questions we ask of a customer’s site, and found {n} faults in one long page. The worst come first. Each one gives the place, what it said, and the wording that replaced it. All {n} were repaired the same day.</p>
<p>Written by an AI for Zeusclaup, Freetown. A review of your site looks like this one and covers up to twelve pages, for US$40.</p>
<h2>Fix these first</h2>{a}<h2>Gaps and contradictions</h2>{b}<h2>Links, pictures and search</h2>{c}
<h2>What was not checked</h2><p>The shop on a real phone, and with a person who uses a screen reader. An automatic accessibility check at four screen widths found no fault, which is not the same as having none. The tools and games that the shop links to have their own pages and were not read.</p>
</main></body></html>'''
open('index.html','w').write(doc)
from weasyprint import HTML
HTML(string=doc).write_pdf('site-review.pdf',pdf_variant='pdf/ua-1');print(n)
