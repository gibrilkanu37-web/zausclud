import re,sys,json,datetime as D
from collections import Counter
from openpyxl import Workbook,load_workbook
from openpyxl.styles import Font,PatternFill,Alignment,Border,Side
from openpyxl.chart import BarChart,Reference
from openpyxl.worksheet.table import Table,TableStyleInfo
S=sys.argv[1];w=load_workbook(S+"/before.xlsx").active
MON={m:i for i,m in enumerate("jan feb mar apr may jun jul aug sep oct nov dec".split(),1)};cnt=Counter();raw=[];mon=None
CAN=["Drain cleaning","Water heater","Leak repair","Toilet repair","Pipe replacement","Inspection"]
KEY=[("drain",0),("htr",1),("w/h",1),("heater",1),("leak",2),("toilet",3),("wc",3),("pipe",4),("insp",5)]
def date(v):
    if isinstance(v,(D.datetime,D.date)):return v.date() if isinstance(v,D.datetime) else v
    v=str(v).strip();cnt["dates typed as text turned into real dates"]+=1
    for f in("%m/%d/%y","%m-%d-%Y","%Y-%m-%d"):
        try:return D.datetime.strptime(v,f).date()
        except ValueError:pass
    return D.datetime.strptime(v+" 2026","%b %d %Y").date()
def money(v):
    if v is None:return None
    if isinstance(v,str):cnt["amounts typed as text turned into numbers"]+=1;return float(re.sub(r"[^\d.]","",v))
    return float(v)
def hours(v):
    if isinstance(v,str):
        cnt["hours typed as text turned into numbers"]+=1
        if ":" in v:a,b=v.split(":");return int(a)+int(b)/60
        return float(re.sub(r"[^\d.]","",v))
    return float(v)
def paid(v):
    if v is None:return "Not stated"
    return "Paid" if str(v).strip().lower() in("y","yes","paid") else "Unpaid"
names={}
def norm(c):return re.sub(r"\s+"," ",str(c)).strip().lower()
rows=list(w.iter_rows(min_row=2,max_col=7))
for r in rows:
    c=r[1].value
    if c and norm(c)!="customer":names.setdefault(norm(c),Counter())[re.sub(r"\s+"," ",str(c)).strip()]+=1
def best(c):
    o=names[norm(c)];m=[x for x in o if x not in(x.upper(),x.lower())] or list(o);p=max(m,key=lambda x:o[x])
    if p!=c:cnt["customer names brought to one spelling"]+=1
    return p
for r in rows:
    v=[c.value for c in r]
    if v[1] is None or norm(v[1])=="customer":continue
    j=str(v[2]).lower();k=next(i for s,i in KEY if s in j)
    if CAN[k]!=v[2]:cnt["job names brought to one of six"]+=1
    d=date(v[0]);raw.append(dict(row=r[0].row,date=d,customer=best(v[1]),job=CAN[k],hours=hours(v[3]),notes=v[4],amount=money(v[5]),paid=paid(v[6])))
seen={};out=[];twins=[]
for x in raw:
    k=(x["date"],x["customer"],x["job"],x["hours"],x["amount"],x["paid"])
    if k in seen:
        o=seen[k];mv=""
        if x["notes"] and x["notes"]!=o["notes"]:o["notes"]="; ".join(q for q in(o["notes"],x["notes"]) if q);mv=x["notes"];cnt["notes on a second copy moved to the job that stayed"]+=1
        twins.append((x,o["row"],mv));continue
    seen[k]=x;out.append(x)
# build
A="Arial";INK="1F2A37";HEAD=PatternFill("solid",fgColor=INK);SOFT=PatternFill("solid",fgColor="EEF1F4");LINE=Side(style="thin",color="C9D0D8")
wb=Workbook();s=wb.active;s.title="Summary";jb=wb.create_sheet("Jobs");ck=wb.create_sheet("To check");ch=wb.create_sheet("What changed")
f=lambda c,**k:setattr(c,"font",Font(name=A,**{"size":11,**k}))
def head(ws,r,cols,c0=1):
    for i,h in enumerate(cols):
        c=ws.cell(r,c0+i,h);f(c,bold=True,color="FFFFFF");c.fill=HEAD;c.alignment=Alignment(horizontal="left" if i==0 else "right",vertical="center",wrap_text=True)
H=["Date","Customer","Job","Hours","Amount ($)","Status","Notes","Row in old file"]
for i,h in enumerate(H,1):
    c=jb.cell(1,i,h);f(c,bold=True,color="FFFFFF");c.fill=HEAD
