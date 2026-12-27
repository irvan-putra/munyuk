#!/usr/bin/env node
// Measures what the site's own script executes in a real browser.
//
//     node tools/coverage.mjs
//
// Serves site/ over http (the page fetches its pet manifest, which file://
// refuses), loads it in headless Chrome, plays both loops through the page's
// own buttons, and prints the ranges V8 executed in the site's scripts. Exits
// non-zero when a check fails, so a run that breaks the page is red.
//
// Needs Node 22 or newer (the CDP client is the global WebSocket) and a
// Chrome/Chromium binary (CHROME_PATH overrides the search).

import { readFile } from 'node:fs/promises';
import { writeFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { createRequire } from 'node:module';
import { dirname, extname, join, normalize } from 'node:path';
import { fileURLToPath } from 'node:url';

const require = createRequire(import.meta.url);
const { collect, mergeEntries } = require('./v8-coverage.cjs');

const SITE = join(dirname(fileURLToPath(import.meta.url)), '..', 'site');
const TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.png': 'image/png',
};

const server = createServer(async (request, response) => {
  const asked = new URL(request.url, 'http://x');
  const path = normalize(decodeURIComponent(asked.pathname));
  const file = join(SITE, path === '/' ? 'index.html' : path);
  // A deploy that shipped something wrong: the flag picks which file is not there, so the page's
  // own sentences for a missing manifest and a missing atlas can be read rather than guessed at.
  const broken = asked.searchParams.get('broken');
  if (broken === 'manifest' && path.endsWith('pet.json')) {
    response.writeHead(404);
    response.end('not found');
    return;
  }
  if (broken === 'atlas' && path.endsWith('spritesheet.png')) {
    response.writeHead(404);
    response.end('not found');
    return;
  }
  if (broken === 'shape' && path.endsWith('pet.json')) {
    response.writeHead(200, { 'content-type': 'application/json' });
    response.end(JSON.stringify({ spritesheetPath: 'other.png', displayName: 'Munyuk', description: 'x' }));
    return;
  }
  try {
    const body = await readFile(file);
    response.writeHead(200, { 'content-type': TYPES[extname(file)] || 'application/octet-stream' });
    response.end(body);
  } catch {
    response.writeHead(404);
    response.end('not found');
  }
});
await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
const base = `http://127.0.0.1:${server.address().port}/`;

const checks = [];
function check(name, ok, detail) {
  checks.push({ name, ok, detail });
}

async function evaluate(cdp, sessionId, expression) {
  const result = await cdp.send(
    'Runtime.evaluate',
    { expression, returnByValue: true, awaitPromise: true },
    sessionId
  );
  if (result.exceptionDetails) {
    throw new Error(result.exceptionDetails.exception?.description || result.exceptionDetails.text);
  }
  return result.result.value;
}

let result;
try {
  result = await collect({
    url: base,
    settleMs: 300,
    setup: async ({ cdp, sessionId, sleep }) => {
      // The pet manifest and the atlas arrive over the network, so wait for the
      // status line rather than for a fixed sleep.
      let status = '';
      for (let i = 0; i < 100; i += 1) {
        status = await evaluate(cdp, sessionId, 'document.getElementById("status").textContent');
        if (status && !status.startsWith('loading')) break;
        await sleep(100);
      }
      check(
        'the page reports the package it loaded',
        status === 'Munyuk · 9 rows · A small monkey that sits on your screen.',
        status
      );
      const canvas = await evaluate(
        cdp,
        sessionId,
        'JSON.stringify([document.getElementById("pet").width, document.getElementById("pet").height])'
      );
      check('the canvas has the atlas frame size', canvas === '[192,208]', canvas);

      const walk = await evaluate(
        cdp,
        sessionId,
        '(function () { document.getElementById("walk").click(); return [document.getElementById("walk").getAttribute("aria-pressed"), document.getElementById("idle").getAttribute("aria-pressed")].join("/"); })()'
      );
      check('walk is pressed and idle is not', walk === 'true/false', walk);

      const idle = await evaluate(
        cdp,
        sessionId,
        '(function () { document.getElementById("idle").click(); return [document.getElementById("walk").getAttribute("aria-pressed"), document.getElementById("idle").getAttribute("aria-pressed")].join("/"); })()'
      );
      check('idle is pressed again and walk is not', idle === 'false/true', idle);

      // A frame of the loop must have been drawn: the atlas is loaded and the
      // animation ran under requestAnimationFrame.
      const drawn = await evaluate(
        cdp,
        sessionId,
        '(function () { var c = document.getElementById("pet"); var d = c.getContext("2d").getImageData(0, 0, c.width, c.height).data; for (var i = 3; i < d.length; i += 4) { if (d[i] !== 0) return true; } return false; })()'
      );
      check('a frame of the pet is drawn', drawn === true, String(drawn));
    },
  });
} finally {
  server.close();
}

