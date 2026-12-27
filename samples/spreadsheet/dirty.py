import random,datetime as D,json,sys
from openpyxl import Workbook
from openpyxl.styles import Font,PatternFill,Alignment
R=random.Random(27);S=sys.argv[1]
cust=["Dana Whitlock","R. Okafor","Maple Court Apts","Lena Brandt","Tom Hargreaves","St. Anne's Hall","Priya Raman","Corner Bakery","J. Castellano","Oakridge Dental","Bill Navarro","Mrs. Pell","Harlow Lofts","Nina Fairbanks","Green Fork Cafe","Owen Tate","Sunrise Daycare","Carla Mendes","Pete Lindqvist","Elm St. Laundry","Ruth Abara","Hillside Vets","Gary Unger","Two Rivers Gym"]
jobs={"Drain cleaning":(120,260),"Water heater":(650,1450),"Leak repair":(95,380),"Toilet repair":(110,290),"Pipe replacement":(420,1900),"Inspection":(75,150)}
alias={"Drain cleaning":["Drain cleaning","drain clean","DRAIN CLEANING","Drains"," Drain cleaning"],"Water heater":["Water heater","water htr","W/H","Water Heater ","waterheater"],"Leak repair":["Leak repair","leak","Leak Repair","fix leak"],"Toilet repair":["Toilet repair","toilet","Toilet Repair ","WC repair"],"Pipe replacement":["Pipe replacement","pipe replace","Pipe Replacement","repipe"],"Inspection":["Inspection","inspect","INSPECTION","insp."]}
truth=[];n=0
for m in range(1,13):
    k=R.randint(36,43);days=sorted(R.randint(1,28) for _ in range(k))
    for d in days:
        j=R.choice(list(jobs));lo,hi=jobs[j];n+=1
        truth.append(dict(date=D.date(2026,m,d),customer=R.choice(cust),job=j,hours=R.choice([1,1.5,2,2.5,3,3.5,4,5,6]),amount=R.randrange(lo,hi,5),paid=R.random()<(.93 if m<10 else .72)))
# no accidental twins in the truth
seen=set();truth=[t for t in truth if not((t["date"],t["customer"],t["job"]) in seen or seen.add((t["date"],t["customer"],t["job"])))]
noamt=set(R.sample(range(len(truth)),7));nopaid=set(R.sample([i for i in range(len(truth)) if i not in noamt],11));dup=set(R.sample([i for i in range(len(truth)) if i not in noamt|nopaid],23))
def fd(d,): 
    k=R.random()
    if k<.34:return d
    if k<.58:return d.strftime("%m/%d/%y")
    if k<.72:return f"{d.month}-{d.day}-2026"
    if k<.86:return d.strftime("%b %d").replace(" 0"," ")
    return d.strftime("%Y-%m-%d")
def fc(c):
    k=R.random();return c if k<.6 else c.upper() if k<.72 else c.lower() if k<.84 else c+" " if k<.93 else "  "+c.replace(" ","  ",1)
def fh(h):
    k=R.random()
    if k<.6:return h
    if k<.75:return f"{h:g}h"
    if k<.88:return f"{int(h)}:{'30' if h%1 else '00'}"
    return f"{h:g} hrs"
def fa(a):
    k=R.random();return a if k<.5 else f"${a:,.2f}" if k<.68 else f"{a:,}" if k<.8 else f" {a}.00" if k<.9 else f"{a} usd"
def fp(p):return R.choice(["Y","yes","paid","PAID","Yes ","y"]) if p else R.choice(["N","no","unpaid","owes","No"])
wb=Workbook();w=wb.active;w.title="Sheet1 (2)";w["A1"]="HARBOUR ST PLUMBING job log 2026 USE THIS ONE";w.merge_cells("A1:G1");w["A1"].font=Font(bold=True,size=14)
r=3;mon=0
for i,t in enumerate(truth):
    if t["date"].month!=mon:
        if mon:
            w.cell(r,5,"total");w.cell(r,6,"=#REF!" if mon in(3,8) else f"=SUM(F{st}:F{r-1})");r+=2
        mon=t["date"].month;w.cell(r,1,t["date"].strftime("%B").upper() if mon%3 else t["date"].strftime("%b"));w.merge_cells(start_row=r,start_column=1,end_row=r,end_column=7);w.cell(r,1).fill=PatternFill("solid",fgColor=R.choice(["FFFF00","00FF00","FFC000"]));r+=1
        for c,h in enumerate(["Date","customer","JOB","hrs","notes","$","Paid?"],1):w.cell(r,c,h).font=Font(bold=True)
        r+=1;st=r
    def put(x):
        global r
        a=None if i in noamt else fa(x["amount"]);p=None if i in nopaid else fp(x["paid"])
        for c,v in enumerate([fd(x["date"]),fc(x["customer"]),R.choice(alias[x["job"]]),fh(x["hours"]),R.choice([None]*7+["call back","key under mat","sent invoice"]),a,p],1):
            w.cell(r,c,v)
        r+=1
    put(t)
    if i in dup:put(t)
    if R.random()<.05:r+=1
w.cell(r,5,"total");w.cell(r,6,f"=SUM(F{st}:F{r-1})")
wb.save(S+"/before.xlsx")
json.dump([{**t,"date":str(t["date"]),"amount":None if i in noamt else t["amount"],"paid":None if i in nopaid else t["paid"]} for i,t in enumerate(truth)],open(S+"/truth.json","w"))
print(len(truth),"true jobs, rows used",r)
