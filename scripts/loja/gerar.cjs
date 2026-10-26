// calcTotal — imagens da Play Store a partir do mesmo desenho do logo do app (ui/components/Brand.kt):
// playstore/icone-512.png e playstore/destaque-1024x500.png. Requer Playwright com Chromium.
// Uso: node scripts/loja/gerar.cjs
const path = require('node:path');
const fs = require('node:fs');
const { chromium } = require('playwright');

const ROOT = path.join(__dirname, '..', '..');
const OUT = path.join(ROOT, 'playstore');

// C branco abraçando a carinha: olhos + e ×, boca é o − sorrindo, bochechas são os pontinhos do ÷ (quadro de 512)
const DEFS = `<defs>
  <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#6a35f0"/><stop offset=".55" stop-color="#4a1fc4"/><stop offset="1" stop-color="#2a0f7a"/></linearGradient>
  <linearGradient id="gd" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#ffe08a"/><stop offset=".5" stop-color="#ffb703"/><stop offset="1" stop-color="#fb8500"/></linearGradient>
  <linearGradient id="tt" x1="0" x2="1"><stop offset="0" stop-color="#ffe08a"/><stop offset="1" stop-color="#fb8500"/></linearGradient>
</defs>`;
const MARK = `<path d="M378.6,153.2 A160,160 0 1,0 378.6,358.8" fill="none" stroke="#fff" stroke-width="64" stroke-linecap="round"/>
  <g stroke-linecap="round" fill="none" stroke-width="24">
    <path d="M208,186 v56 M180,214 h56" stroke="#5ee69a"/>
    <path d="M274,193 l40,40 M314,193 l-40,40" stroke="url(#gd)"/>
    <path d="M200,282 Q252,338 304,282" stroke="#ff7a8a"/></g>
  <circle cx="178" cy="270" r="14" fill="#ffb3d1"/><circle cx="330" cy="270" r="14" fill="#ffb3d1"/>`;
const FONT = 'system-ui,Segoe UI,Roboto,sans-serif';

// A Play Store arredonda os cantos sozinha: o ícone vai quadrado, sem transparência.
const icon = `<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 512 512">${DEFS}
  <rect width="512" height="512" fill="url(#bg)"/>${MARK}</svg>`;

const feature = `<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="500" viewBox="0 0 1024 500">${DEFS}
  <rect width="1024" height="500" fill="url(#bg)"/>
  <g transform="translate(640,58) scale(0.75)"><rect width="512" height="512" rx="112" fill="#ffffff" fill-opacity=".08"/>${MARK}</g>
  <text x="64" y="200" font-family="${FONT}" font-weight="800" font-size="96" fill="#fff">calc<tspan fill="url(#tt)">Total</tspan></text>
  <text font-family="${FONT}" font-weight="700" font-size="34" fill="#e6ddff"><tspan x="66" y="266">Domine a tabuada</tspan><tspan x="66" y="310">em poucos minutos por dia</tspan></text>
  <text x="66" y="364" font-family="${FONT}" font-size="22" fill="#b9a8f0">Treino do dia · jogos · resposta por voz · sem internet</text>
</svg>`;

(async () => {
  const b = await chromium.launch();
  const p = await b.newPage();
  for (const [svg, w, h, name] of [[icon, 512, 512, 'icone-512.png'], [feature, 1024, 500, 'destaque-1024x500.png']]) {
    await p.setViewportSize({ width: w, height: h });
    await p.setContent(`<html><body style="margin:0">${svg}</body></html>`);
    fs.mkdirSync(OUT, { recursive: true });
    await p.locator('svg').screenshot({ path: path.join(OUT, name) });
    console.log('gerado', path.join('playstore', name));
  }
  await b.close();
})();
