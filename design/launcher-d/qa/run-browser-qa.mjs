// Executable Real Browser QA & Screenshot Harness (L02-R3)
// Uses local Microsoft Edge via Chrome DevTools Protocol (CDP) + Node.js v22 built-in WebSocket.
// Zero external dependencies, $0 cost, reproducible.
// Usage: node design/launcher-d/qa/run-browser-qa.mjs

import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import assert from 'node:assert/strict';

const EDGE_PATHS = [
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
];
const BROWSER_BIN = EDGE_PATHS.find(p => fs.existsSync(p));
if (!BROWSER_BIN) { console.error('No local Chromium/Edge binary found'); process.exit(1); }

const PORT = 9229;
const REPO_ROOT = path.resolve(import.meta.dirname, '../../..');
const PROTO_URL = 'file:///' + path.join(REPO_ROOT, 'design/launcher-d/prototype/index.html').replace(/\\/g, '/');
const SHOTS_DIR = path.join(REPO_ROOT, 'design/launcher-d/screenshots');
const OUT_JSON = path.join(REPO_ROOT, 'specs/002-design/evidence/r3-browser-qa.json');
fs.mkdirSync(SHOTS_DIR, { recursive: true });

const sleep = ms => new Promise(r => setTimeout(r, ms));

class CdpClient {
  constructor(wsUrl) {
    this.ws = new WebSocket(wsUrl);
    this.id = 0;
    this.pending = new Map();
    this.ready = new Promise((res, rej) => {
      this.ws.addEventListener('open', res);
      this.ws.addEventListener('error', rej);
    });
    this.ws.addEventListener('message', ev => {
      const msg = JSON.parse(ev.data);
      if (msg.id && this.pending.has(msg.id)) {
        const { res, rej } = this.pending.get(msg.id);
        this.pending.delete(msg.id);
        if (msg.error) rej(new Error(msg.error.message)); else res(msg.result);
      }
    });
  }
  async send(method, params = {}) {
    await this.ready;
    const id = ++this.id;
    return new Promise((res, rej) => {
      this.pending.set(id, { res, rej });
      this.ws.send(JSON.stringify({ id, method, params }));
    });
  }
  async eval(expression) {
    const r = await this.send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true });
    if (r.exceptionDetails) throw new Error(r.exceptionDetails.text);
    return r.result.value;
  }
  close() { try { this.ws.close(); } catch {} }
}

const edge = spawn(BROWSER_BIN, [
  '--headless=new', '--disable-gpu', `--remote-debugging-port=${PORT}`,
  '--no-first-run', '--no-default-browser-check', 'about:blank'
], { stdio: 'ignore' });

const report = {
  command: 'node design/launcher-d/qa/run-browser-qa.mjs',
  nodeVersion: process.version,
  browser: null,
  tests: [],
  screenshots: []
};

function record(name, fn) {
  return fn().then(detail => {
    report.tests.push({ name, status: 'PASS', detail });
  }).catch(err => {
    report.tests.push({ name, status: 'FAIL', error: err.message });
    process.exitCode = 1;
  });
}

