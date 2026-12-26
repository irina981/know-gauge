// Renders the Markdown demo documents to PDF with a headless Chromium browser (Edge or Chrome).
//
// Usage:  node demo-content/build-pdfs.mjs [--set <folder>] [--file <name.md>] [--out <dir>]
//                                          [--browser "<path to msedge/chrome>"]
//
// Every *.md file in a sub-folder of demo-content/ is converted. The front matter `pdf` field is the output
// file name; PDFs are written to knowgauge-service-rest-api/src/main/resources/devdocs/.
// Only a small Markdown subset is supported: headings, paragraphs, lists, tables, blockquotes, bold, italics,
// `inline code` and fenced code blocks (a block marked "output" is shown as the output of the example before it).

import { execFileSync } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, statSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const repoRoot = resolve(here, '..');

function option(name) {
	const idx = process.argv.indexOf(name);
	return idx > -1 ? process.argv[idx + 1] : undefined;
}

const outDir = option('--out') ? resolve(option('--out'))
	: join(repoRoot, 'knowgauge-service-rest-api', 'src', 'main', 'resources', 'devdocs');

const browserCandidates = [
	process.env.KG_PDF_BROWSER,
	'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
	'C:/Program Files/Google/Chrome/Application/chrome.exe',
	'/usr/bin/chromium',
	'/usr/bin/google-chrome',
	'/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
].filter(Boolean);

function findBrowser() {
	if (option('--browser')) return option('--browser');
	const found = browserCandidates.find((p) => existsSync(p));
	if (!found) throw new Error('No Chromium-based browser found. Pass --browser <path> or set KG_PDF_BROWSER.');
	return found;
}

function escapeHtml(s) {
	return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

/** Inline markup. Text in backticks is code: no other markup applies inside it, but it can be part of bold text. */
function inline(s) {
	const codes = [];
	const text = s.replace(/`([^`]+)`/g, (_, code) => `\u0000${codes.push(code) - 1}\u0000`);
	return emphasis(text).replace(/\u0000(\d+)\u0000/g, (_, n) => {
		// a short flag such as -XX:+UseZGC stays on one line; the browser would break it after the hyphen
		const flag = /^-\S{1,45}$/.test(codes[n]);
		return `<code${flag ? ' class="flag"' : ''}>${escapeHtml(codes[n])}</code>`;
	});
}

function emphasis(s) {
	return escapeHtml(s)
		.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
		.replace(/(^|[^*])\*(?!\s)(.+?)\*/g, '$1<em>$2</em>');
}

function parseFrontMatter(text) {
	const meta = {};
	if (!text.startsWith('---')) return { meta, body: text };
	const end = text.indexOf('\n---', 3);
	for (const line of text.slice(3, end).split('\n')) {
		const m = line.match(/^(\w+):\s*(.*)$/);
		if (m) meta[m[1]] = m[2].trim();
	}
	return { meta, body: text.slice(end + 4) };
}

function markdownToHtml(md) {
	const lines = md.replace(/\r\n/g, '\n').split('\n');
	const out = [];
	let i = 0;
	while (i < lines.length) {
		const line = lines[i];
		if (!line.trim()) { i++; continue; }

		if (line.startsWith('```')) {
			const code = [];
			i++;
			while (i < lines.length && !lines[i].startsWith('```')) { code.push(lines[i]); i++; }
			i++;
			const isOutput = line.slice(3).trim() === 'output';
			out.push(`${isOutput ? '<p class="output">Output:</p>' : ''}<pre>${escapeHtml(code.join('\n'))}</pre>`);
			continue;
		}

		const h = line.match(/^(#{1,3})\s+(.*)$/);
		if (h) { out.push(`<h${h[1].length}>${inline(h[2])}</h${h[1].length}>`); i++; continue; }

		if (/^\s*[-*]\s+/.test(line) || /^\s*\d+\.\s+/.test(line)) {
			const ordered = /^\s*\d+\.\s+/.test(line);
			const items = [];
			while (i < lines.length && (ordered ? /^\s*\d+\.\s+/ : /^\s*[-*]\s+/).test(lines[i])) {
				let item = lines[i].replace(/^\s*([-*]|\d+\.)\s+/, '');
				i++;
				while (i < lines.length && /^\s{2,}\S/.test(lines[i]) && !/^\s*([-*]|\d+\.)\s+/.test(lines[i])) {
					item += ' ' + lines[i].trim();
					i++;
				}
				items.push(`<li>${inline(item)}</li>`);
			}
			const tag = ordered ? 'ol' : 'ul';
			out.push(`<${tag}>${items.join('')}</${tag}>`);
			continue;
		}

		if (line.startsWith('|')) {
			const rows = [];
			while (i < lines.length && lines[i].startsWith('|')) { rows.push(lines[i]); i++; }
			const cells = (r) => r.trim().replace(/^\||\|$/g, '').split('|').map((c) => c.trim());
			const head = cells(rows[0]);
			const body = rows.slice(2).map(cells);
			out.push('<table><thead><tr>' + head.map((c) => `<th>${inline(c)}</th>`).join('') + '</tr></thead><tbody>' +
				body.map((r) => '<tr>' + r.map((c) => `<td>${inline(c)}</td>`).join('') + '</tr>').join('') +
				'</tbody></table>');
			continue;
		}

		if (line.startsWith('>')) {
			const parts = [];
			while (i < lines.length && lines[i].startsWith('>')) { parts.push(lines[i].replace(/^>\s?/, '')); i++; }
			out.push(`<blockquote>${inline(parts.join(' '))}</blockquote>`);
			continue;
		}

		const para = [];
		while (i < lines.length && lines[i].trim() && !/^(#|>|\||```|\s*[-*]\s|\s*\d+\.\s)/.test(lines[i])) {
			para.push(lines[i].trim());
			i++;
		}
		out.push(`<p>${inline(para.join(' '))}</p>`);
	}
	return out.join('\n');
}

const css = readFileSync(join(here, 'style.css'), 'utf8');

// Header labels per document language (front matter `lang`, default en).
const LABELS = {
	en: ['Document ID', 'Version', 'Effective date', 'Owner', 'Applies to'],
	sr: ['Oznaka', 'Verzija', 'Datum', 'Autor', 'Namenjeno'],
};

const CORVANE_DISCLAIMER = `Fictional sample document created for the KnowGauge demo. Corvane Systems is not a real
company, and this document is not legal or HR advice.`;

// Front matter: `brand` (default Corvane Systems), `lang` (en or sr) and `disclaimer` override the defaults, so
// documents that are not about the fictional company can say so.
function page(meta, bodyHtml) {
	const lang = meta.lang || 'en';
	const labels = LABELS[lang] || LABELS.en;
	const rows = [meta.docid, meta.version, meta.effective, meta.owner, meta.appliesTo]
		.map((v, i) => [labels[i], v])
		.filter(([, v]) => v);
	return `<!doctype html><html lang="${lang}"><head><meta charset="utf-8"><title>${escapeHtml(meta.title)}</title>
<style>${css}</style></head><body>
<div class="brand">${escapeHtml(meta.brand || 'Corvane Systems')}</div>
${rows.length === 0 ? '' : `<table class="meta">${rows.map(([k, v]) => `<tr><th>${k}</th><td>${escapeHtml(v)}</td></tr>`).join('')}</table>`}
${bodyHtml}
<p class="disclaimer">${escapeHtml(meta.disclaimer || CORVANE_DISCLAIMER)}</p>
</body></html>`;
}

const browser = findBrowser();
mkdirSync(outDir, { recursive: true });
const workDir = mkdtempSync(join(tmpdir(), 'kg-demo-pdfs-'));

/** Waits until the file exists and its size stops changing, or the timeout passes. */
function waitForFile(path, timeoutMs) {
	const sleep = (ms) => Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, ms);
	let lastSize = -1;
	for (const end = Date.now() + timeoutMs; Date.now() < end; sleep(250)) {
		if (!existsSync(path)) continue;
		const size = statSync(path).size;
		if (size > 0 && size === lastSize) return;
		lastSize = size;
	}
}

