// Merge the passes' browser-coverage reports into one figure.
//
// Each pass drives the same page in its own Chrome and covers the ranges that pass touches.
// Reports that keep only counts cannot be unioned - the most they allow is a maximum - so each
// report keeps every range, and this merges them by path.
//
//   node tools/merge-coverage.cjs coverage-browser-a.json ...
//
// The question is not which range keys appear in which report. V8 draws a block's boundaries
// differently depending on what ran around it: the same throw is reported on its own in one pass
// and folded into the branch that holds it in another, and a block that ran is left out of a
// report's skipped list entirely. Comparing keys across passes therefore reports gaps that the
// browser did execute - the first shape of this file did exactly that, and named the page's 404
// sentence as a gap while a pass had run it.
//
// What is exact is a pass's skipped list: V8 reports every block it did not execute, with count 0.
// So a byte is covered when some pass did not skip it, and a gap is a span every pass skipped. That
// is the intersection below, and it is the whole rule.
'use strict';

const fs = require('node:fs');
const path = require('node:path');

// The spans one report skipped, sorted and merged.
function skippedSpans(entry) {
  const spans = [];
  for (const range of entry.ranges) {
    if (range.count <= 0) spans.push([range.startOffset, range.endOffset]);
  }
  spans.sort((a, b) => a[0] - b[0] || a[1] - b[1]);
  const merged = [];
  for (const [start, end] of spans) {
    const last = merged[merged.length - 1];
    if (last && start <= last[1]) last[1] = Math.max(last[1], end);
    else merged.push([start, end]);
  }
  return merged;
}

function intersect(a, b) {
  const out = [];
  let i = 0;
  let j = 0;
  while (i < a.length && j < b.length) {
    const start = Math.max(a[i][0], b[j][0]);
    const end = Math.min(a[i][1], b[j][1]);
    if (start < end) out.push([start, end]);
    if (a[i][1] < b[j][1]) i += 1;
    else j += 1;
  }
  return out;
}

function mergeFile(entries) {
  if (entries.length === 0) throw new Error('a file with no reports cannot be merged');
  for (const entry of entries) {
    if (!Array.isArray(entry.ranges)) {
      throw new Error(
        `the report for ${entry.file || entry.url} keeps counts only; a merge needs the ranges`
      );
    }
  }
  let uncovered = skippedSpans(entries[0]);
  for (const entry of entries.slice(1)) uncovered = intersect(uncovered, skippedSpans(entry));

  // What each report measured, for the reader: the union of the ranges any pass executed. It is
  // not the figure the gate reads - the gaps are - but a number that moves with the page is worth
  // printing beside them.
  const keys = new Map();
  for (const entry of entries) {
    for (const range of entry.ranges) {
      const key = range.startOffset + '-' + range.endOffset;
      keys.set(key, Math.max(keys.get(key) || 0, range.count));
    }
  }
  let covered = 0;
  for (const count of keys.values()) if (count > 0) covered += 1;

  return {
    file: entries[0].file || entries[0].url,
    covered,
    total: keys.size,
    gaps: uncovered.map(([startOffset, endOffset]) => ({ startOffset, endOffset })),
    ranges: [...keys.entries()].map(([key, count]) => {
      const [startOffset, endOffset] = key.split('-').map(Number);
      return { startOffset, endOffset, count };
    }),
  };
}

function mergeReports(reports) {
  const byPath = new Map();
  for (const report of reports) {
    for (const entry of report.files || []) {
      const raw = entry.file || entry.url;
      if (!raw) throw new Error('a report entry names no file');
      const pathname = raw.startsWith('http') ? new URL(raw).pathname : raw;
      const list = byPath.get(pathname) || [];
      list.push({ ...entry, file: pathname });
      byPath.set(pathname, list);
    }
  }
  const files = [];
  for (const [, entries] of byPath) files.push(mergeFile(entries));
  return { files: files.sort((a, b) => a.file.localeCompare(b.file)) };
}

function totalsOf(files) {
  return files.reduce(
    (acc, f) => ({ covered: acc.covered + f.covered, total: acc.total + f.total }),
    { covered: 0, total: 0 }
  );
}

function main(argv) {
  if (argv.length === 0) {
    console.error('merge-coverage: no reports named, so nothing was merged');
    return 1;
  }
  const reports = argv.map((file) => JSON.parse(fs.readFileSync(file, 'utf8')));
  const merged = mergeReports(reports);
  const own = totalsOf(merged.files);
  const out = process.env.COVERAGE_OUT || path.join(__dirname, '..', 'coverage-browser-merged.json');
  fs.writeFileSync(out, JSON.stringify(merged, null, 1));
  console.log(`merged ${argv.length} reports: ${own.covered}/${own.total} ranges`);
  for (const f of merged.files) {
    console.log(`  ${f.file} ${f.covered}/${f.total}, ${f.gaps.length} gap(s)`);
    for (const gap of f.gaps) console.log(`    gap at ${gap.startOffset}-${gap.endOffset}`);
  }
  return 0;
}

if (require.main === module) {
  process.exit(main(process.argv.slice(2)));
}

module.exports = { mergeReports, mergeFile, skippedSpans, totalsOf };