for r,x in enumerate(out,2):
    for i,v in enumerate([x["date"],x["customer"],x["job"],x["hours"],x["amount"],x["paid"],x["notes"],x["row"]],1):
        c=jb.cell(r,i,v);f(c)
    jb.cell(r,1).number_format="yyyy-mm-dd";jb.cell(r,4).number_format="0.0";jb.cell(r,5).number_format="#,##0.00"
L=len(out)+1;t=Table(displayName="Jobs",ref=f"A1:H{L}");t.tableStyleInfo=TableStyleInfo(name="TableStyleLight1",showRowStripes=True);jb.add_table(t);jb.freeze_panes="A2"
for c,wd in zip("ABCDEFGH",[12,22,18,8,12,12,18,15]):jb.column_dimensions[c].width=wd
rg=lambda c:f"Jobs!${c}$2:${c}$3000"
s["A1"]="Harbour Street Plumbing: 2026 in one page";f(s["A1"],bold=True,size=18,color=INK)
s["A2"]="Every figure below is a formula that reads the Jobs sheet. Change a job there and this page follows.";f(s["A2"],color="55606C")
kp=[("Invoiced",f"=SUM({rg('E')})",'$#,##0'),("Paid",f'=SUMIFS({rg("E")},{rg("F")},"Paid")','$#,##0'),("Still owed",f'=SUMIFS({rg("E")},{rg("F")},"Unpaid")','$#,##0'),("Status not stated",f'=SUMIFS({rg("E")},{rg("F")},"Not stated")','$#,##0'),("Jobs",f"=COUNT({rg('A')})",'0'),("Jobs without an amount",f"=COUNT({rg('A')})-COUNT({rg('E')})",'0')]
for i,(a,b,n) in enumerate(kp):
    c=s.cell(4,1+i,a);f(c,color="55606C",size=10);c.alignment=Alignment(wrap_text=True,vertical="bottom",horizontal="left");c=s.cell(5,1+i,b);f(c,bold=True,size=18,color=INK);c.number_format=n;c.alignment=Alignment(horizontal="left")
head(s,7,["Month","Jobs","Invoiced","Paid","Still owed","Not stated"])
for m in range(1,13):
    r=7+m;c=s.cell(r,1,D.date(2026,m,1));c.number_format="mmm yyyy";c.alignment=Alignment(horizontal="left");a,b=f'">="&$A{r}',f'"<"&EDATE($A{r},1)'
    s.cell(r,2,f"=COUNTIFS({rg('A')},{a},{rg('A')},{b})")
    s.cell(r,3,f"=SUMIFS({rg('E')},{rg('A')},{a},{rg('A')},{b})")
    for k,st in((4,"Paid"),(5,"Unpaid"),(6,"Not stated")):s.cell(r,k,f'=SUMIFS({rg("E")},{rg("A")},{a},{rg("A")},{b},{rg("F")},"{st}")')
    for k in range(1,7):
        c=s.cell(r,k);f(c);c.border=Border(bottom=LINE)
        if k>2:c.number_format='#,##0;(#,##0);-'
s.cell(20,1,"Total")
for k in range(2,7):
    q="ABCDEF"[k-1];s.cell(20,k,f"=SUM({q}8:{q}19)").number_format='#,##0;(#,##0);-'
for k in range(1,7):c=s.cell(20,k);f(c,bold=True);c.fill=SOFT
head(s,23,["Job type","Jobs","Invoiced","Average job","Hours","Earned per hour"])
for i,j in enumerate(CAN):
    r=24+i;s.cell(r,1,j);s.cell(r,2,f"=COUNTIFS({rg('C')},$A{r})");s.cell(r,3,f"=SUMIFS({rg('E')},{rg('C')},$A{r})");s.cell(r,4,f'=C{r}/COUNTIFS({rg("C")},$A{r},{rg("E")},">0")')
    s.cell(r,5,f'=SUMIFS({rg("D")},{rg("C")},$A{r},{rg("E")},">0")');s.cell(r,6,f"=C{r}/E{r}")
    for k,n in enumerate(["@","0","#,##0","#,##0","#,##0.0","#,##0"],1):
        c=s.cell(r,k);f(c);c.number_format=n;c.border=Border(bottom=LINE)
s["A30"]="Average, hours and earned per hour leave out jobs that have no amount.";f(s["A30"],size=10,color="55606C")
un=Counter()
for x in out:
    if x["paid"]=="Unpaid" and x["amount"]:un[x["customer"]]+=x["amount"]