// The same page, handed deploys that are missing a file. Each has a sentence the page puts on
// screen, and each is a state a person meets when a deploy went wrong rather than a line nobody wrote.
const brokenScripts = [];
for (const [flag, expected] of [
  ['manifest', 'pet.json answered 404'],
  ['atlas', 'the atlas did not load'],
  ['shape', 'unexpected spritesheetPath other.png'],
]) {
  const brokenServer = createServer(async (request, response) => {
    const asked = new URL(request.url, 'http://x');
    const path = normalize(decodeURIComponent(asked.pathname));
    const file = join(SITE, path === '/' ? 'index.html' : path);
    if (flag === 'manifest' && path.endsWith('pet.json')) {
      response.writeHead(404);
      response.end('not found');
      return;
    }
    if (flag === 'atlas' && path.endsWith('spritesheet.png')) {
      response.writeHead(404);
      response.end('not found');
      return;
    }
    if (flag === 'shape' && path.endsWith('pet.json')) {
      response.writeHead(200, { 'content-type': 'application/json' });
      response.end(JSON.stringify({ spritesheetPath: 'other.png', displayName: 'Munyuk', description: 'x' }));
      return;
    }
    try {
      const body = await readFile(file);
      response.writeHead(200, { 'content-type': TYPES[extname(file)] || 'application/octet-stream' });
      response.end(body);
    } catch {
      response.writeHead(404);
      response.end('not found');
    }
  });
  await new Promise((resolve) => brokenServer.listen(0, '127.0.0.1', resolve));
  const brokenBase = `http://127.0.0.1:${brokenServer.address().port}/`;
  try {
    const broken = await collect({
      url: brokenBase,
      settleMs: 300,
      setup: async ({ cdp, sessionId, sleep }) => {
        let status = '';
        for (let i = 0; i < 60; i += 1) {
          status = await evaluate(cdp, sessionId, 'document.getElementById("status").textContent');
          if (status && !status.startsWith('loading')) break;
          await sleep(100);
        }
        check(`a deploy with a broken ${flag} says so`, status === expected, status);
        return status;
      },
    });
    brokenScripts.push(...broken.scripts);
  } finally {
    brokenServer.close();
  }
}

for (const { name, ok, detail } of checks) {
  console.log(`${ok ? 'PASS' : 'FAIL'} ${name}${ok ? '' : ' :: got ' + detail}`);
}

writeFileSync('/tmp/munyuk-raw.json', JSON.stringify(result.scripts, null, 1));
const totals = new Map();
// Each pass serves on its own port, so the same script has a different URL in each: the path is
// what identifies it, and merging by the full URL would count every pass as a separate file.
const sameScript = (entry) => ({ ...entry, url: new URL(entry.url).pathname });
for (const entry of mergeEntries([...result.scripts, ...brokenScripts].map(sameScript))) {
  if (!entry.url) continue;
  let covered = 0;
  let total = 0;
  for (const fn of entry.functions) {
    for (const range of fn.ranges) {
      total += 1;
      if (range.count > 0) covered += 1;
    }
  }
  const previous = totals.get(entry.url) || { covered: 0, total: 0 };
  totals.set(entry.url, { covered: previous.covered + covered, total: previous.total + total });
}
const files = [...totals.entries()]
  .map(([url, counts]) => ({ url, ...counts }))
  .sort((a, b) => a.url.localeCompare(b.url));
const covered = files.reduce((n, f) => n + f.covered, 0);
const total = files.reduce((n, f) => n + f.total, 0);
console.log(`browser coverage (munyuk): ${files.length} scripts, ranges ${covered}/${total}`);
for (const f of files) console.log(`  ${f.url} ${f.covered}/${f.total}`);
// Written as well as printed: the gate reads a report, and a run that writes none is a failure
// there rather than a figure nobody kept.
writeFileSync(
  'coverage-browser.json',
  JSON.stringify({ files: files.map((f) => ({ ...f, file: f.url })) }, null, 1)
);
for (const error of result.consoleErrors) console.error(`page error: ${error}`);

process.exit(checks.every((c) => c.ok) ? 0 : 1);
