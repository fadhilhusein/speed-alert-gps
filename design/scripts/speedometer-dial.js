/**
 * @schema 2.28
 * @input speed: number = 64
 * @input limit: number = 80
 * @input maxSpeed: number = 180
 * @input alarm: boolean = false
 */
const W = pencil.width;
const H = pencil.height;
const cx = W / 2;
const cy = 154;
const startDeg = 145;
const sweepDeg = 250;
const maxSpd = Math.max(20, pencil.input.maxSpeed);
const spd = Math.max(0, Math.min(maxSpd, pencil.input.speed));
const lim = Math.max(0, Math.min(maxSpd, pencil.input.limit));
const isAlarm = Boolean(pencil.input.alarm) || spd > lim;

const toRad = (d) => (d * Math.PI) / 180;
const pt = (r, deg) => [
  Math.round((cx + r * Math.cos(toRad(deg))) * 100) / 100,
  Math.round((cy + r * Math.sin(toRad(deg))) * 100) / 100
];
const valToDeg = (v) => startDeg + (v / maxSpd) * sweepDeg;

const arcPath = (r, d1, d2) => {
  if (Math.abs(d2 - d1) < 0.5) return "";
  const [x1, y1] = pt(r, d1);
  const [x2, y2] = pt(r, d2);
  const large = d2 - d1 > 180 ? 1 : 0;
  return "M " + x1 + " " + y1 + " A " + r + " " + r + " 0 " + large + " 1 " + x2 + " " + y2;
};

const rArc = 136;
const rTickOut = 124;
const rTickMajor = 111;
const rTickMinor = 117;
const rLabel = 94;

const nodes = [];

nodes.push({
  type: "path",
  name: "Base Arc Track",
  x: 0, y: 0, width: W, height: H,
  viewBox: [0, 0, W, H],
  geometry: arcPath(rArc, startDeg, valToDeg(lim)),
  stroke: "#1E2633",
  strokeWidth: 8,
  strokeLinecap: "round"
});

if (lim < maxSpd) {
  nodes.push({
    type: "path",
    name: "Danger Limit Arc Track",
    x: 0, y: 0, width: W, height: H,
    viewBox: [0, 0, W, H],
    geometry: arcPath(rArc, valToDeg(lim), startDeg + sweepDeg),
    stroke: isAlarm ? "#7F1D1D" : "#3B181E",
    strokeWidth: 8,
    strokeLinecap: "round"
  });
}

if (spd > 0) {
  const safeEnd = Math.min(spd, lim);
  if (safeEnd > 0) {
    nodes.push({
      type: "path",
      name: "Active Safe Arc",
      x: 0, y: 0, width: W, height: H,
      viewBox: [0, 0, W, H],
      geometry: arcPath(rArc, startDeg, valToDeg(safeEnd)),
      stroke: isAlarm ? "#F59E0B" : "#10B981",
      strokeWidth: 8,
      strokeLinecap: "round"
    });
  }
  if (spd > lim) {
    nodes.push({
      type: "path",
      name: "Active Overspeed Arc",
      x: 0, y: 0, width: W, height: H,
      viewBox: [0, 0, W, H],
      geometry: arcPath(rArc, valToDeg(lim), valToDeg(spd)),
      stroke: "#EF4444",
      strokeWidth: 10,
      strokeLinecap: "round"
    });
  }
}

let minorSafe = "";
let minorDanger = "";
let majorSafe = "";
let majorDanger = "";
let activeTicks = "";

const step = 5;
for (let v = 0; v <= maxSpd; v += step) {
  const deg = valToDeg(v);
  const isMajor = v % 20 === 0;
  const [x1, y1] = pt(rTickOut, deg);
  const [x2, y2] = pt(isMajor ? rTickMajor : rTickMinor, deg);
  const seg = "M " + x1 + " " + y1 + " L " + x2 + " " + y2 + " ";
  if (v <= spd && spd > 0) {
    activeTicks += seg;
  } else if (v > lim) {
    if (isMajor) majorDanger += seg;
    else minorDanger += seg;
  } else {
    if (isMajor) majorSafe += seg;
    else minorSafe += seg;
  }
}

if (minorSafe) nodes.push({type: "path", name: "Minor Ticks Safe", x: 0, y: 0, width: W, height: H, viewBox: [0, 0, W, H], geometry: minorSafe.trim(), stroke: "#2B3547", strokeWidth: 1.5});
if (majorSafe) nodes.push({type: "path", name: "Major Ticks Safe", x: 0, y: 0, width: W, height: H, viewBox: [0, 0, W, H], geometry: majorSafe.trim(), stroke: "#52627A", strokeWidth: 2.5});
if (minorDanger) nodes.push({type: "path", name: "Minor Ticks Danger", x: 0, y: 0, width: W, height: H, viewBox: [0, 0, W, H], geometry: minorDanger.trim(), stroke: "#5C1D24", strokeWidth: 1.5});
if (majorDanger) nodes.push({type: "path", name: "Major Ticks Danger", x: 0, y: 0, width: W, height: H, viewBox: [0, 0, W, H], geometry: majorDanger.trim(), stroke: "#B91C1C", strokeWidth: 2.5});
if (activeTicks) nodes.push({type: "path", name: "Active Ticks", x: 0, y: 0, width: W, height: H, viewBox: [0, 0, W, H], geometry: activeTicks.trim(), stroke: isAlarm ? "#EF4444" : "#10B981", strokeWidth: 2.5});

const limDeg = valToDeg(lim);
const [lx1, ly1] = pt(rArc + 10, limDeg);
const [lx2, ly2] = pt(rTickMajor - 4, limDeg);
nodes.push({
  type: "path",
  name: "Max Limit Marker Line",
  x: 0, y: 0, width: W, height: H,
  viewBox: [0, 0, W, H],
  geometry: "M " + lx1 + " " + ly1 + " L " + lx2 + " " + ly2,
  stroke: "#F59E0B",
  strokeWidth: 3.5,
  strokeLinecap: "round"
});

const [sx, sy] = pt(rArc, valToDeg(spd));
nodes.push({
  type: "ellipse",
  name: "Current Speed Tip",
  x: Math.round(sx - 7),
  y: Math.round(sy - 7),
  width: 14,
  height: 14,
  fill: isAlarm ? "#EF4444" : "#10B981",
  stroke: "#0B0D10",
  strokeWidth: 3
});

for (let v = 0; v <= maxSpd; v += 20) {
  const [tx, ty] = pt(rLabel, valToDeg(v));
  const isLim = Math.abs(v - lim) < 3;
  const overLim = v > lim;
  nodes.push({
    type: "text",
    name: "Scale " + v,
    x: Math.round(tx - 18),
    y: Math.round(ty - 9),
    textGrowth: "fixed-width-height",
    width: 36,
    height: 18,
    textAlign: "center",
    textAlignVertical: "middle",
    content: String(v),
    fontFamily: "Chakra Petch",
    fontSize: isLim ? 13 : 11,
    fontWeight: isLim ? "700" : "600",
    fill: isLim ? "#F59E0B" : (overLim ? "#F87171" : "#7C8BA1")
  });
}

return nodes;
