// Renders app/src/main/assets/diagrams.json as a contact sheet PNG to review the poses.
// Mirrors the Kotlin renderer (ui/components/ExerciseDiagram.kt). Usage:
//   node tools/render-poses.mjs <out.png> [pattern ...]
import { readFileSync } from "node:fs";
import { chromium } from "/usr/local/lib/node_modules/playwright/index.mjs";

const here = new URL("..", import.meta.url).pathname;
const data = JSON.parse(readFileSync(here + "app/src/main/assets/diagrams.json", "utf8"));
const out = process.argv[2] ?? "poses.png";
const only = process.argv.slice(3);

const L = { torso: 26, neck: 3, head: 5, upper: 15, fore: 14, thigh: 21, shin: 20, foot: 7 };
const dir = (a) => [Math.sin((a * Math.PI) / 180), Math.cos((a * Math.PI) / 180)];
const add = (p, d, s) => [p[0] + d[0] * s, p[1] + d[1] * s];

function ik(r, t, a, b, side) {
  const dx = t[0] - r[0], dy = t[1] - r[1];
  const raw = Math.hypot(dx, dy) || 0.001;
  const d = Math.min(Math.max(raw, Math.abs(a - b) + 0.01), a + b - 0.01);
  const u = [dx / raw, dy / raw];
  const n = [-u[1], u[0]];
  const along = (a * a - b * b + d * d) / (2 * d);
  const h = Math.sqrt(Math.max(0, a * a - along * along));
  const j = [r[0] + u[0] * along + n[0] * h * side, r[1] + u[1] * along + n[1] * h * side];
  const jl = Math.hypot(t[0] - j[0], t[1] - j[1]) || 0.001;
  const e = [j[0] + ((t[0] - j[0]) / jl) * b, j[1] + ((t[1] - j[1]) / jl) * b];
  return [j, e];
}

function solve(p) {
  const td = dir(p.torso);
  const sh = add(p.hip, td, L.torso);
  const head = add(sh, td, L.neck + L.head);
  const [el, hand] = ik(sh, p.hand, L.upper, L.fore, p.elbow);
  const [kn, ank] = ik(p.hip, p.foot, L.thigh, L.shin, p.knee);
  const toe = add(ank, dir(p.footAngle ?? 90), L.foot);
  const r = { hip: p.hip, sh, head, el, hand, kn, foot: ank, toe, shoulder: sh, knee: kn };
  if (p.foot2) {
    const [k2, a2] = ik(p.hip, p.foot2, L.thigh, L.shin, p.knee2 ?? p.knee);
    r.kn2 = k2; r.foot2 = a2; r.toe2 = add(a2, dir(p.foot2Angle ?? 90), L.foot);
  }
  return r;
}

function svg(pattern, pose) {
  const j = solve(pose);
  const ln = (a, b, w, c) => `<line x1="${a[0]}" y1="${a[1]}" x2="${b[0]}" y2="${b[1]}" stroke="${c}" stroke-width="${w}" stroke-linecap="round"/>`;
  let s = `<svg viewBox="0 0 100 100" width="220" height="220" style="background:#18242B">`;
  s += ln([0, pattern.floor ?? 90], [100, pattern.floor ?? 90], 1, "#2c3d46");
  const props = [...pattern.props, ...(pose.props ?? [])];
  for (const pr of props) {
    if (pr.t === "line") s += ln([pr.p[0], pr.p[1]], [pr.p[2], pr.p[3]], pr.w ?? 2.5, "#4d6470");
    if (pr.t === "cable") s += ln(pr.from, j[pr.to], 0.7, "#9DB4C0") + `<circle cx="${pr.from[0]}" cy="${pr.from[1]}" r="1.6" fill="#9DB4C0"/>`;
  }
  const col = "#E8F1F4";
  if (j.kn2) { s += ln(j.hip, j.kn2, 3.2, "#7d93a0") + ln(j.kn2, j.foot2, 3.2, "#7d93a0") + ln(j.foot2, j.toe2, 2.6, "#7d93a0"); }
  s += ln(j.hip, j.sh, 4, col) + ln(j.hip, j.kn, 3.4, col) + ln(j.kn, j.foot, 3.4, col) + ln(j.foot, j.toe, 2.8, col);
  s += ln(j.sh, j.el, 3, col) + ln(j.el, j.hand, 3, col);
  s += `<circle cx="${j.head[0]}" cy="${j.head[1]}" r="${L.head}" fill="${col}"/>`;
  for (const pr of props) {
    const at = j[pr.at];
    if (!at) continue;
    if (pr.t === "grip") s += `<circle cx="${at[0]}" cy="${at[1]}" r="2" fill="#5EE0D0"/>`;
    if (pr.t === "bar") s += `<circle cx="${at[0]}" cy="${at[1]}" r="4.5" fill="none" stroke="#5EE0D0" stroke-width="2"/>`;
    if (pr.t === "db") s += `<rect x="${at[0] - 4}" y="${at[1] - 2}" width="8" height="4" rx="1" fill="#5EE0D0"/>`;
    if (pr.t === "roll" || pr.t === "pad") s += `<circle cx="${at[0]}" cy="${at[1]}" r="3" fill="#5EE0D0"/>`;
  }
  return s + "</svg>";
}

let html = `<body style="margin:0;background:#0E1519;color:#E8F1F4;font:12px sans-serif;display:flex;flex-wrap:wrap;gap:8px;padding:8px;width:1880px">`;
for (const [k, p] of Object.entries(data)) {
  if (only.length && !only.includes(k)) continue;
  html += `<div><div>${k}</div>${svg(p, p.start)}${svg(p, p.end)}</div>`;
}
html += "</body>";
const b = await chromium.launch();
const page = await b.newPage({ viewport: { width: 1900, height: 400 } });
await page.setContent(html);
await page.screenshot({ path: out, fullPage: true });
await b.close();
console.log(out);