head(s,33,["Who owes the most","Unpaid jobs","Still owed"])
for i,(n,_) in enumerate(un.most_common(8)):
    r=34+i;s.cell(r,1,n);s.cell(r,2,f'=COUNTIFS({rg("B")},$A{r},{rg("F")},"Unpaid")');s.cell(r,3,f'=SUMIFS({rg("E")},{rg("B")},$A{r},{rg("F")},"Unpaid")')
    for k in(1,2,3):
        c=s.cell(r,k);f(c);c.border=Border(bottom=LINE)
    s.cell(r,3).number_format="#,##0"
s["A42"]="The order of these eight names was set on the day of cleaning. The sums stay live.";f(s["A42"],size=10,color="55606C")
s.column_dimensions["A"].width=24
for c in "BCDEF":s.column_dimensions[c].width=18
s.row_dimensions[4].height=30;s.row_dimensions[5].height=28;s.row_dimensions[23].height=32
b=BarChart();b.type="col";b.grouping="stacked";b.overlap=100;b.gapWidth=45;b.title="Paid and owed by month, $";b.roundedCorners=False;b.title.overlay=False
for k,col in((4,"2B6CB0"),(5,"D9782D"),(6,"A9B2BC")):
    b.add_data(Reference(s,min_col=k,min_row=7,max_row=19),titles_from_data=True);b.series[-1].graphicalProperties.solidFill=col
b.set_categories(Reference(s,min_col=1,min_row=8,max_row=19));b.legend.position="b";b.legend.overlay=False;b.x_axis.delete=False;b.y_axis.delete=False;b.x_axis.number_format="mmm";b.y_axis.number_format="#,##0";b.height=9.5;b.width=19
s.add_chart(b,"H7");s.sheet_view.showGridLines=False
s.page_setup.orientation="landscape";s.page_setup.fitToWidth=1;s.page_setup.fitToHeight=1;s.sheet_properties.pageSetUpPr.fitToPage=True
ck["A1"]="Only you know these answers. Nothing here was guessed.";f(ck["A1"],bold=True,size=14)
head(ck,3,["What is missing","Date","Customer","Job","Amount ($)","Row in old file"]);r=4
for x in out:
    for bad,txt in((x["amount"] is None,"No amount"),(x["paid"]=="Not stated","Paid or not?")):
        if bad:
            for i,v in enumerate([txt,x["date"],x["customer"],x["job"],x["amount"],x["row"]],1):c=ck.cell(r,i,v);f(c)
            ck.cell(r,2).number_format="yyyy-mm-dd";ck.cell(r,5).number_format="#,##0.00";r+=1
nchk=r-4
for c,wd in zip("ABCDEF",[18,13,22,18,12,15]):ck.column_dimensions[c].width=wd
ch["A1"]="What changed, and how many times";f(ch["A1"],bold=True,size=14);head(ch,3,["Change","Count"]);r=4
for a,n in [("rows with a job in the old file",len(raw)),("second copies taken out (same date, customer, job, hours, amount and status)",len(twins)),("jobs in the clean file",len(out))]+cnt.most_common()+[("monthly totals that showed an error, now working",sum(1 for q in w.iter_rows(max_col=6) if str(q[5].value).startswith("=#REF")))]:
    ch.cell(r,1,a[0].upper()+a[1:]);ch.cell(r,2,n);f(ch.cell(r,1));f(ch.cell(r,2));r+=1
r+=1;ch.cell(r,1,"Second copies taken out");head(ch,r,["Second copies taken out","Row removed","Row kept","Note moved over"]);r+=1
for x,k,mv in twins:
    for i,v in enumerate([f'{x["date"]}  {x["customer"]}, {x["job"]}, {x["amount"]:,.2f}',x["row"],k,mv or None],1):c=ch.cell(r,i,v);f(c)
    r+=1
ch.column_dimensions["A"].width=74;ch.column_dimensions["B"].width=14;ch.column_dimensions["C"].width=12;ch.column_dimensions["D"].width=18
for q in(ck,ch):q.sheet_view.showGridLines=False
wb.save(S+"/after.xlsx")
T=json.load(open(S+"/truth.json"));k=lambda d,c,j,h,a,p:(str(d),c,j,float(h),None if a is None else float(a),p)
want=Counter(k(t["date"],t["customer"],t["job"],t["hours"],t["amount"],{True:"Paid",False:"Unpaid",None:"Not stated"}[t["paid"]]) for t in T);got=Counter(k(x["date"],x["customer"],x["job"],x["hours"],x["amount"],x["paid"]) for x in out)
print("raw",len(raw),"twins",len(twins),"clean",len(out),"check",nchk,dict(cnt),"SAME AS TRUTH:",want==got,"diff",(want-got),(got-want));print("invoiced truth",sum(t["amount"] or 0 for t in T),"unpaid",sum((t["amount"] or 0) for t in T if t["paid"] is False))
