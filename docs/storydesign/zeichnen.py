"""Zeichnet die Konzeptbilder als SVG. Aufruf: python3 zeichnen.py"""
import math, random, pathlib
OUT = pathlib.Path(__file__).parent
F = "font-family='Trebuchet MS,Verdana,sans-serif' font-weight='800'"

def save(name, w, h, body, title):
    (OUT/name).write_text(f"<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 {w} {h}' role='img'><title>{title}</title>{body}</svg>\n")
def rect(x,y,w,h,f,r=0,e=""): return f"<rect x='{x:.0f}' y='{y:.0f}' width='{w:.0f}' height='{h:.0f}' rx='{r}' fill='{f}' {e}/>"
def circ(x,y,r,f,e=""): return f"<circle cx='{x:.1f}' cy='{y:.1f}' r='{r}' fill='{f}' {e}/>"
def ell(x,y,a,b,f,e=""): return f"<ellipse cx='{x}' cy='{y}' rx='{a}' ry='{b}' fill='{f}' {e}/>"
def path(d,f="none",s=None,w=0,e=""):
    st=f"stroke='{s}' stroke-width='{w}' stroke-linecap='round' stroke-linejoin='round'" if s else ""
    return f"<path d='{d}' fill='{f}' {st} {e}/>"
def g(t,b): return f"<g transform='{t}'>{b}</g>"
def text(x,y,s,size,f,anchor="middle",e=""): return f"<text x='{x}' y='{y}' font-size='{size}' fill='{f}' text-anchor='{anchor}' {F} {e}>{s}</text>"
def grad(i,a,b,x2=0,y2=1): return f"<linearGradient id='{i}' x1='0' y1='0' x2='{x2}' y2='{y2}'><stop stop-color='{a}'/><stop offset='1' stop-color='{b}'/></linearGradient>"

INK="#17343a"; RED="#e8432e"; ORG="#ff9d2e"; YEL="#ffd23f"; TEAL="#1f9a9c"
WHITE="#fffdf6"; SHADE="#cfe0e6"

def jar(x,y,s=1,glow=YEL):
    return g(f"translate({x} {y}) scale({s})",
      circ(0,-26,44,glow,"opacity='.28'")+rect(-20,-50,40,50,"#e9fbfb",9,"opacity='.9'")+circ(0,-24,12,glow)
      +path("M-3 -20V-36L9 -39V-23","none",INK,3.5)+circ(-6,-19,4.5,INK)+circ(6,-22,4.5,INK)
      +rect(-17,-60,34,12,RED,3)+path("M-13 -42V-14",None or "none","#fff",4))

def wheel(x,y,r=95):
    b=circ(x,y,r,"none",f"stroke='{INK}' stroke-width='15'")+circ(x,y,r-11,"none","stroke='#f4f1e4' stroke-width='6'")
    for i in range(14):
        a=i*math.pi/7+.1; b+=path(f"M{x} {y}L{x+math.cos(a)*(r-13):.1f} {y+math.sin(a)*(r-13):.1f}","none","#8fa6a9",2.2)
    return b+circ(x,y,10,INK)

def foot(x,y,c): return path(f"M{x-14} {y-9}Q{x+4} {y-17} {x+44} {y+1}Q{x+46} {y+9} {x+36} {y+8}L{x-12} {y+8}Z",c)

def head():
    "Kopf, Ursprung = Kopfmitte, schaut nach rechts"
    b =path("M24 6C70 6 130 26 196 44C186 92 120 128 66 96C36 78 16 46 24 6Z",ORG)             # Kehlsack
    b+=path("M60 92C110 118 168 92 194 50C188 98 120 130 66 96Z","#e57a1c")
    b+=path("M20 -14C80 -16 150 8 208 40Q214 54 200 52C140 36 80 24 22 18Z",YEL)               # Oberschnabel
    b+=path("M40 -6C90 -4 140 12 180 30","none","#fff1b0",5)
    b+=circ(0,0,42,WHITE)+path("M-40 12A42 42 0 0 0 26 33Q-8 34 -40 12Z",SHADE)
    b+=ell(12,-2,15,18,"#fff","stroke='#f3b562' stroke-width='4'")+circ(17,0,8.5,INK)+circ(20,-4,3,"#fff")
    b+=ell(6,25,10,6,"#ffb3a0")
    b+=path("M-48 -12C-50 -66 34 -74 48 -22Q0 -34 -48 -12Z",TEAL)+path("M-30 -42Q-4 -62 26 -44","none","#7fd6d0",7)  # Helm
    b+=path("M-6 -56Q-2 -46 0 -30","none","#0f6e73",5)+path("M-34 -14Q-26 26 4 40","none",INK,4)
    return b