// --set <folder> builds only that folder, and --file <name.md> only that file, so the other PDFs stay byte-for-byte
// unchanged.
const onlySet = option('--set');
const onlyFile = option('--file');
const sets = readdirSync(here).filter(
	(d) => statSync(join(here, d)).isDirectory() && (!onlySet || d === onlySet),
);
if (onlySet && sets.length === 0) throw new Error(`No folder named '${onlySet}' in demo-content/.`);
let count = 0;
for (const set of sets) {
	for (const file of readdirSync(join(here, set)).filter((f) => f.endsWith('.md')
		&& (!onlyFile || f === onlyFile)).sort()) {
		const { meta, body } = parseFrontMatter(readFileSync(join(here, set, file), 'utf8'));
		if (!meta.pdf) { console.warn(`skip ${set}/${file}: no 'pdf' in front matter`); continue; }
		const htmlPath = join(workDir, file.replace(/\.md$/, '.html'));
		writeFileSync(htmlPath, page(meta, markdownToHtml(body)), 'utf8');
		const pdfPath = join(outDir, meta.pdf);
		rmSync(pdfPath, { force: true });
		// The browser command can return before the PDF is on disk, so wait for it. A fresh profile per file and up to
		// 3 tries cover runs where headless Edge exits without writing anything.
		for (let attempt = 1; attempt <= 3 && !existsSync(pdfPath); attempt++) {
			execFileSync(browser, ['--headless=new', '--disable-gpu', '--no-pdf-header-footer',
				`--user-data-dir=${join(workDir, `profile-${count}-${attempt}`)}`, `--print-to-pdf=${pdfPath}`,
				pathToFileURL(htmlPath).href], { stdio: 'ignore' });
			waitForFile(pdfPath, 20_000);
		}
		if (!existsSync(pdfPath)) throw new Error(`The browser did not write ${meta.pdf}`);
		console.log(`${set}/${file} -> ${meta.pdf}`);
		count++;
	}
}
try {
	rmSync(workDir, { recursive: true, force: true });
} catch {
	// a browser process may still hold its profile; the system cleans its temp folder
}
console.log(`Rendered ${count} PDF(s) into ${outDir}`);
