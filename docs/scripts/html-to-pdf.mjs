// Prints an HTML file to an A4 PDF with the Playwright Chromium from e2e/ (no extra dependency).
//   node docs/scripts/html-to-pdf.mjs <input.html> <output.pdf>
import { createRequire } from 'node:module'
import { pathToFileURL } from 'node:url'
import path from 'node:path'

const [input, output] = process.argv.slice(2)
if (!input || !output) {
  console.error('usage: node html-to-pdf.mjs <input.html> <output.pdf>')
  process.exit(1)
}

const e2e = path.resolve(import.meta.dirname, '../../e2e/package.json')
const { chromium } = createRequire(e2e)('@playwright/test')

const browser = await chromium.launch()
try {
  const page = await browser.newPage()
  await page.goto(pathToFileURL(path.resolve(input)).href, { waitUntil: 'load' })
  await page.pdf({
    path: output,
    format: 'A4',
    margin: { top: '18mm', bottom: '18mm', left: '16mm', right: '16mm' },
    printBackground: true,
    displayHeaderFooter: true,
    headerTemplate: '<span></span>',
    footerTemplate:
      '<div style="font-size:8px;width:100%;text-align:center;color:#555">' +
      '<span class="pageNumber"></span> / <span class="totalPages"></span></div>',
  })
} finally {
  await browser.close()
}