def polabike():
    b=ell(145,4,240,13,"#0b3a40","opacity='.28'")
    b+=foot(80,-118,"#c9691a")+path("M112 -268L172 -200L84 -122","none","#c9691a",15)          # hinteres Bein
    b+=wheel(0,-95)+wheel(300,-95)
    b+=path("M-30 -200H70M0 -95L-14 -200M0 -95L30 -200","none",INK,7)                          # Gepäckträger
    b+=rect(-46,-262,84,58,"#c98d54",5)+path("M-4 -262V-204M-46 -234H38","none",WHITE,7)
    b+=path("M0 -95H115L84 -232M115 -95L250 -212M90 -205L246 -232M0 -95L88 -210","none",RED,14)
    b+=path("M92 -209L244 -236","none","#ff8d72",4)
    b+=path("M300 -95Q284 -140 252 -205L238 -272","none",RED,13)+path("M238 -272Q230 -292 196 -284","none",INK,11)
    b+=path("M0 -107L115 -119M0 -83L115 -71","none","#556f73",4)+circ(115,-95,25,"#f4f1e4",f"stroke='{INK}' stroke-width='6'")
    b+=path("M84 -122L146 -68","none",INK,9)
    b+=path("M-94 -108A95 95 0 0 1 58 -172","none",YEL,9,"transform='translate(0 -6)'")
    b+=path("M46 -240Q84 -256 126 -236Q92 -222 60 -226Z",INK)                                   # Sattel
    b+=jar(286,-228,.8,"#7fe3ff")+jar(322,-226,.72,YEL)
    b+=path("M262 -238H352L340 -176H276Z","#d99a55")+path("M268 -218H346M272 -198H343M290 -238L294 -176M322 -238L320 -176","none","#a8692f",5)
    # Körper
    b+=path("M-8 -352L-70 -372L-52 -348L-78 -336L-46 -324L-60 -304L6 -306Z",SHADE)
    b+=path("M-14 -346C10 -414 110 -430 166 -400C184 -440 156 -470 164 -520C170 -552 226 -556 238 -520C246 -486 226 -462 230 -420C234 -330 180 -240 92 -240C36 -240 -20 -290 -14 -346Z",WHITE)
    b+=path("M-12 -330C20 -280 120 -270 214 -350C190 -270 140 -240 92 -240C36 -240 -8 -284 -12 -330Z",SHADE)
    b+=foot(142,-60,ORG)+path("M116 -262L186 -186L146 -66","none",ORG,17)                      # vorderes Bein
    b+=path("M40 -378C96 -400 142 -372 158 -330L222 -300Q226 -280 202 -276C130 -276 66 -302 40 -378Z","#e4eef0")
    b+=path("M222 -300Q226 -280 202 -276L170 -280Q186 -296 190 -315Z",INK)+path("M66 -356Q100 -312 164 -302","none","#b9cfd6",6)
    b+=path("M160 -462Q198 -440 238 -462L236 -426Q198 -408 160 -430Z",RED)                     # Schal
    b+=path("M168 -452C120 -470 90 -430 40 -452C16 -462 0 -452 -22 -440C-2 -424 20 -424 42 -418C92 -400 122 -434 168 -428Z",RED)
    b+=path("M150 -436C110 -430 92 -412 50 -426","none","#b52b1c",6)
    return b+g("translate(202 -522)",head())