async function main() {
  let verInfo = null;
  for (let i = 0; i < 30; i++) {
    try {
      const r = await fetch(`http://127.0.0.1:${PORT}/json/version`);
      if (r.ok) { verInfo = await r.json(); break; }
    } catch {}
    await sleep(200);
  }
  if (!verInfo) throw new Error('CDP endpoint did not start');
  report.browser = verInfo.Browser;

  const list = await (await fetch(`http://127.0.0.1:${PORT}/json/list`)).json();
  const target = list.find(t => t.type === 'page');
  const cdp = new CdpClient(target.webSocketDebuggerUrl);
  await cdp.send('Page.enable');
  await cdp.send('Runtime.enable');
  await cdp.send('Emulation.setTouchEmulationEnabled', { enabled: true });

  async function openState(w, h, query, shotName) {
    await cdp.send('Emulation.setDeviceMetricsOverride', {
      width: w, height: h, deviceScaleFactor: 1, mobile: true
    });
    await cdp.send('Page.navigate', { url: PROTO_URL + query });
    await sleep(450);
    const metrics = await cdp.eval(`(() => {
      const root = document.documentElement;
      const vp = document.getElementById('viewport').getBoundingClientRect();
      const scr = document.querySelector('.screen.active');
      const nav = document.querySelector('.page-dots').getBoundingClientRect();
      const studio = document.getElementById('nav-studio').getBoundingClientRect();
      const cam = document.querySelector('[aria-label="Cámara"]')?.getBoundingClientRect() || null;
      const bodyFont = parseFloat(getComputedStyle(document.body).fontSize);
      const clockFont = parseFloat(getComputedStyle(document.querySelector('.clock-time')).fontSize);
      return {
        innerWidth: window.innerWidth, innerHeight: window.innerHeight,
        dpr: window.devicePixelRatio,
        rootClientW: root.clientWidth, rootScrollW: root.scrollWidth,
        scrScrollW: scr ? scr.scrollWidth : 0, scrClientW: scr ? scr.clientWidth : 0,
        vpRect: { w: Math.round(vp.width), h: Math.round(vp.height) },
        navRight: Math.round(nav.right), studioRight: Math.round(studio.right),
        camRight: cam ? Math.round(cam.right) : null,
        bodyFont, clockFont,
        deviceLabel: document.getElementById('sim-device-label').textContent
      };
    })()`);
    if (shotName) {
      const shot = await cdp.send('Page.captureScreenshot', { format: 'png' });
      const buf = Buffer.from(shot.data, 'base64');
      // Read PNG width/height from IHDR header (bytes 16..24)
      const pngW = buf.readUInt32BE(16);
      const pngH = buf.readUInt32BE(20);
      fs.writeFileSync(path.join(SHOTS_DIR, shotName), buf);
      report.screenshots.push({ file: shotName, cssW: w, cssH: h, dpr: 1, pngW, pngH, bytes: buf.length });
      return { metrics, pngW, pngH };
    }
    return { metrics };
  }

  // 1. Viewport, no-overflow, reachability & screenshot tests
  let baseFont100 = 16;
  await record('home_360x800_100_no_clip', async () => {
    const { metrics, pngW, pngH } = await openState(360, 800, '?embed=1&vp=g20&font=100&screen=home', 'home-360x800-100.png');
    baseFont100 = metrics.clockFont;
    assert.equal(metrics.innerWidth, 360);
    assert.equal(metrics.innerHeight, 800);
    assert.equal(pngW, 360); assert.equal(pngH, 800);
    assert.ok(metrics.rootScrollW <= metrics.rootClientW + 1, `root overflow ${metrics.rootScrollW}>${metrics.rootClientW}`);
    assert.ok(metrics.studioRight <= 360, `Studio clipped at ${metrics.studioRight}`);
    assert.ok(metrics.camRight <= 360, `Camera clipped at ${metrics.camRight}`);
    assert.ok(metrics.deviceLabel.includes('360×800'), `label=${metrics.deviceLabel}`);
    return metrics;
  });

  await record('home_360x800_200_font_scale_and_no_horiz_overflow', async () => {
    const { metrics, pngW, pngH } = await openState(360, 800, '?embed=1&vp=g20&font=200&screen=home', 'home-360x800-200.png');
    assert.equal(pngW, 360); assert.equal(pngH, 800);
    assert.ok(metrics.clockFont / baseFont100 >= 1.9, `expected ~2x font, got ${metrics.clockFont}/${baseFont100}`);
    assert.ok(metrics.rootScrollW <= metrics.rootClientW + 1, `200% overflow ${metrics.rootScrollW}>${metrics.rootClientW}`);
    assert.ok(metrics.studioRight <= 360, `Studio clipped at 200%: ${metrics.studioRight}`);
    return metrics;
  });

  await record('home_412x915_100_no_clip', async () => {
    const { metrics, pngW, pngH } = await openState(412, 915, '?embed=1&vp=g35&font=100&screen=home', 'home-412x915-100.png');
    assert.equal(metrics.innerWidth, 412); assert.equal(metrics.innerHeight, 915);
    assert.equal(pngW, 412); assert.equal(pngH, 915);
    assert.ok(metrics.rootScrollW <= metrics.rootClientW + 1);
    assert.ok(metrics.studioRight <= 412);
    assert.ok(metrics.camRight <= 412);
    assert.ok(metrics.deviceLabel.includes('412×915'), `label=${metrics.deviceLabel}`);
    return metrics;
  });

  await record('home_412x915_200_no_horiz_overflow', async () => {
    const { metrics, pngW, pngH } = await openState(412, 915, '?embed=1&vp=g35&font=200&screen=home', 'home-412x915-200.png');
    assert.equal(pngW, 412); assert.equal(pngH, 915);
    assert.ok(metrics.rootScrollW <= metrics.rootClientW + 1);
    return metrics;
  });

  // 2. Additional required screens (including widget edit / tall state)
  for (const [name, q, file] of [
    ['drawer_360x800_no_clip', '?embed=1&vp=g20&font=100&screen=drawer', 'drawer-360x800.png'],
    ['control_360x800_no_clip', '?embed=1&vp=g20&font=100&screen=control', 'control-360x800.png'],
    ['studio_360x800_no_clip', '?embed=1&vp=g20&font=100&screen=studio', 'studio-360x800.png'],
    ['onboarding_360x800', '?embed=1&vp=g20&font=100&screen=onboarding', 'onboarding-360x800.png'],
    ['vault_recovery_360x800', '?embed=1&vp=g20&font=100&screen=vault', 'vault-360x800.png'],
    ['feed_error_360x800', '?embed=1&vp=g20&font=100&screen=feed-error', 'feed-error-360x800.png']
  ]) {
    await record(name, async () => {
      const { metrics, pngW, pngH } = await openState(360, 800, q, file);
      assert.equal(pngW, 360); assert.equal(pngH, 800);
      assert.ok(metrics.rootScrollW <= metrics.rootClientW + 1, `overflow ${metrics.rootScrollW}>${metrics.rootClientW}`);
      return { pngW, pngH, rootScrollW: metrics.rootScrollW, rootClientW: metrics.rootClientW };
    });
  }

  await record('widget_edit_resize_360x800', async () => {
    await openState(360, 800, '?embed=1&vp=g20&font=100&screen=home', null);
    await cdp.eval(`cycleWidget(); resizeWidget();`);
    await sleep(250);
    const isTall = await cdp.eval(`document.getElementById('w-stack').classList.contains('tall')`);
    assert.equal(isTall, true);
    const shot = await cdp.send('Page.captureScreenshot', { format: 'png' });
    const buf = Buffer.from(shot.data, 'base64');
    fs.writeFileSync(path.join(SHOTS_DIR, 'widget-edit-360x800.png'), buf);
    report.screenshots.push({ file: 'widget-edit-360x800.png', cssW: 360, cssH: 800, dpr: 1, pngW: buf.readUInt32BE(16), pngH: buf.readUInt32BE(20), bytes: buf.length });
    return { isTall };
  });

  // 3. Runtime Spatial Gestures (CDP Touch Events): Feed <-> Home <-> Control & Up -> Drawer
  async function swipe(x1, y1, x2, y2) {
    await cdp.send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x: x1, y: y1 }] });
    await sleep(40);
    await cdp.send('Input.dispatchTouchEvent', { type: 'touchMove', touchPoints: [{ x: Math.round((x1+x2)/2), y: Math.round((y1+y2)/2) }] });
    await sleep(40);
    await cdp.send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
    await sleep(120);
    return await cdp.eval(`({ screen: currentScreen, activeNav: document.querySelector('.nav-ctl.active')?.id })`);
  }

  await record('runtime_touch_gestures_spatial_paging', async () => {
    await openState(360, 800, '?embed=1&vp=g20&font=100&screen=home', null);
    const s1 = await swipe(80, 520, 280, 520); // Home -> right -> Feed
    assert.equal(s1.screen, 'feed'); assert.equal(s1.activeNav, 'nav-feed');
    const s2 = await swipe(280, 520, 80, 520); // Feed -> left -> Home (never skips to Control)
    assert.equal(s2.screen, 'home'); assert.equal(s2.activeNav, 'nav-home');
    const s3 = await swipe(280, 520, 80, 520); // Home -> left -> Control
    assert.equal(s3.screen, 'control'); assert.equal(s3.activeNav, 'nav-control');
    const s4 = await swipe(80, 520, 280, 520); // Control -> right -> Home
    assert.equal(s4.screen, 'home'); assert.equal(s4.activeNav, 'nav-home');
    const s5 = await swipe(180, 580, 180, 420); // Home -> up -> Drawer
    assert.equal(s5.screen, 'drawer'); assert.equal(s5.activeNav, 'nav-drawer');
    return { s1, s2, s3, s4, s5 };
  });

  // 4. Keyboard focus & Reduced Motion
  await record('runtime_keyboard_focus_and_reduced_motion', async () => {
    await openState(360, 800, '?embed=1&vp=g20&font=100&screen=home', null);
    await cdp.send('Input.dispatchKeyEvent', { type: 'keyDown', key: 'Tab', code: 'Tab', windowsVirtualKeyCode: 9 });
    await cdp.send('Input.dispatchKeyEvent', { type: 'keyUp', key: 'Tab', code: 'Tab', windowsVirtualKeyCode: 9 });
    const focused = await cdp.eval(`document.activeElement?.tagName`);
    await cdp.eval(`toggleMotion()`);
    const dur = await cdp.eval(`getComputedStyle(document.documentElement).getPropertyValue('--dur').trim()`);
    assert.ok(focused && focused !== 'BODY', `expected focusable element, got ${focused}`);
    assert.equal(dur, '0ms');
    return { focused, reducedMotionDur: dur };
  });

  cdp.close();
  report.summary = {
    total: report.tests.length,
    passed: report.tests.filter(t => t.status === 'PASS').length,
    failed: report.tests.filter(t => t.status === 'FAIL').length
  };
  fs.writeFileSync(OUT_JSON, JSON.stringify(report, null, 2));
  console.log(JSON.stringify(report.summary));
  if (report.summary.failed > 0) {
    console.error(JSON.stringify(report.tests.filter(t => t.status === 'FAIL'), null, 2));
    process.exitCode = 1;
  }
}

try {
  await main();
} finally {
  try { edge.kill(); } catch {}
}
