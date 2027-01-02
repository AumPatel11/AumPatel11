/* Side Eye page: the try-it dial. No outside requests, nothing is saved. */
(function(){
'use strict';
// The passengers, with the drawing and the words they have in the app.
const FACES={"MOCHI":{"name":"Mochi","kind":"Cute","look":{"ring":"#FF8FC7","lid":"#FFE0F0","lashes":1,"blush":"#FFA6CF","big":1.12,"back":[{"d":"M14 34 L15 4 L42 15 Z M86 34 L85 4 L58 15 Z","f":"#FF8FC7","s":"#FF8FC7","w":4},{"d":"M20 22 L20.5 11 L31 15.5 Z M80 22 L79.5 11 L69 15.5 Z","f":"#FFD1E8"}]},"lines":["So proud of you, cutie!","Cute driver. Not so cute speed.","Too zoomy! My poor heart!"]},
"PIKE":{"name":"Miss Pike","kind":"Strict","look":{"ring":"#3C5BD9","lid":"#C9D3F7","droop":0.24,"mouth":"flat","front":[{"d":"M27.5 33 L43.5 33 Q49.5 33 49.5 39 L49.5 56 Q49.5 62 43.5 62 L27.5 62 Q21.5 62 21.5 56 L21.5 39 Q21.5 33 27.5 33 Z","s":"#1B2A6B","w":3.2},{"d":"M56.5 33 L72.5 33 Q78.5 33 78.5 39 L78.5 56 Q78.5 62 72.5 62 L56.5 62 Q50.5 62 50.5 56 L50.5 39 Q50.5 33 56.5 33 Z","s":"#1B2A6B","w":3.2}]},"lines":["Acceptable.","I have written this down.","See me after class."]},
"NAN":{"name":"Nan","kind":"Bad words","look":{"ring":"#B58BC9","lid":"#E3D0EE","droop":0.2,"brow":0.6,"mouth":"flat","back":[{"c":[50,2,14],"f":"#D9D2E0"},{"d":"M41 -1 Q50 7 59 -1","s":"#A89DB3","w":2}],"front":[{"c":[35.5,48,15.5],"s":"#8A5FA3","w":2.8},{"c":[64.5,48,15.5],"s":"#8A5FA3","w":2.8}]},"lines":["I didn’t die. Good job.","My **** is still clenched.","Slow the **** down next time."]},
"CHUCK":{"name":"Chuck","kind":"Funny","look":{"ring":"#FF7A1A","lid":"#FFE2CC","raise":1,"mouth":"grin","front":[{"d":"M50 65 Q43 60 35 67 Q43 71 50 68 Q57 71 65 67 Q57 60 50 65 Z","f":"#5B2E10"}]},"lines":["Boring drive. Best kind.","It’s not you. It’s your foot.","You passed everyone. Even common sense."]},
"LUNA":{"name":"Luna","kind":"Sleepy","look":{"ring":"#9B8CFF","lid":"#CFC6FF","lashes":1,"droop":0.36,"front":[{"d":"M74 2 Q63 6 65 17 Q68 28 79 28 Q89 27 91 19 Q84 21 78 17 Q72 11 74 2 Z","f":"#FFE27A"}]},"lines":["That was a lovely drive.","Softer next time, love.","Breathe. Then brake."]},
"BAZZA":{"name":"Bazza","kind":"Kiwi","look":{"ring":"#35B04A","lid":"#CDEFD2","droop":0.3,"back":[{"d":"M8 62 Q0 84 -4 98 Q6 97 9 103 Q15 98 20 103 Q25 97 29 100 L71 100 Q75 97 80 103 Q85 98 91 103 Q94 97 104 98 Q100 84 92 62 Z","f":"#8A5328"}],"front":[{"d":"M23 12 Q25 -13 50 -13 Q75 -13 77 12 Q50 3 23 12 Z","f":"#E6CF98"},{"d":"M23 10 Q50 1 77 10 L97 27 Q50 9 3 27 Z","f":"#C9AC68"},{"d":"M57 71.5 Q68 73 76 81","s":"#7DB32E","w":2.6},{"d":"M75 80 Q83 76 86 84 Q79 87 75 80 Z","f":"#7DB32E"}]},"lines":["Chur, that was mint.","Yeah, nah. Bit quick, mate.","Ease up next time, turbo."]}};
// Draws a face as SVG in a 100x100 box, the same way the app does.
const K='#1D1B20', mix=(c,to,k)=>'#'+[1,3,5].map(i=>Math.round(parseInt(c.slice(i,i+2),16)*(1-k)+to*k).toString(16).padStart(2,'0')).join(''), MOODS={CHILL:{lid:.12,py:1},SIDE:{lid:.42,px:5.4,py:2,side:1},MAD:{lid:.22,py:1.5,brow:1.2,pr:.78},SLEEPY:{lid:1},LOST:{lid:0,lost:1}};
function face(L,mood,id,icon,gaze){
 const M={...MOODS[mood],...gaze}, s=(L.big||1)*(icon?1.26:1), gap=icon?15.6:14, cy=icon?51:48; let o='',n=0;
 const put=a=>(a||[]).map(p=>{const st=`fill="${p.f||'none'}" ${p.s?`stroke="${p.s}" stroke-width="${p.w}" stroke-linecap="round" stroke-linejoin="round"`:''}`;return p.c?`<circle cx="${p.c[0]}" cy="${p.c[1]}" r="${p.c[2]}" ${st}/>`:`<path d="${p.d}" ${st}/>`}).join('');
 const ln=(d,w)=>`<path d="${d}" fill="none" stroke="${K}" stroke-width="${w*.8*(icon?1.22:1)}" stroke-linecap="round" stroke-linejoin="round"/>`;
 o+=`<defs><linearGradient id="${id}r" gradientUnits="userSpaceOnUse" x1="20" y1="2" x2="80" y2="98"><stop offset="0" stop-color="${mix(L.ring,255,.2)}"/><stop offset=".5" stop-color="${L.ring}"/><stop offset="1" stop-color="${mix(L.ring,0,.18)}"/></linearGradient><linearGradient id="${id}d" gradientUnits="userSpaceOnUse" x1="50" y1="13" x2="50" y2="87"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#E9ECF0"/></linearGradient></defs>`+put(L.back)+`<circle cx="50" cy="50" r="48" fill="url(#${id}r)"/><circle cx="50" cy="50" r="36.5" fill="url(#${id}d)"/><circle cx="50" cy="50" r="36.5" fill="none" stroke="#000" stroke-opacity=".14" stroke-width="1.2"/>`;
 if(L.blush)o+=`<ellipse cx="25" cy="63" rx="6" ry="4" fill="${L.blush}"/><ellipse cx="75" cy="63" rx="6" ry="4" fill="${L.blush}"/>`;
 const angry=M.lost?0:(L.brow||0)+(M.brow||0)*(1-(L.brow||0)/1.2), lid=M.lost?0:Math.max(M.lid,M.lid<1?(L.droop||0):0);
 for(const d of [-1,1]){
  const cx=50+d*gap, rx=11.5*s, ry=13*s, px=M.lost?d*4:(M.px||0), py=M.lost?d*4:(M.py||0), q=id+(n++);
  if(lid>=1)o+=ln(`M${cx-rx} ${cy+2} Q${cx} ${cy+10} ${cx+rx} ${cy+2}`,3.2);
  else{
   const y=cy-ry+lid*2*ry, t=angry*4*d*-1; // the lid's height at the nose side is lower when angry
   o+=`<clipPath id="${q}"><ellipse cx="${cx}" cy="${cy}" rx="${rx}" ry="${ry}"/></clipPath><ellipse cx="${cx}" cy="${cy}" rx="${rx}" ry="${ry}" fill="#fff"/><g clip-path="url(#${q})"><circle cx="${cx+px*s}" cy="${cy+py*s}" r="${6.6*s*(M.pr||1)}" fill="${K}"/><circle cx="${cx+(px-2.2)*s}" cy="${cy+(py-2.2)*s}" r="${2*s}" fill="#fff"/>`+
   (lid>0?`<path d="M${cx-rx-2} ${cy-ry-6} L${cx+rx+2} ${cy-ry-6} L${cx+rx+2} ${y+t} L${cx-rx-2} ${y-t} Z" fill="${L.lid}"/><path d="M${cx-rx-2} ${y-t} L${cx+rx+2} ${y+t}" stroke="${K}" stroke-width="${icon?2.9:2.4}"/>`:'')+
   `</g><ellipse cx="${cx}" cy="${cy}" rx="${rx}" ry="${ry}" fill="none" stroke="${K}" stroke-width="${icon?2.8:2.2}"/>`;
   if(L.lashes){const e=cx+d*rx;o+=ln(`M${e-d*1.5} ${cy-5} L${e+d*4} ${cy-9}`,2.4);if(L.lashes>1)o+=ln(`M${e-d*4} ${cy-9} L${e+d*.5} ${cy-14}`,2.4)}
  }
  const by=(icon?27.5:30.5)+(M.side&&d>0?-3.5:0)+(L.raise&&d>0?-4:0)+(L.big?-3:0)+(M.lost?-1:0), k=(M.lost?-.8:angry)*3.4*-d;
  if(!L.lashes||M.brow||M.side)o+=ln(`M${cx-8.5*(icon?1.2:1)} ${by-k} L${cx+8.5*(icon?1.2:1)} ${by+k}`,3.6);
 }
 const my=icon?4.5:0;
 const G=`<path d="M41 69.5 Q50 73 59 69.5 Q57 79.5 50 79.5 Q43 79.5 41 69.5 Z" fill="${K}"/>`;
 if(M.talk)o+=`<ellipse cx="50" cy="73.5" rx="${5.5+2.5*M.talk}" ry="${1.4+6*M.talk}" fill="${K}"/>`;
 else if(M.lost||L.mouth=='wobble'&&!M.brow&&mood!='SLEEPY')o+=ln('M41 74 Q44.5 69.5 48 73 Q51.5 76.5 55 73 Q57 71 59 72',3.2);
 else if(mood=='SLEEPY'&&L.mouth!='fangs')o+=`<circle cx="50" cy="73" r="3" fill="none" stroke="${K}" stroke-width="2.4"/>`;
 else if(M.side)o+=ln(L.mouth=='smirk'?'M43 73 Q52 76 58 69':`M${icon?42:44} ${73.5+my} L${icon?59:57} ${71+my}`,3.2);
 else if(M.brow||L.mouth=='frown')o+=ln('M43 75.5 Q50 69.5 57 75.5',3.2);
 else if(L.mouth=='grin')o+=G; else o+=ln(L.mouth=='flat'?'M44 73 L56 73':L.mouth=='smirk'?'M43 71 Q51 77 58 69':'M43 71 Q50 77 57 71',3.2);
 return `<g>${o}${put(L.front)}</g>`;
}

const LIMIT=50, MAX=100, $=s=>document.querySelector(s);
const dial=$('.dial'), range=$('#speed'), faceEl=$('.dial__face'), fill=$('.dial__fill'), num=$('.dial__num'), line=$('.said__line'), who=$('.said__who');
if(!dial)return;
let key='MOCHI', gaze=null;
const level=v=>v<=LIMIT?0:v<LIMIT+10?1:2, MOOD=['CHILL','SIDE','MAD'];
function draw(){ const l=level(+range.value); faceEl.innerHTML=face(FACES[key].look,MOOD[l],'f',false,l==1?null:gaze); }
function update(){
 const v=+range.value, l=level(v), f=FACES[key];
 num.textContent=v; fill.style.strokeDasharray=v/MAX*100+' 200'; dial.dataset.level=l;
 range.style.setProperty('--v',v/MAX*100+'%');
 range.setAttribute('aria-valuetext',v+' km/h, limit '+LIMIT);
 if(line.textContent!==f.lines[l])line.textContent=f.lines[l];
 who.textContent=f.name; draw();
}
range.addEventListener('input',update);
document.querySelectorAll('.pick input').forEach(i=>i.addEventListener('change',()=>{key=i.value;update()}));
// The eyes follow the pointer, like they follow the tilt of the phone in the app.
if(matchMedia('(hover:hover) and (pointer:fine)').matches&&!matchMedia('(prefers-reduced-motion:reduce)').matches){
 let wait=0;
 addEventListener('pointermove',e=>{ if(wait)return; wait=requestAnimationFrame(()=>{ wait=0;
  const r=faceEl.getBoundingClientRect(); if(r.bottom<0)return;
  const dx=e.clientX-(r.left+r.width/2), dy=e.clientY-(r.top+r.height/2), d=Math.hypot(dx,dy)||1, k=Math.min(1,d/220);
  gaze={px:dx/d*4.6*k,py:dy/d*5*k}; draw(); }); },{passive:true});
}
dial.classList.add('is-live'); update();
})();