def house(x,base,w,h,c,roof,rng,lit="#fff0b8",dark="#2c6a74"):
    b=rect(x,base-h,w,h,c)+rect(x+w*.8,base-h,w*.2,h,"#0b3a40",0,"opacity='.12'")
    b+=path(f"M{x-7} {base-h+3}L{x+w*.2:.0f} {base-h-w*.42:.0f}H{x+w*.8:.0f}L{x+w+7} {base-h+3}Z",roof)
    n=max(2,int(w//44))
    for r in range(int((h-60)//58)):
        for k in range(n):
            xx=x+w*(k+.5)/n-10; yy=base-h+24+r*58
            b+=rect(xx,yy,20,30,lit if rng.random()<.45 else dark,9)+rect(xx-3,yy+30,26,4,"#fff",0,"opacity='.7'")
    return b+rect(x+w/2-13,base-44,26,44,roof,12)
def cloud(x,y,s,o=.9): return g(f"translate({x} {y}) scale({s})",f"<g opacity='{o}'>"+circ(0,0,34,"#fff")+circ(44,-20,46,"#fff")+circ(98,-4,36,"#fff")+rect(-30,-4,164,38,"#fff",19)+"</g>")

def hero():
    r=random.Random(7)
    b="<defs>"+grad("s","#ff9e8a","#ffe3a6")+grad("w","#39b3ad","#0f6d78")+grad("q","#f0c48b","#d79a63")+"</defs>"
    b+=rect(0,0,1600,900,"url(#s)")+circ(1180,430,190,"#fff3c4","opacity='.35'")+circ(1180,430,118,"#fff6d6")
    b+=cloud(160,150,1.2)+cloud(1290,130,1)+cloud(760,96,.7,.7)
    b+=path("M0 470Q160 330 330 420T680 380T960 470V560H0Z","#e98e86")
    # Schlummerberg mit Sternwarte
    b+=path("M20 560Q170 250 400 300Q560 340 700 560Z","#c96f7c")+path("M330 300H420V262A45 45 0 0 0 330 262Z","#f7d9c4")+path("M372 262L424 214","none",INK,11)
    cols=["#f7c65b","#f2836b","#fbe7c6","#6cc0b5","#e9a3a0","#fff2dc"]; roofs=["#a8433d","#1c6671","#7c3f58"]
    x=-20
    while x<860:
        w=r.choice([84,96,112]); b+=house(x,610,w,r.randrange(130,260,18),cols[int(x)%6],roofs[int(x)%3],r); x+=w+3
    # Glockenturm ohne Glocke
    b+=rect(610,270,92,340,"#fff2dc")+rect(684,270,18,340,"#e6c9a8")+path("M598 274L656 176L714 274Z","#1c6671")+path("M630 372V322A26 26 0 0 1 682 322V372Z","#7c3f58")+path("M656 300V324","none","#fff2dc",5)
    b+=circ(656,430,30,"#fff",f"stroke='{INK}' stroke-width='6'")+path("M656 412V430L668 438","none",INK,5)
    b+=rect(0,606,1600,294,"url(#w)")
    for i in range(46):
        xx,yy=r.randrange(0,1600),r.randrange(628,730); b+=path(f"M{xx} {yy}q18 -8 36 0t36 0","none","#bff0e4",4,"opacity='.55'")
    b+=path("M1090 620h180M1110 646h140M1130 672h100","none","#fff3c4",9,"opacity='.8'")
    # Leuchtturm
    b+=path("M1370 640Q1400 560 1490 566Q1570 572 1600 640Z","#7c5a63")+path("M1450 576L1464 330H1520L1534 576Z","#fffaf0")
    for a in (0,1): b+=path(f"M{1461-a*8} {390+a*96}H{1524+a*7}L{1527+a*7} {434+a*96}H{1458-a*8}Z",RED)
    b+=rect(1468,286,48,46,YEL,4)+path("M1458 288L1492 250L1526 288Z","#1c6671")+rect(1452,328,80,11,INK,4)
    # Boot
    b+=path("M960 640H1090L1066 676H982Z",RED)+path("M1022 636V540L1078 622H1022M1012 636V560L974 622H1012","#fff6e4",INK,3)
    # Quai
    b+=rect(0,740,1600,160,"url(#q)")+rect(0,740,1600,16,"#fbe3b5")
    for i in range(20): b+=path(f"M{i*90-40} 900L{i*82+40} 757","none","#c58850",3,"opacity='.6'")
    for px in (90,1010,1500): b+=path(f"M{px-16} 760V712Q{px-24} 690 {px} 690Q{px+24} 690 {px+16} 712V760Z",INK)
    b+=path("M90 722Q550 800 1010 722T1500 722","none","#7a4a2c",8)
    b+=g("translate(560 858) scale(1.12)",polabike())
    for x,y,l in ((330,520,120),(290,600,90),(360,690,80)): b+=path(f"M{x} {y}h{l}","none","#fff",8,"opacity='.75'")
    for x,y in ((1010,330),(1074,290),(960,250)): b+=path(f"M{x-26} {y}q14 -16 26 0q12 -16 26 0","none",INK,5)
    save("titelbild.svg",1600,900,b,"Pelikan Pola fährt bei Sonnenaufgang auf dem Velo über den Quai von Klimperhafen")

def portrait(name,bg,bg2,body,title):
    save(name,400,480,"<defs>"+grad("b",bg,bg2)+"</defs>"+rect(0,0,400,480,"url(#b)")+circ(200,250,170,"#fff","opacity='.18'")+body,title)
def eye(x,y,r=13,lid=None):
    b=circ(x,y,r+5,"#fff")+circ(x,y+1,r,INK)+circ(x+r*.35,y-r*.35,r*.33,"#fff")
    return b+(path(f"M{x-r-7} {y+1}A{r+7} {r+7} 0 0 1 {x+r+7} {y+1}Z",lid) if lid else "")

def figures():
    b=path("M60 480C50 380 110 330 168 320C176 280 156 250 160 200L240 200C236 260 262 290 270 340C300 380 300 440 300 480Z",WHITE)
    b+=path("M60 480C54 420 90 370 130 350C110 400 120 450 150 480Z",SHADE)+path("M146 270Q196 300 254 270L262 318Q200 346 146 316Z",RED)+path("M150 300C100 280 70 320 14 300C30 340 80 350 150 326Z",RED)
    b+=path("M110 350L250 480","none","#8a5a35",16)+rect(214,408,96,72,"#c98d54",10)+path("M214 412L262 446L310 412","none","#8a5a35",6)
    portrait("figur-pola.svg","#ffb199","#ff8f78",b+g("translate(178 176) scale(1.05)",head()),"Pola, Pelikan und Velokurierin")
    # Ritzel, Eichhörnchen
    b=path("M250 470C390 440 400 270 330 190C300 140 230 160 250 210C300 240 290 330 230 380Z","#c9541f")+path("M270 440C350 400 360 290 312 220","none","#f0894a",16)
    b+=path("M90 480C90 380 130 340 190 340C250 340 280 390 280 480Z","#e06a2b")+path("M120 480V384H250V480Z","#2f6fa8")+path("M130 390L120 340M240 390L250 340","none","#2f6fa8",18)+rect(156,410,60,40,"#255a8a",8)
    b+=path("M118 180L104 92L166 144ZM262 180L276 92L214 144Z","#c9541f")+ell(190,226,92,86,"#e06a2b")+ell(190,264,56,44,"#ffe3c6")
    b+=eye(154,218,15)+eye(226,218,15)+path("M178 248Q190 242 202 248Q198 262 190 262Q182 262 178 248Z",INK)+path("M168 272Q190 294 212 272","none",INK,5)+rect(182,279,16,16,"#fff",3)
    b+=path("M100 178Q190 130 280 178","none",INK,12)+circ(156,152,27,"#9fe4ea",f"stroke='{INK}' stroke-width='8'")+circ(224,152,27,"#9fe4ea",f"stroke='{INK}' stroke-width='8'")
    b+=path("M66 440L96 340","none","#9db1b5",18)+path("M78 322A26 26 0 1 0 120 332L104 340L92 334Z","#9db1b5")+circ(84,420,22,"#e06a2b")
    portrait("figur-ritzel.svg","#8fd9cf","#4fb3ab",b,"Ritzel, Eichhörnchen und Mechanikerin")
    # Balduin, Dachs
    b=path("M50 480C50 380 110 350 200 350C290 350 350 380 350 480Z","#1f5f8f")+path("M200 352V480","none","#16476c",5)
    for y in (394,436): b+=circ(222,y,8,YEL)
    b+=circ(110,190,28,INK)+circ(290,190,28,INK)+circ(110,190,13,"#f5eee4")+circ(290,190,13,"#f5eee4")
    b+=path("M96 236C96 160 150 140 200 140C250 140 304 160 304 236C304 310 250 356 200 356C150 356 96 310 96 236Z","#fbf6ea")
    b+=path("M118 176Q150 146 176 150Q186 230 160 316Q118 290 108 236Z",INK)+path("M282 176Q250 146 224 150Q214 230 240 316Q282 290 292 236Z",INK)
    b+=eye(152,232,12)+eye(248,232,12)+ell(200,290,22,15,INK)+path("M200 304V318M170 318Q200 340 230 318","none",INK,5)
    b+=path("M104 168Q200 100 296 168L288 130Q200 74 112 130Z","#1f5f8f")+path("M100 172Q200 118 300 172Q200 146 100 172Z","#12344d")+circ(200,116,14,YEL)
    b+=path("M150 356Q180 410 200 410","none",YEL,5)+rect(196,400,44,24,YEL,12)
    b+=path("M330 480V380","none","#8a5a35",10)+path("M304 350H356L348 392H312Z","#d99a55")
    portrait("figur-balduin.svg","#ffd978","#f5b73f",b,"Wachtmeister Balduin, Dachs")
    # Dusel, Siebenschläfer
    b=path("M290 480C400 440 390 300 340 270C300 250 280 300 300 340C310 390 280 430 240 480Z","#98a4b8")
    b+=path("M70 480C60 380 120 330 195 330C270 330 320 380 312 480Z","#b8c2d1")+ell(192,440,66,64,"#f1f1ee")
    b+=circ(106,180,44,"#a5b0c3")+circ(280,180,44,"#a5b0c3")+circ(106,182,25,"#f0b9bd")+circ(280,182,25,"#f0b9bd")
    b+=ell(193,240,104,92,"#b8c2d1")+ell(193,282,60,42,"#f1f1ee")+ell(148,236,33,30,"#4c5670")+ell(238,236,33,30,"#4c5670")
    b+=eye(150,238,17,"#8b96ad")+eye(236,238,17,"#8b96ad")+ell(193,268,11,8,"#e68089")+path("M176 290Q193 300 210 290","none",INK,5)
    b+=path("M128 274L70 266M130 286L74 296M258 274L316 266M256 286L312 296","none","#e8ecf2",3)
    b+=path("M96 172C110 90 210 60 268 96C330 100 356 150 350 206C326 160 300 160 282 172Q190 130 96 172Z","#6a4fa3")+path("M92 178Q190 128 292 178","none","#efe9ff",20)+circ(350,216,20,"#efe9ff")
    b+=path("M140 118l8 4l-4 8zM220 104l10 2l-6 9z",YEL)
    portrait("figur-dusel.svg","#8d9be0","#4b4f9c",b+jar(116,462,1.35,"#7fe3ff")+circ(82,428,18,"#a5b0c3")+circ(152,428,18,"#a5b0c3"),"Herr Dusel, Siebenschläfer")
    # Frida, Möwe
    b=path("M80 480C70 380 120 320 200 320C290 320 330 390 324 480Z","#fff")+path("M80 480C76 410 100 360 140 344C130 400 150 450 176 480Z","#9fb2bb")
    b+=ell(196,220,94,96,"#fff")+path("M106 246C120 310 270 316 288 240C286 340 110 340 106 246Z",SHADE)
    b+=path("M184 226Q260 196 338 232Q344 252 322 262Q250 252 188 262Z",YEL)+path("M190 262Q250 256 306 270Q240 310 190 280Z",ORG)+circ(312,246,9,RED)
    b+=eye(158,198,15)+eye(230,192,15)+path("M168 134Q160 100 186 96Q180 116 196 128Q204 98 222 104Q210 120 214 134Z","#fff")
    b+=path("M96 216A102 108 0 0 1 294 206","none",INK,14)+rect(74,186,42,76,RED,18)+rect(280,172,30,40,RED,14)
    b+=path("M88 256Q110 330 200 322","none",INK,6)+rect(196,310,34,22,INK,11)
    b+=rect(30,400,130,80,"#7c3f58",10)+circ(68,440,20,YEL)+circ(120,440,20,"#7fe3ff")+path("M50 400L20 330","none",INK,6)
    portrait("figur-frida.svg","#9adcf5","#4aa9d6",b,"Funk-Frida, Möwe und Radiomoderatorin")

def karte():
    r=random.Random(3); W,H=1200,900
    b="<defs>"+grad("m","#36b0ad","#137683")+"</defs>"+rect(0,0,W,H,"url(#m)")
    for i in range(60):
        x,y=r.randrange(0,W-60),r.randrange(20,H); b+=path(f"M{x} {y}q12 -7 24 0t24 0","none","#a5e9dd",3,"opacity='.4'")
    isl="M170 330C190 170 380 90 560 110C720 60 960 110 1040 260C1110 380 1080 560 980 650C880 770 720 740 600 800C430 850 250 790 190 650C130 560 150 440 170 330Z"
    b+=path(isl,"#ffe4a8","#ffe4a8",44)+path(isl,"#a9d873")
    b+=f"<clipPath id='i'><path d='{isl}'/></clipPath><g clip-path='url(#i)'>"
    for d,c in (("M100 60H560L540 400L100 440Z","#8fc968"),("M560 40H1150V390L820 420L540 400Z","#b7a3dc"),("M100 440L540 400L560 600L480 900H80Z","#ffbd8a"),("M540 400L820 420L800 620L560 600Z","#ffe08a"),("M820 420L1150 390V760L800 760L800 620Z","#9fb9c4"),("M560 600L800 620V900H480Z","#ffd0b8")): b+=path(d,c)
    roads="M260 640C220 480 260 300 420 240S800 190 930 300S1000 560 860 640S620 720 500 740S290 740 260 640ZM420 240L540 400L560 600L500 740M540 400L820 420L930 300M560 600L800 620L860 640M820 420L800 620M225 470L540 400"
    b+=path(roads,"none","#fff",30)+path(roads,"none","#5f7f86",20)+path(roads,"none",YEL,2.5,"stroke-dasharray='12 14'")+"</g>"
    def lbl(x,y,s): 
        w=len(s)*17+38; return rect(x-w/2,y-30,w,44,INK,22)+text(x,y+2,s,27,"#fff")
    def tree(x,y): return ell(x,y+4,20,6,INK,"opacity='.2'")+rect(x-3,y-14,6,18,"#7a4a2c")+circ(x,y-28,20,"#3f9a55")+circ(x-5,y-33,9,"#6cbd6a")
    for x,y in ((225,350),(345,390),(395,350),(470,190),(520,170),(345,340),(440,400),(290,440),(500,330)): b+=tree(x,y)
    rn=random.Random(5)
    for x,y in ((610,480),(650,560),(745,500),(745,560)): b+=house(x,y,44,58+rn.randrange(0,30),["#f2836b","#fbe7c6","#6cc0b5"][x%3],"#a8433d",rn)
    b+=rect(684,440,30,110,"#fff2dc")+path("M678 442L699 404L720 442Z","#1c6671")+path("M691 474V460a8 8 0 0 1 16 0V474Z",INK)
    b+=path("M640 330Q730 90 850 330Z","#8a74bd")+path("M722 196Q745 170 772 196Q748 212 722 196Z","#fff")+path("M724 200H776V174A26 26 0 0 0 724 174Z","#fff2dc")+path("M750 170L782 142","none",INK,7)
    # Werkhof, Hafen, Markt, Strand, Leuchtturm
    b+=path("M890 540V470L925 494V470L960 494V470L995 494V540Z","#c25843")+rect(975,420,16,60,"#8c3f35")+cloud(985,404,.3)
    b+=path("M330 560H420V600H330Z","#fff2dc")+path("M322 562L375 526L428 562Z",RED)+path("M340 582h70","none",TEAL,8)
    b+=path("M150 560H250","none","#8a5a35",14)+path("M60 600H150L134 626H76Z",RED)+path("M104 596V536L140 590Z","#fff",INK,3)
    for x,c in ((575,RED),(640,TEAL),(705,"#6a4fa3")): b+=path(f"M{x} 768V724","none",INK,5)+path(f"M{x-32} 730A32 32 0 0 1 {x+32} 730Z",c)
    b+=path("M1090 190Q1110 160 1146 166Q1180 170 1190 200Z","#7c5a63")+path("M1124 172L1129 90H1149L1154 172Z","#fff")+rect(1126,118,26,20,RED)+rect(1129,72,20,18,YEL)+path("M1124 74L1139 56L1154 74Z","#1c6671")
    b+=lbl(385,650,"Fischmarkt")+lbl(690,612,"Altstadt")+lbl(395,250,"Wispelwald")+lbl(790,364,"Schlummerberg")+lbl(925,592,"Werkhof")+lbl(640,820,"Planschküste")+lbl(1080,236,"Leuchtturm")
    b+=g("translate(108 780)",circ(0,0,58,"#fff")+path("M0 -46L14 0L-14 0Z",RED)+path("M0 46L14 0L-14 0Z",INK)+text(0,-64,"N",28,"#fff"))
    save("karte.svg",W,H,b,"Karte von Klimperhafen mit sieben Gebieten")

def spiel():
    r=random.Random(11); W,H=1600,900; hx,hy=800,360
    b="<defs>"+grad("s","#58c3e8","#d8f3e6")+grad("r","#7b939a","#4f6a72")+f"<clipPath id='mm'><circle cx='150' cy='735' r='112'/></clipPath></defs>"+rect(0,0,W,H,"url(#s)")
    b+=cloud(300,120,1)+cloud(1100,90,1.2)+path("M380 380Q620 170 800 230Q1010 190 1220 380Z","#8f86c9")+path("M770 232h56v-24a28 28 0 0 0-56 0z","#fff2dc")
    b+=rect(0,hy,W,H,"#f3cd94")
    cols=["#f2836b","#fbe7c6","#6cc0b5","#f7c65b","#e9a3a0"]
    # Häuserzeilen in Fluchtperspektive
    z=[1,.72,.53,.4,.31,.24,.19,.15]
    for side in (-1,1):
        for i in range(len(z)-2,-1,-1):
            a,c=z[i],z[i+1]; X=lambda k:hx+side*900*k; Y=lambda k,h:hy+(-h)*k+0
            ht=[620,560,700,520,640,580,600][i]; col=cols[(i+(side>0)*2)%5]; q=lambda k,h:f"{X(k):.0f} {hy+540*k-h*k*1.28:.0f}"
            b+=path(f"M{q(a,0)}L{q(a,ht)}L{q(c,ht)}L{q(c,0)}Z",col)+path(f"M{q(a,ht)}L{q(c,ht)}L{q(c*1.02,ht+70)}L{q(a*1.02,ht+70)}Z",["#a8433d","#1c6671","#7c3f58"][i%3])
            b+=path(f"M{q(a,150)}L{q(c,150)}L{q(c,120)}L{q(a,120)}Z","#fff",e="opacity='.55'")
            for lv in (220,350,480):
                if lv+90>ht: continue
                for t in (.2,.6):
                    k1=1/((1-t)/a+t/c); t2=t+.2; k2=1/((1-t2)/a+t2/c)
                    b+=path(f"M{q(k1,lv)}L{q(k1,lv+85)}L{q(k2,lv+85)}L{q(k2,lv)}Z","#fff3c0" if r.random()<.35 else "#2c6a74")
            k1=1/(.6/a+.4/c);k2=1/(.4/a+.6/c); b+=path(f"M{q(k1,0)}L{q(k1,110)}L{q(k2,110)}L{q(k2,0)}Z",INK)
    b+=path(f"M{hx-22} {hy+80}L{hx-560} {H}H{hx+560}L{hx+22} {hy+80}Z","url(#r)")
    for k in (1,.7,.48,.33,.23): b+=path(f"M{hx-9*k:.0f} {hy+540*k:.0f}L{hx-7*k:.0f} {hy+540*k*.84:.0f}H{hx+7*k:.0f}L{hx+9*k:.0f} {hy+540*k:.0f}Z","#fff")
    # Glacewagen & Lieferauto
    b+=g("translate(1085 560)",ell(0,82,110,14,INK,"opacity='.25'")+rect(-95,-60,190,122,"#ffb7c8",18)+rect(-76,-44,152,54,"#d8f6fa",10)+rect(-95,24,190,14,"#fff")+circ(-58,64,20,INK)+circ(58,64,20,INK)+circ(-74,30,9,YEL)+circ(74,30,9,YEL)+path("M-16 -76L0 -120L16 -76Z","#d99a55")+circ(0,-126,21,"#fff")+circ(6,-140,12,RED))
    b+=g("translate(690 500) scale(.55)",ell(0,70,90,12,INK,"opacity='.25'")+path("M-80 60V0Q-76 -20 -54 -22L-36 -64H36L54 -22Q76 -20 80 0V60Z",TEAL)+path("M-42 -22L-28 -54H28L42 -22Z","#d8f6fa")+circ(-54,18,12,YEL)+circ(54,18,12,YEL)+rect(-66,56,26,22,INK,6)+rect(40,56,26,22,INK,6))
    # Passanten (Ente, Igel) springen zur Seite
    b+=g("translate(365 640)",ell(0,62,40,9,INK,"opacity='.25'")+ell(0,10,34,40,"#fff")+circ(6,-44,26,"#fff")+path("M26 -48L58 -40L28 -32Z",ORG)+circ(12,-48,5,INK)+path("M-30 0L-62 -30M30 0L58 -26","none","#fff",14)+path("M-12 48V60M12 48V60","none",ORG,8))
    # Notenspur
    for i,(x,y,s) in enumerate(((752,462,.35),(722,512,.5),(672,590,.75))): b+=jar(x,y,s,[YEL,"#7fe3ff","#ff9ecb"][i])
    # Pola von hinten
    p=ell(0,4,120,15,INK,"opacity='.35'")+rect(-13,-172,26,176,INK,13)+rect(-5,-164,10,160,"#7d9499",5)
    p+=path("M-22 -96V-190Q0 -214 22 -190V-96","none",YEL,8)
    p+=path("M-36 -226L-66 -140L-46 -66M36 -226L66 -150L46 -108","none",ORG,17)+ell(-52,-58,28,10,ORG)+ell(52,-100,28,10,ORG)
    p+=path("M-190 -318Q-150 -350 -110 -326M190 -318Q150 -350 110 -326","none",INK,13)
    p+=path("M-80 -390C-150 -380 -178 -350 -186 -314C-150 -300 -110 -300 -70 -320ZM80 -390C150 -380 178 -350 186 -314C150 -300 110 -300 70 -320Z","#e4eef0")
    p+=path("M-34 -470C-40 -430 -96 -400 -98 -316C-100 -240 -54 -206 0 -206C54 -206 100 -240 98 -316C96 -400 40 -430 34 -470Z",WHITE)+path("M24 -212C74 -224 100 -260 98 -316C97 -350 88 -374 76 -392C84 -300 70 -240 24 -212Z",SHADE)
    p+=path("M-34 -250L-50 -196L-20 -212L0 -184L20 -212L50 -196L34 -250Z",SHADE)
    p+=rect(-54,-240,108,72,"#c98d54",8)+path("M0 -240V-168M-54 -204H54","none",WHITE,8)
    p+=path("M38 -500C90 -506 140 -490 172 -470C150 -440 90 -440 40 -470Z",YEL)+path("M44 -470C90 -444 140 -446 168 -466C150 -420 80 -414 44 -470Z",ORG)
    p+=circ(0,-492,46,WHITE)+path("M-52 -486C-56 -566 56 -566 52 -486Q0 -466 -52 -486Z",TEAL)+path("M-20 -540V-482M20 -540V-482","none","#0f6e73",7)
    p+=path("M-48 -446Q0 -420 48 -446L52 -414Q0 -388 -52 -414Z",RED)+path("M-30 -416C-70 -390 -60 -350 -110 -346C-84 -330 -40 -350 -10 -404Z",RED)
    b+=g("translate(800 868) scale(.86)",p)
    # HUD
    P="#0d3b43"
    b+=rect(40,40,520,104,P,26,"opacity='.92'")+jar(92,122,.95,"#7fe3ff")+text(140,84,"Hol das Bimmeln zurück",31,"#fff","start")+text(140,122,"Folge dem Glacewagen · 140 m",25,"#a9e6e0","start")
    b+=rect(1190,40,370,74,P,26,"opacity='.92'")
    for i in range(5): b+=g(f"translate({1236+i*46} 78) rotate(20)",path("M0 24C-18 6 -12 -20 4 -28C16 -10 14 10 0 24Z",YEL if i<2 else "#3d6b73")+path("M0 28V-10","none",P,3))
    b+=text(1532,89,"Trubel",27,"#fff","end")
    b+=rect(1370,128,190,60,P,22,"opacity='.92'")+path("M1396 172A24 24 0 1 1 1432 172Z","#ffb7a8")+path("M1414 170V146M1405 170L1400 150M1423 170L1428 150","none",RED,3)+text(1536,168,"240",30,"#fff","end")
    b+=circ(150,735,124,P)+"<g clip-path='url(#mm)'>"+rect(30,610,250,250,"#ffe08a")+path("M20 660Q120 640 150 735T290 800M150 735L230 610M150 735L60 860","none","#5f7f86",24)+rect(30,600,56,260,"#36b0ad")+"</g>"+path("M150 712L166 752L150 742L134 752Z",RED,"#fff",4)+circ(208,652,11,"#7fe3ff","stroke='#fff' stroke-width='4'")
    b+=rect(1240,800,320,66,P,24,"opacity='.92'")+circ(1280,833,17,RED)+path("M1272 833h16","none","#fff",5)+text(1312,843,"Radio Rückenwind",25,"#fff","start")
    b+=g("translate(1085 372)",rect(-128,-46,256,62,"#fff",24)+path("M-14 12L0 38L16 12Z","#fff")+text(0,-5,"…? …?!",30,INK))
    save("spielbild.svg",W,H,b,"Spielszene: Pola von hinten in der Altstadt, mit Karte, Auftrag und Trubel-Federn")

hero(); figures(); karte(); spiel()
