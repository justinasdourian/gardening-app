// Renders svg/*.svg to the PNGs. Needs Node with Playwright. finish.py then sets each PNG's color mode.
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');
const files = [
  ['icon-light', 1024, 1, 'icon-light'], ['icon-dark', 1024, 1, 'icon-dark'], ['icon-tinted', 1024, 1, 'icon-tinted'],
  ['LaunchMark', 160, 1, 'LaunchMark'], ['LaunchMark', 160, 2, 'LaunchMark@2x'], ['LaunchMark', 160, 3, 'LaunchMark@3x'],
];
(async () => {
  const browser = await chromium.launch();
  for (const [svg, size, scale, out] of files) {
    const page = await browser.newPage({ viewport: { width: size, height: size }, deviceScaleFactor: scale });
    const source = fs.readFileSync(path.join(__dirname, 'svg', `${svg}.svg`), 'utf8');
    await page.setContent(`<style>body{margin:0}svg{display:block}</style>${source}`);
    await page.screenshot({ path: path.join(__dirname, `${out}.png`), omitBackground: true });
    await page.close();
  }
  await browser.close();
})();
