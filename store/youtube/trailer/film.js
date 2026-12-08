/* Workis 90 saniyede — çizgi film. Her kare yalnızca t'ye bağlıdır: Film.render(ctx, t, lang).
   Tek kiremit çizgi sahneden sahneye geçer: masa → slash → telefon kenarı → üç satıcı → yol → masa → slash. */
(() => {
const W = 1920, H = 1080, DUR = 90;
const C = { bg:'#262220', sf:'#302b28', dk:'#1f1c1a', bd:'#463f3a', ink:'#f4f0e8', mu:'#b3aaa0', fa:'#857c73',
            k:'#d95f2e', kf:'#e8703f', g:'#6fb58a', be:'#d9c4a3', gr:'#6b625a' };

const S = {
 tr: {
  c1:'Bir malzeme lazım. Sonra üç telefon, beş e-posta, bir tablo.', lPhone:'3 telefon', lMail:'5 e-posta', lSheet:'1 tablo',
  c2:'Ya da tek bir yer.',
  ask1:'4 yangın dolabı, 20 adet 6 kg KKT söndürücü lazım',
  it1:'Yangın dolabı', it2:'KKT söndürücü 6 kg', it3:'Küresel vana DN25', q1:'4 adet', q2:'20 adet', q3:'6 adet',
  add:'+ Listeye ekle', added:'✓ Listede', list:'ALIM LİSTESİ', rfq:'Teklif iste',
  c3:'Ne aradığınızı Jowi\'ye söyleyin. Ya da gösterin.',
  c3b:'Daha uygunu varsa Jowi söyler. "Keşke bunu alsaydım" demezsiniz.',
  better:'Dolap dış mekânda duracaksa paslanmaz gövdelisi daha uygun.', switchTo:'Buna geç', switched:'✓ Bu ürüne geçildi', it1b:'Paslanmaz yangın dolabı',
  rExpert:'uzmanınız gibi', rSeller:'işini bilen satıcı gibi', rBuyer:'satın almacınız gibi', rAcct:'muhasebeciniz gibi',
  like:'Jowi: şirketinizi ve geçmişini bilen deneyimli çalışanınız gibi.',
  c4:'Talebiniz doğrudan satıcılara gider. Arada kimse yok.', quote:'Teklif',
  unit:'birim fiyat, TL', deliv:'Teslim', total:'Toplam', d:['5 gün','3 gün','7 gün'],
  note:'Demo Tesisat\'ı öneririm: toplam en düşük, teslim en hızlı. Söndürücüde Numune Yapı adette 50 TL daha ucuz.',
  c5:'Jowi karşılaştırır, nedenini söyler. Karar her zaman sizin.',
  m:['Onaylandı','Yolda','Teslim edildi'],
  c6:'Onayladığınız teklif siparişe döner. Her adımını izlersiniz.',
  ask2:'ABC\'ye borcumuz var mı?', cari:'CARİ', amt:['48.600,00 TL','12.400,00 TL','0,00 TL'],
  due:['vade 15 Aralık','vade 28 Aralık','✓ ödendi'],
  ans2:'ABC Yangın\'a bir açık faturanız var: 48.600,00 TL, vadesi 15 Aralık.',
  ask3:'Bu dolabı en son kimden, kaça almıştık?', ans3:'Demo Tesisat\'tan, 12 Kasım\'da. Adedi 3.250,00 TL.',
  ord:'SİPARİŞ · 12 KASIM', ordLine:'Yangın dolabı × 4', ordAmt:'3.250,00 TL',
  c8:'Dün ne aldınız, kime ne borçlusunuz: sormanız yeter.',
  tag:'Aracısız B2B tedarik. Alıcılar için ücretsiz.', loc:'tr-TR'
 },
 en: {
  c1:'You need one part. Then three calls, five e-mails, one spreadsheet.', lPhone:'3 calls', lMail:'5 e-mails', lSheet:'1 spreadsheet',
  c2:'Or one place.',
  ask1:'I need 4 fire hose cabinets and 20 powder extinguishers, 6 kg',
  it1:'Fire hose cabinet', it2:'Powder extinguisher 6 kg', it3:'Ball valve DN25', q1:'4 pcs', q2:'20 pcs', q3:'6 pcs',
  add:'+ Add to list', added:'✓ In list', list:'PURCHASE LIST', rfq:'Request quotes',
  c3:'Tell Jowi what you need. Or show it.',
  c3b:'If something fits better, Jowi says so. No regrets later.',
  better:'If the cabinet stands outdoors, the stainless-steel body suits it better.', switchTo:'Switch to this', switched:'✓ Switched to this product', it1b:'Stainless fire hose cabinet',
  rExpert:'like your expert', rSeller:'like a seller who knows the trade', rBuyer:'like your buyer', rAcct:'like your accountant',
  like:'Jowi: like a seasoned colleague who knows your company and its history.',
  c4:'Your request goes straight to sellers. No one in between.', quote:'Quote',
  unit:'unit price, TL', deliv:'Delivery', total:'Total', d:['5 days','3 days','7 days'],
  note:'I recommend Demo Tesisat: lowest total, fastest delivery. Numune Yapı is 50 TL cheaper per extinguisher.',
  c5:'Jowi compares and gives its reasons. The decision is always yours.',
  m:['Approved','On the way','Delivered'],
  c6:'The quote you approve becomes an order. You follow every step.',
  ask2:'Do we owe ABC anything?', cari:'ACCOUNT', amt:['48,600.00 TL','12,400.00 TL','0.00 TL'],
  due:['due 15 December','due 28 December','✓ paid'],
  ans2:'You have one open invoice to ABC Yangın: 48,600.00 TL, due 15 December.',
  ask3:'Who did we last buy this cabinet from, and for how much?', ans3:'From Demo Tesisat, on 12 November. 3,250.00 TL each.',
  ord:'ORDER · 12 NOVEMBER', ordLine:'Fire hose cabinet × 4', ordAmt:'3,250.00 TL',
  c8:'What you bought, what you owe: just ask.',
  tag:'Direct B2B supply. Free for buyers.', loc:'en-US'
 }
};
const SELLERS = ['Örnek Yangın', 'Demo Tesisat', 'Numune Yapı'], CITIES = ['İstanbul', 'İzmir', 'Gaziantep'];
const PRICES = [[3400, 3250, 3600], [890, 920, 870], [410, 395, 440]], TOTALS = [33860, 33770, 34440];
const BEST = [1, 2, 1]; // satır başına en düşük sütun

let ctx, L;
const cl = (x, a = 0, b = 1) => Math.max(a, Math.min(b, x));
const lerp = (a, b, t) => a + (b - a) * t;
const io = t => t < .5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
const out = t => 1 - Math.pow(1 - t, 3);
const seg = (t, a, b) => cl((t - a) / (b - a));
const num = n => n.toLocaleString(L.loc);
const fade = (t, a, b, d = .5) => Math.min(seg(t, a, a + d), 1 - seg(t, b - d, b));

// ---- çizim yardımcıları
const svgNS = 'http://www.w3.org/2000/svg';
let probe; const lens = new Map(), paths = new Map();
function plen(d) {
  if (!lens.has(d)) {
    if (!probe) { const s = document.createElementNS(svgNS, 'svg'); s.setAttribute('width', 0); s.setAttribute('height', 0);
      s.style.position = 'absolute'; probe = document.createElementNS(svgNS, 'path'); s.appendChild(probe); document.body.appendChild(s); }
    probe.setAttribute('d', d); lens.set(d, probe.getTotalLength()); paths.set(d, new Path2D(d));
  }
  return lens.get(d);
}
function draw(d, f = 1, c = C.ink, w = 5) {
  if (f <= 0) return; const n = plen(d);
  ctx.save(); ctx.strokeStyle = c; ctx.lineWidth = w; ctx.lineCap = 'round'; ctx.lineJoin = 'round';
  if (f < 1) ctx.setLineDash([n * f, n + 20]);
  ctx.stroke(paths.get(d)); ctx.restore();
}
function line(x1, y1, x2, y2, c = C.ink, w = 5, f = 1) {
  if (f <= 0) return; ctx.save(); ctx.strokeStyle = c; ctx.lineWidth = w; ctx.lineCap = 'round';
  ctx.beginPath(); ctx.moveTo(x1, y1); ctx.lineTo(lerp(x1, x2, f), lerp(y1, y2, f)); ctx.stroke(); ctx.restore();
}
function rr(x, y, w, h, r, fill, stroke, sw = 2) {
  ctx.beginPath(); ctx.roundRect(x, y, w, h, r);
  if (fill) { ctx.fillStyle = fill; ctx.fill(); }
  if (stroke) { ctx.strokeStyle = stroke; ctx.lineWidth = sw; ctx.stroke(); }
}
function dot(x, y, r, c) { ctx.beginPath(); ctx.arc(x, y, r, 0, 7); ctx.fillStyle = c; ctx.fill(); }
function A(a, fn) { if (a <= 0) return; ctx.save(); ctx.globalAlpha *= cl(a); fn(); ctx.restore(); }
function at(x, y, s, fn, rot = 0) { ctx.save(); ctx.translate(x, y); if (rot) ctx.rotate(rot); ctx.scale(s, s); fn(); ctx.restore(); }
const fnt = (k, s, w) => `${w || (k === 'mono' ? 500 : 400)} ${s}px ${k === 'mono' ? '"IBM Plex Mono"' : '"IBM Plex Sans"'}, sans-serif`;
function txt(s, x, y, o = {}) {
  ctx.save(); ctx.font = fnt(o.f || 'sans', o.s || 32, o.w); ctx.fillStyle = o.c || C.ink;
  ctx.textAlign = o.a || 'left'; ctx.textBaseline = 'alphabetic'; if (o.al != null) ctx.globalAlpha *= cl(o.al);
  ctx.fillText(s, x, y); ctx.restore();
}
const tw = (s, k, sz, w) => { ctx.save(); ctx.font = fnt(k, sz, w); const n = ctx.measureText(s).width; ctx.restore(); return n; };
const wraps = new Map();
function wrap(s, maxW, k, sz, w) {
  const key = s + '|' + maxW + k + sz + w; if (wraps.has(key)) return wraps.get(key);
  const out = []; let cur = '';
  for (const word of s.split(' ')) { const t = cur ? cur + ' ' + word : word; if (tw(t, k, sz, w) > maxW && cur) { out.push(cur); cur = word; } else cur = t; }
  if (cur) out.push(cur); wraps.set(key, out); return out;
}
// yazılan paragraf: f oranında harf görünür; yükseklik hep tam metne göre
function para(s, x, y, maxW, f, o = {}) {
  const sz = o.s || 32, lh = o.lh || sz * 1.36, lines = wrap(s, maxW, o.f || 'sans', sz, o.w);
  let left = Math.round(s.length * cl(f));
  lines.forEach((ln, i) => { if (left <= 0) return; txt(ln.slice(0, left), x, y + sz + i * lh, o); left -= ln.length + 1; });
  return lines.length * lh;
}
function caption(key, t, a, b) { const al = fade(t, a, b); if (al > 0) txt(L[key], W / 2, 1002, { s: 42, w: 500, c: C.be, a: 'center', al }); }

function roleTag(key, t, a, b) {
  const al = fade(t, a, b, .4); if (al <= 0) return;
  A(al, () => { const r = L[key], x = 1800 - tw(r, 'sans', 30, 500), jw = tw('Jowi', 'mono', 30, 600);
    txt(r, x, 112, { s: 30, w: 500, c: C.be }); txt('Jowi', x - 18, 112, { f: 'mono', s: 30, w: 600, a: 'right' });
    line(x - 18 - jw - 26, 116, x - 18 - jw - 12, 78, C.k, 7); });
}

// ---- figürler (taban y=0, masa çizgisi)
const SHO = 'M -110 0 C -110 -70 -60 -100 0 -100 C 60 -100 110 -70 110 0';
const HEAD = 'M 50 -160 A 50 50 0 1 0 -50 -160 A 50 50 0 1 0 50 -160';
const SMILE = 'M -14 -140 C -6 -132 6 -132 14 -140';
const X = {
  elif: ['M -50 -165 C -56 -232 56 -232 50 -165', 'M 18 -234 A 18 18 0 1 0 -18 -234 A 18 18 0 1 0 18 -234'],
  murat: ['M -46 -182 C -40 -216 40 -216 46 -182', 'M -6 -165 A 13 13 0 1 0 -32 -165 A 13 13 0 1 0 -6 -165 M 32 -165 A 13 13 0 1 0 6 -165 A 13 13 0 1 0 32 -165', 'M -15 -147 L 15 -147'],
  usta: ['M -64 -186 L 64 -186', 'M -50 -186 C -50 -248 50 -248 50 -186', 'M 0 -246 L 0 -186'],
  s0: ['M -52 -190 L 72 -190', 'M -50 -190 C -50 -236 50 -236 50 -190'],
  s1: ['M -46 -182 C -40 -216 40 -216 46 -182', 'M -6 -165 A 13 13 0 1 0 -32 -165 A 13 13 0 1 0 -6 -165 M 32 -165 A 13 13 0 1 0 6 -165 A 13 13 0 1 0 32 -165'],
  s2: ['M -50 -160 C -62 -242 62 -242 50 -160', 'M -50 -160 L -58 -104 M 50 -160 L 58 -104']
};
function person(x, y, s, f, kind, al = 1) {
  if (f <= 0 || al <= 0) return;
  A(al, () => at(x, y, s, () => {
    draw(SHO, seg(f, 0, .5)); draw(HEAD, seg(f, .25, .75));
    X[kind].forEach((d, i) => draw(d, seg(f, .55 + i * .1, .95)));
    const e = seg(f, .85, 1);
    if (e > 0) A(e, () => { dot(-18, -165, 4.5, C.ink); dot(18, -165, 4.5, C.ink); draw(SMILE, 1, C.ink, 4); });
  }));
}

// ---- küçük simgeler (yerel -32..32)
const IC = {
  cab: ['M -22 -26 H 22 V 26 H -22 Z', 'M 12 0 A 12 12 0 1 0 -12 0 A 12 12 0 1 0 12 0', 'M 0 0 L 8 0'],
  ext: ['M -10 -8 H 10 V 26 H -10 Z', 'M -4 -8 V -18 H 6', 'M 6 -18 L 20 -24', 'M -10 4 H 10'],
  val: ['M -30 0 H -12 M 12 0 H 30', 'M 12 0 A 12 12 0 1 0 -12 0 A 12 12 0 1 0 12 0', 'M 0 -12 V -22 M -14 -22 H 14', 'M -30 -8 V 8 M 30 -8 V 8']
};
function icon(k, x, y, s = 1, c = C.ink, f = 1) { at(x, y, s, () => IC[k].forEach(d => draw(d, f, c, 3.5))); }
const TICK = 'M -12 0 L -3 9 L 13 -9';

// ---- telefon
const PX = 300, PY = 60, PW = 470, PH = 840, PR = 58;
const PHONE = `M ${PX} ${PY + PH - PR} L ${PX} ${PY + PR} A ${PR} ${PR} 0 0 1 ${PX + PR} ${PY} L ${PX + PW - PR} ${PY} A ${PR} ${PR} 0 0 1 ${PX + PW} ${PY + PR} L ${PX + PW} ${PY + PH - PR} A ${PR} ${PR} 0 0 1 ${PX + PW - PR} ${PY + PH} L ${PX + PR} ${PY + PH} A ${PR} ${PR} 0 0 1 ${PX} ${PY + PH - PR}`;
function phone(f, head = 1) {
  A(seg(f, .6, 1), () => rr(PX, PY, PW, PH, PR, C.dk));
  draw(PHONE, f, C.gr, 5);
  A(head, () => {
    line(PX + 36, PY + 84, PX + 50, PY + 46, C.k, 7);
    txt('Jowi', PX + 66, PY + 80, { f: 'mono', s: 32, w: 600 });
    line(PX + 24, PY + 108, PX + PW - 24, PY + 108, C.bd, 2);
  });
}
// baloncuk: mine → sağa yaslı; döndürdüğü: yükseklik
function bubble(text, y, f, mine, al = 1) {
  const sz = 30, lh = 40, maxW = mine ? 330 : 372, lines = wrap(text, maxW, 'sans', sz);
  const w = Math.max(...lines.map(l => tw(l, 'sans', sz))) + 44, h = lines.length * lh + 30;
  const x = mine ? PX + PW - 28 - w : PX + 28;
  A(al, () => { rr(x, y, w, h, 22, mine ? C.bd : C.sf, mine ? null : C.bd); para(text, x + 22, y + 13, maxW, f, { s: sz, lh }); });
  return h;
}
function dots(y, t, al) { A(al, () => { rr(PX + 28, y, 96, 52, 22, C.sf, C.bd); for (let i = 0; i < 3; i++) dot(PX + 56 + i * 20, y + 26 - 5 * Math.max(0, Math.sin(t * 7 - i * .9)), 5, C.mu); }); }

// ---- kiremit çizgi: merkez, yarı boy, açı
function kline(cx, cy, half, ang, w, f = 1, c = C.k) {
  const dx = Math.cos(ang) * half, dy = Math.sin(ang) * half; line(cx - dx, cy - dy, cx + dx, cy + dy, c, w, f);
}
const SL = { x: 585, y: 540, half: 125, ang: -70 * Math.PI / 180, w: 26 };  // logodaki slash
function logo(t0, t, al = 1) {
  A(al, () => txt('workis'.slice(0, Math.round(6 * seg(t, t0, t0 + 1))), 657, 610, { f: 'mono', s: 200, w: 500 }));
}

// ================= sahneler =================
const DESK = { x: 960, y: 720, half: 700 };

function sA(t) { // 0–8.2 masa, kâğıtlar, telefon
  const tilt = io(seg(t, 6.8, 8.2));
  const gone = 1 - seg(t, 6.8, 7.5);
  person(960, 720, 1, seg(t, 1, 2.6), 'elif', gone);
  // kâğıtlar
  const P = [[360, -7, 2.6], [500, 5, 3.0], [640, -3, 3.4], [430, 9, 3.8], [570, -11, 4.2]];
  P.forEach(([x, r, t0], i) => {
    const p = out(seg(t, t0, t0 + .5)), fall = seg(t, 6.8, 8) ** 2;
    A(p * (1 - fall), () => at(x, 720 - 62 - (i > 2 ? 14 : 0) - (1 - p) * 260 + fall * 700, 1, () => {
      rr(-46, -62, 92, 124, 6, C.sf, C.mu, 3); for (let k = 0; k < 4; k++) line(-28, -36 + k * 20, 28 - (k % 2) * 16, -36 + k * 20, C.fa, 3);
    }, (r + fall * 40) * Math.PI / 180));
  });
  A(fade(t, 3.2, 6.9, .3), () => txt(L.lMail, 500, 520, { f: 'mono', s: 30, c: C.mu, a: 'center' }));
  // masa telefonu
  const ph = out(seg(t, 4.2, 4.7)), fall = seg(t, 6.8, 8) ** 2;
  A(ph * (1 - fall), () => at(1250 + Math.sin(t * 40) * 3 * (1 - fall), 720 - 50 + fall * 700, 1, () => {
    rr(-28, -50, 56, 100, 12, C.sf, C.mu, 3);
    const k = (t * 1.6) % 1; A(1 - k, () => { draw('M -44 -70 C -60 -50 -60 -20 -44 0', 1, C.k, 4); draw('M 44 -70 C 60 -50 60 -20 44 0', 1, C.k, 4); });
  }, fall));
  A(fade(t, 4.4, 6.9, .3), () => txt(L.lPhone, 1250, 590, { f: 'mono', s: 30, c: C.mu, a: 'center' }));
  // tablo
  const sh = out(seg(t, 5.0, 5.5));
  A(sh * (1 - fall), () => at(1500, 720 - 62 - (1 - sh) * 260 + fall * 700, 1, () => {
    rr(-70, -62, 140, 124, 6, C.sf, C.mu, 3); for (let k = 1; k < 4; k++) { line(-70, -62 + k * 31, 70, -62 + k * 31, C.fa, 2); line(-70 + k * 35, -62, -70 + k * 35, 62, C.fa, 2); }
  }, (4 - fall * 30) * Math.PI / 180));
  A(fade(t, 5.2, 6.9, .3), () => txt(L.lSheet, 1500, 520, { f: 'mono', s: 30, c: C.mu, a: 'center' }));
  // masa çizgisi → slash
  kline(lerp(DESK.x, SL.x, tilt), lerp(DESK.y, SL.y, tilt), lerp(DESK.half, SL.half, tilt), lerp(0, SL.ang, tilt), lerp(10, SL.w, tilt), io(seg(t, 0, 1.2)));
  caption('c1', t, 1.6, 7);
}

function sB(t) { // 8.2–14.4 logo → telefon kenarı
  const m = io(seg(t, 12.8, 13.8)), V = -Math.PI / 2;
  logo(8.3, t, 1 - seg(t, 12.3, 12.9));
  const col = seg(t, 14, 14.6);
  phone(seg(t, 13.6, 14.6), seg(t, 14.2, 14.6));
  A(1 - col, () => kline(lerp(SL.x, PX, m), lerp(SL.y, PY + PH / 2, m), lerp(SL.half, PH / 2 - PR, m), lerp(SL.ang, V, m), lerp(SL.w, 6, m)));
  caption('c2', t, 9.4, 12.6);
}

const LX = 960, LY = 170, LW = 700, ROWH = 96;
function listCard(t, rows, al, sw = 0) { // rows: [görünme anı]
  A(al, () => {
    rr(LX, LY, LW, 70 + 3 * ROWH + 14, 20, C.sf, C.bd);
    txt(L.list, LX + 32, LY + 48, { f: 'mono', s: 24, c: C.fa });
    [['cab', L.it1, L.q1], ['ext', L.it2, L.q2], ['val', L.it3, L.q3]].forEach(([ic, n, q], i) => {
      const y = LY + 70 + i * ROWH, p = out(seg(t, rows[i], rows[i] + .5));
      line(LX + 24, y, LX + LW - 24, y, C.bd, 2);
      A(p, () => { icon(ic, LX + 64, y + 48, 1.1); txt(i === 0 && sw > .5 ? L.it1b : n, LX + 116, y + 60, { s: 34, al: i === 0 ? Math.abs(1 - 2 * sw) : 1, c: i === 0 && sw > .5 && sw < 1 ? C.kf : C.ink }); txt(q, LX + LW - 32, y + 60, { f: 'mono', s: 30, c: C.mu, a: 'right' }); });
    });
  });
}
const VALVE = ['M -150 0 H -60 M 60 0 H 150', 'M 60 0 A 60 60 0 1 0 -60 0 A 60 60 0 1 0 60 0', 'M 0 -60 V -112 M -72 -112 H 72', 'M -150 -32 V 32 M 150 -32 V 32'];

function sC(t) { // 14.4–28.8 Jowi + liste + daha uygun ürün
  const leave = io(seg(t, 28, 28.8));
  ctx.save(); ctx.translate(-90 * leave, 0); ctx.globalAlpha *= 1 - leave;
  phone(1);
  let y = PY + 130;
  y += bubble(L.ask1, y, seg(t, 14.5, 16.2), true) + 18;
  if (t < 17) dots(y, t, fade(t, 16.3, 17, .15));
  const rowsAt = [18.7, 19.2, 22.9], tapAt = [18.3, 18.8, 22.5], showAt = [17, 17.4, 22.0];
  const row = (i, yy) => {
    const [ic, n, q] = [['cab', L.it1, L.q1], ['ext', L.it2, L.q2], ['val', L.it3, L.q3]][i], p = out(seg(t, showAt[i], showAt[i] + .4));
    A(p, () => {
      rr(PX + 28, yy, PW - 56, 92, 18, C.sf, C.bd); icon(ic, PX + 72, yy + 46, 1);
      txt(n, PX + 116, yy + 40, { s: 28 }); txt(q, PX + 116, yy + 74, { f: 'mono', s: 22, c: C.fa });
      const done = t > tapAt[i] + .15;
      txt(done ? L.added : L.add, PX + PW - 46, yy + 74, { f: 'mono', s: 22, c: done ? C.g : C.kf, a: 'right' });
      const k = seg(t, tapAt[i], tapAt[i] + .5); if (k > 0 && k < 1) { ctx.beginPath(); ctx.arc(PX + PW - 110, yy + 64, 10 + 40 * k, 0, 7); ctx.strokeStyle = C.k; ctx.globalAlpha *= 1 - k; ctx.lineWidth = 3; ctx.stroke(); }
    });
    const fl = seg(t, tapAt[i] + .1, rowsAt[i] + .1);
    if (fl > 0 && fl < 1) { const e = io(fl); A(Math.sin(fl * Math.PI), () => txt(n, lerp(PX + 116, LX + 116, e), lerp(yy + 40, LY + 70 + i * ROWH + 60, e) - 60 * Math.sin(e * Math.PI), { s: lerp(28, 34, e), c: C.kf })); }
  };
  row(0, y); row(1, y + 104); y += 208 + 14;
  const pb = out(seg(t, 21.5, 22));
  A(pb, () => { rr(PX + PW - 28 - 150, y, 150, 104, 18, C.bd); at(PX + PW - 103, y + 58, .42, () => VALVE.forEach(d => draw(d, 1, C.ink, 9))); });
  row(2, y + 104 + 14);
  listCard(t, rowsAt, out(seg(t, 17.8, 18.4)), io(seg(t, 25.4, 26)));
  // vana: çizilir, kadraja alınır, flaş, telefona uçar
  const vd = seg(t, 19.6, 20.6), fly = io(seg(t, 21, 21.8));
  if (t > 19.6 && t < 21.8) {
    const cx = lerp(1310, PX + PW - 103, fly), cy = lerp(740, y + 58, fly), sc = lerp(1, .42, fly);
    A(1 - seg(t, 21.6, 21.8), () => at(cx, cy, sc, () => {
      VALVE.forEach((d, i) => draw(d, seg(vd, i * .2, .4 + i * .2), C.ink, 6));
      const br = out(seg(t, 20.4, 20.8)) * (1 - fly);
      A(br, () => [[-1, -1], [1, -1], [1, 1], [-1, 1]].forEach(([a, b]) => draw(`M ${a * 190} ${b * 100} V ${b * 150} H ${a * 150}`, 1, C.k, 6)));
    }));
    const fl = fade(t, 20.8, 21.1, .12); if (fl > 0) A(fl * .5, () => rr(1310 - 210, 740 - 170, 420, 340, 12, C.ink));
  }
  // Jowi'nin önerisi: daha uygun ürün
  const st = out(seg(t, 23.2, 23.8)) * (1 - seg(t, 26.6, 27));
  A(st, () => {
    rr(LX, 548, LW, 250, 20, C.sf, C.bd);
    line(LX + 30, 606, LX + 44, 568, C.k, 7); txt('Jowi', LX + 60, 602, { f: 'mono', s: 30, w: 600 });
    para(L.better, LX + 32, 618, LW - 64, seg(t, 23.6, 25), { s: 30, lh: 42 });
    if (t <= 25.5) A(seg(t, 24.8, 25.1), () => { rr(LX + 32, 722, 230, 58, 16, null, C.kf, 3); txt(L.switchTo, LX + 147, 761, { s: 28, w: 600, a: 'center', c: C.kf }); });
    else txt(L.switched, LX + 32, 762, { s: 28, w: 500, c: C.g });
    const k = seg(t, 25.3, 25.8); if (k > 0 && k < 1) { ctx.beginPath(); ctx.arc(LX + 147, 751, 16 + 70 * k, 0, 7); ctx.strokeStyle = C.ink; ctx.globalAlpha *= 1 - k; ctx.lineWidth = 4; ctx.stroke(); }
  });
  // düğme
  const bp = out(seg(t, 26.9, 27.4));
  A(bp, () => { rr(LX, 560 + (1 - bp) * 30, LW, 84, 20, C.kf); txt(L.rfq, LX + LW / 2, 615 + (1 - bp) * 30, { s: 34, w: 600, a: 'center', c: C.dk }); });
  const k = seg(t, 27.6, 28.1); if (k > 0 && k < 1) { ctx.save(); ctx.beginPath(); ctx.arc(LX + LW / 2, 602, 20 + 110 * k, 0, 7); ctx.strokeStyle = C.ink; ctx.globalAlpha *= 1 - k; ctx.lineWidth = 4; ctx.stroke(); ctx.restore(); }
  ctx.restore();
  roleTag('rExpert', t, 17, 22.9); roleTag('rSeller', t, 23.3, 27.9);
  caption('c3', t, 15.2, 22.9); caption('c3b', t, 23.2, 27.9);
}

const NODE = { x: 520, y: 540 }, SY = [290, 590, 880], SXP = 1470;
function sD(t) { // 28–36.6 üç satıcı
  const al = 1 - seg(t, 35.4, 36.2);
  A(al, () => {
    person(340, 660, .9, seg(t, 28.6, 29.8), 'elif');
    dot(NODE.x, NODE.y, 14 * out(seg(t, 28.4, 28.9)), C.k);
    SY.forEach((sy, i) => {
      const ex = SXP - 120, ey = sy - 95;
      line(NODE.x, NODE.y, ex, ey, C.k, 6, io(seg(t, 29 + i * .2, 30.3 + i * .2)));
      person(SXP, sy, .75, seg(t, 29.6 + i * .25, 31 + i * .25), 's' + i);
      const la = seg(t, 30.6 + i * .25, 31.1 + i * .25);
      txt(SELLERS[i], SXP + 110, sy - 105, { s: 30, w: 500, al: la }); txt(CITIES[i], SXP + 110, sy - 68, { f: 'mono', s: 22, c: C.fa, al: la });
    });
  });
  // teklif kartları geri döner, sonra tablo başlığına geçer
  SY.forEach((sy, i) => {
    const back = io(seg(t, 31.8 + i * .6, 33.4 + i * .6)); if (back <= 0) return;
    const toT = io(seg(t, 35.2, 36.4));
    const sx = SXP - 120, sy0 = sy - 95, hx = NODE.x + 130 + i * 120, hy = NODE.y;
    let x = lerp(sx, hx, back), y = lerp(sy0, hy, back);
    x = lerp(x, TX + C0 + i * CW + CW / 2, toT); y = lerp(y, TY + 50, toT);
    A(1 - seg(t, 36.1, 36.5), () => { rr(x - 46, y - 32, 92, 64, 10, C.sf, C.k, 3); txt(L.quote, x, y - 4, { f: 'mono', s: 19, a: 'center', c: C.mu }); line(x - 26, y + 12, x + 26, y + 12, C.fa, 3); });
  });
  caption('c4', t, 29.2, 35.4);
}

const TX = 330, TY = 150, C0 = 480, CW = 260, RH = 92, HH = 100;
function sE(t) { // 36–50.6 karşılaştırma
  const leave = seg(t, 49.4, 50.2), al = out(seg(t, 36, 36.8)) * (1 - leave);
  const pick = seg(t, 47, 48), dim = i => (i === 1 ? 1 : 1 - .55 * pick);
  A(al, () => {
    rr(TX, TY, C0 + 3 * CW, HH + 5 * RH, 20, C.sf, C.bd);
    txt(L.unit, TX + 32, TY + 60, { f: 'mono', s: 22, c: C.fa });
    SELLERS.forEach((s, i) => txt(s, TX + C0 + i * CW + CW / 2, TY + 60, { s: 28, w: 600, a: 'center', al: seg(t, 36.3, 36.8) * dim(i) }));
    const rows = [[L.it1b, L.q1], [L.it2, L.q2], [L.it3, L.q3], [L.deliv, ''], [L.total, '']];
    const itemS = rows.slice(0, 3).some(([n]) => tw(n, 'sans', 30) > 330) ? 25 : 30; // ürün satırları aynı boyda
    rows.forEach(([n, q], r) => {
      const y = TY + HH + r * RH, p = out(seg(t, 37 + r * .55, 37.5 + r * .55));
      line(TX + 24, y, TX + C0 + 3 * CW - 24, y, C.bd, 2);
      A(p, () => {
        txt(n, TX + 32, y + 56, { s: r < 3 ? itemS : 30, w: r > 2 ? 600 : 400 }); if (q) txt(q, TX + C0 - 30, y + 56, { f: 'mono', s: 22, c: C.fa, a: 'right' });
        for (let i = 0; i < 3; i++) {
          const v = r < 3 ? num(PRICES[r][i]) : r === 3 ? L.d[i] : num(TOTALS[i]);
          txt(v, TX + C0 + i * CW + CW / 2, y + 57, { f: 'mono', s: r === 4 ? 32 : 30, w: r === 4 ? 600 : 500, a: 'center', al: dim(i) });
        }
      });
      const b = r < 3 ? BEST[r] : 1, m = seg(t, 40.4 + r * .3, 41 + r * .3);
      if (m > 0) { const cx = TX + C0 + b * CW + CW / 2; A(dim(b), () => draw(`M ${cx - 86} ${y + 20} H ${cx + 86} a 14 14 0 0 1 14 14 V ${y + 62} a 14 14 0 0 1 -14 14 H ${cx - 86} a 14 14 0 0 1 -14 -14 V ${y + 34} a 14 14 0 0 1 14 -14`, m, C.k, 3)); }
    });
    // Jowi'nin notu
    A(seg(t, 42, 42.4), () => { line(TX + 8, 800, TX + 22, 762, C.k, 7); txt('Jowi', TX + 38, 796, { f: 'mono', s: 30, w: 600 }); });
    para(L.note, TX + 140, 762, 1100, seg(t, 42.3, 45.4), { s: 32, c: C.ink, lh: 44 });
    // seçim
    const k = seg(t, 46, 46.6); if (k > 0 && k < 1) { ctx.save(); ctx.beginPath(); ctx.arc(TX + C0 + CW + CW / 2, TY + 50, 16 + 90 * k, 0, 7); ctx.strokeStyle = C.ink; ctx.globalAlpha *= 1 - k; ctx.lineWidth = 4; ctx.stroke(); ctx.restore(); }
  });
  // seçilen sütunun çerçevesi → koli
  const sel = seg(t, 46.2, 47.2);
  if (sel > 0) {
    const g = io(seg(t, 49.4, 50.6)), x = lerp(TX + C0 + CW + 8, 258, g), y = lerp(TY + 8, 606, g), w = lerp(CW - 16, 84, g), h = lerp(HH + 5 * RH - 16, 84, g), r = lerp(16, 8, g);
    if (g < 1) { ctx.save(); ctx.strokeStyle = C.k; ctx.lineWidth = lerp(4, 5, g); const per = 2 * (w + h); if (sel < 1) ctx.setLineDash([per * sel, per]); ctx.beginPath(); ctx.roundRect(x, y, w, h, r); ctx.stroke(); ctx.restore(); }
  }
  roleTag('rBuyer', t, 38, 49.2);
  caption('c5', t, 38, 49.2);
}

const ROAD = 720;
const TRUCK = ['M -150 -130 H 30 V -22 H -150 Z', 'M 30 -100 H 88 L 120 -60 V -22 H 30', 'M 46 -88 H 82 L 100 -62 H 46 Z'];
function box(x, y, s, qr = 0, scan = 0) {
  at(x, y, s, () => {
    rr(-42, -84, 84, 84, 8, C.sf, C.k, 5); line(-42, -56, 42, -56, C.k, 3);
    if (qr > 0) A(qr, () => { rr(-22, -48, 44, 44, 3, C.ink); for (let i = 0; i < 6; i++) for (let j = 0; j < 6; j++) if (((i * 7 + j * 13 + i * j * 3) % 5) < 2 || (i < 2 && j < 2) || (i > 3 && j < 2) || (i < 2 && j > 3)) { ctx.fillStyle = C.dk; ctx.fillRect(-20 + i * 6.8, -46 + j * 6.8, 6, 6); } });
    if (scan > 0 && scan < 1) line(-30, -48 + 44 * scan, 30, -48 + 44 * scan, C.kf, 4);
  });
}
function sF(t) { // 50–58.8 yol, kamyon, teslim
  const leave = seg(t, 58, 58.8);
  if (t < 58) line(160, ROAD, 1760, ROAD, C.k, 8, io(seg(t, 50.2, 51.2)));
  const go = io(seg(t, 51.9, 56)), tx = lerp(340, 1230, go);
  A(1 - leave, () => {
    // kilometre taşları
    [420, 900, 1380].forEach((x, i) => {
      const on = i === 0 ? seg(t, 51.3, 51.8) : i === 1 ? seg(tx, 800, 880) : seg(t, 57.3, 57.7), a = seg(t, 50.6 + i * .2, 51.1 + i * .2);
      A(a, () => {
        ctx.beginPath(); ctx.arc(x, 470, 28, 0, 7); ctx.strokeStyle = on > .5 ? C.g : C.bd; ctx.lineWidth = 4; ctx.stroke();
        at(x, 470, 1.2, () => draw(TICK, on, C.g, 5));
        txt(L.m[i], x, 548, { s: 30, w: 500, a: 'center', c: on > .5 ? C.ink : C.fa });
        if (i < 2) line(x + 44, 470, [900, 1380][i] - 44, 470, C.bd, 3);
      });
    });
    // kamyon
    const td = seg(t, 50.6, 51.7);
    at(tx, ROAD - 4, 1, () => {
      TRUCK.forEach((d, i) => draw(d, seg(td, i * .2, .5 + i * .25), C.ink, 5));
      [-100, 72].forEach(wx => { A(seg(td, .6, 1), () => { ctx.beginPath(); ctx.arc(wx, -22, 22, 0, 7); ctx.fillStyle = C.bg; ctx.fill(); ctx.strokeStyle = C.ink; ctx.lineWidth = 5; ctx.stroke(); const a = tx / 22; line(wx, -22, wx + Math.cos(a) * 14, -22 + Math.sin(a) * 14, C.ink, 4); }); });
      if (go > .02 && go < .98) A(Math.sin(go * Math.PI), () => [0, 1, 2].forEach(i => line(-175 - i * 30, -110 + i * 30, -235 - i * 30, -110 + i * 30, C.fa, 4)));
    });
    person(1630, ROAD, .85, seg(t, 54.2, 55.6), 'usta');
  });
  // koli: tablodan gelir, kamyona biner, sonda iner
  const hop = io(seg(t, 51.1, 51.8)), off = io(seg(t, 55.9, 56.8));
  let bx = lerp(300, tx - 60, hop), by = lerp(690, ROAD - 30, hop) - 120 * Math.sin(hop * Math.PI), bs = lerp(1, .9, hop);
  if (off > 0) { bx = lerp(tx - 60, 1440, off); by = lerp(ROAD - 30, ROAD - 6, off) - 150 * Math.sin(off * Math.PI); bs = lerp(.9, 1.15, off); }
  if (t >= 50.4) A(1 - leave, () => box(bx, by, bs, seg(t, 56.6, 56.9), seg(t, 56.9, 57.4)));
  caption('c6', t, 51.2, 57.8);
}

const CX = 1330, CY = 200, CWD = 500, CR = 118;
function cari(t, t0, al, hi) {
  const p = out(seg(t, t0, t0 + .8));
  A(al * p, () => {
    ctx.save(); ctx.translate((1 - p) * 120, 0);
    rr(CX, CY, CWD, 70 + 3 * CR + 10, 20, C.sf, C.bd); txt(L.cari, CX + 32, CY + 48, { f: 'mono', s: 24, c: C.fa });
    [['ABC Yangın', 0], ['Numune Yapı', 1], ['Demo Tesisat', 2]].forEach(([n, i], r) => {
      const y = CY + 70 + r * CR; line(CX + 24, y, CX + CWD - 24, y, C.bd, 2);
      txt(n, CX + 32, y + 50, { s: 32, w: 500 }); txt(L.amt[i], CX + CWD - 30, y + 50, { f: 'mono', s: 28, a: 'right' });
      txt(L.due[i], CX + 32, y + 90, { f: 'mono', s: 22, c: i === 2 ? C.g : C.fa });
    });
    line(CX + 3, CY + 70 + 12, CX + 3, CY + 70 + CR - 12, C.k, 6, hi);
    ctx.restore();
  });
}
function sG(t) { // 58–68.8 akşam, soru
  const leave = seg(t, 68, 68.8), sh = io(seg(t, 58, 59.2));
  // yol → masa
  if (t < 68) line(lerp(160, 260, sh), ROAD, lerp(1760, 1140, sh), ROAD, C.k, lerp(8, 10, sh));
  A(seg(t, 58.6, 59.6) * (1 - leave), () => {
    const sy = lerp(240, 330, seg(t, 58.6, 68));
    ctx.save(); ctx.beginPath(); ctx.rect(190, 150, 250, 290); ctx.clip(); dot(315, sy, 62, C.k); ctx.restore();
    draw('M 190 150 H 440 V 440 H 190 Z M 315 150 V 440 M 190 295 H 440', seg(t, 58.6, 59.8), C.gr, 5);
  });
  person(520, ROAD, 1, seg(t, 58.8, 60.2), 'elif', 1 - leave);
  person(840, ROAD, 1.05, seg(t, 59.2, 60.6), 'murat', 1 - leave);
  // konuşma balonu
  const b = out(seg(t, 60.6, 61)), w = tw(L.ask2, 'sans', 38, 500) + 72;
  A(b * (1 - leave), () => { rr(780, 360, w, 92, 26, C.sf, C.mu, 3); draw('M 840 452 L 852 484 L 884 452', 1, C.mu, 3); txt(L.ask2.slice(0, Math.round(L.ask2.length * seg(t, 60.9, 62.6))), 816, 420, { s: 38, w: 500 }); });
  cari(t, 63.4, 1, io(seg(t, 65, 65.8)));
}

function sH(t) { // 68–80.6 Jowi geçmişi okur
  const leave = seg(t, 79.4, 80.2);
  // masa çizgisi telefona çekilir
  const m = io(seg(t, 68, 69)); A(1 - seg(t, 69, 69.6), () => kline(lerp(700, PX, m), lerp(ROAD, PY + PH / 2, m), lerp(440, PH / 2 - PR, m), lerp(0, -Math.PI / 2, m), lerp(10, 6, m)));
  A(1 - leave, () => {
    phone(seg(t, 68.6, 69.6), seg(t, 69.2, 69.6));
    cari(t, 0, 1, 1);
    let y = PY + 130;
    if (t > 69.5) y += bubble(L.ask2, y, seg(t, 69.6, 70.6), true) + 18;
    if (t > 70.7 && t < 71.5) dots(y, t, fade(t, 70.7, 71.5, .15));
    const a1y = y;
    if (t >= 71.5) y += bubble(L.ans2, y, seg(t, 71.5, 73.6), false) + 26;
    if (t > 74.2) y += bubble(L.ask3, y, seg(t, 74.3, 75.7), true) + 18;
    if (t > 75.8 && t < 76.6) dots(y, t, fade(t, 75.8, 76.6, .15));
    const a2y = y;
    if (t >= 76.6) bubble(L.ans3, y, seg(t, 76.6, 78.4), false);
    // sipariş kaydı
    const o = out(seg(t, 73.6, 74.3));
    A(o, () => { rr(CX, 690, CWD, 180, 20, C.sf, C.bd); txt(L.ord, CX + 32, 738, { f: 'mono', s: 24, c: C.fa }); line(CX + 24, 760, CX + CWD - 24, 760, C.bd, 2);
      txt(L.ordLine, CX + 32, 810, { s: 32, w: 500 }); txt(L.ordAmt, CX + CWD - 30, 848, { f: 'mono', s: 28, a: 'right' }); txt('Demo Tesisat', CX + 32, 848, { f: 'mono', s: 22, c: C.fa }); });
    // kayıttan cevaba giden çizgi
    draw(`M ${CX} ${CY + 70 + CR / 2} C ${CX - 200} ${CY + 70 + CR / 2} ${PX + PW + 220} ${a1y + 50} ${PX + PW + 14} ${a1y + 50}`, io(seg(t, 71.1, 72.1)), C.k, 5);
    draw(`M ${CX} 780 C ${CX - 200} 780 ${PX + PW + 220} ${a2y + 40} ${PX + PW + 14} ${a2y + 40}`, io(seg(t, 76.2, 77.2)), C.k, 5);
  });
  roleTag('rAcct', t, 70.2, 79.2);
  caption('c8', t, 70.2, 79.2);
}

function sI(t) { // 80–90 kapanış
  const m = io(seg(t, 79.8, 81.2));
  const a0 = Math.atan2(-150, 400);
  kline(lerp(990, SL.x, m), lerp(430, SL.y, m), lerp(200, SL.half, m), lerp(a0, SL.ang, m), lerp(5, SL.w, m) * (1 + .06 * Math.sin(cl(t - 85, 0, 1) * Math.PI)), seg(t, 79.6, 80));
  logo(81.1, t);
  txt(L.like, W / 2, 790, { s: 44, w: 500, c: C.ink, a: 'center', al: fade(t, 82.4, 85.7, .5) });
  txt(L.tag, W / 2, 790, { s: 46, w: 500, c: C.be, a: 'center', al: seg(t, 85.8, 86.5) });
  txt('workis.ai', W / 2, 872, { f: 'mono', s: 38, c: C.mu, a: 'center', al: seg(t, 86.6, 87.3) });
}

function render(c, t, lang = 'tr') {
  ctx = c; L = S[lang] || S.tr; t = cl(t, 0, DUR);
  ctx.setTransform(1, 0, 0, 1, 0, 0); ctx.globalAlpha = 1; ctx.fillStyle = C.bg; ctx.fillRect(0, 0, W, H);
  if (t < 8.2) sA(t);
  else if (t < 14.4) sB(t);
  else if (t < 28.8) { sC(t); if (t >= 28) sD(t); }
  else if (t < 36.6) { if (t >= 36) sE(t); sD(t); }
  else if (t < 50.6) { sE(t); if (t >= 50.2) sF(t); }
  else if (t < 58) sF(t);
  else if (t < 68) { if (t < 58.8) { A(1, () => sF(t)); } sG(t); }
  else if (t < 79.6) { if (t < 68.8) sG(t); sH(t); }
  else { if (t < 80.2) sH(t); sI(t); }
}

window.Film = { W, H, DUR, render,
  fonts: () => Promise.all(['500 40px "IBM Plex Mono"', '600 40px "IBM Plex Mono"', '400 40px "IBM Plex Sans"', '500 40px "IBM Plex Sans"', '600 40px "IBM Plex Sans"'].map(f => document.fonts.load(f, 'workisİşğü'))) };
})();
