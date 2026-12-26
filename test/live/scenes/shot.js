// Pictures of the live backgrounds without starting the game:
//   node shot.js <scene> <out.jpg> [w=960] [h=540] [t=12,30] [palette=Classic|Gold|Purple|Ocean] [view=right,up,closer,roll]
// One picture per time in t, side by side. scene = file name without .fsh
const {chromium} = require('playwright');
const http = require('http'), fs = require('fs'), path = require('path');

const ASSETS = path.join(__dirname, '../../../addons/resources-2.2.7/assets/caesar');
const [scene, out, ...more] = process.argv.slice(2);
const values = {scene, w: 960, h: 540, t: '12', view: '0,0,0,0', ...Object.fromEntries(more.map(m => m.split('=')))};

function serve(request, response) {
  const name = decodeURIComponent(request.url.split('?')[0]);
  const file = name.startsWith('/assets/') ? path.join(ASSETS, name.slice(8)) : path.join(__dirname, name);
  if (!(file.startsWith(ASSETS) || file.startsWith(__dirname)) || !fs.existsSync(file)) {
    response.writeHead(404).end();
    return;
  }
  response.writeHead(200, {'content-type': file.endsWith('.html') ? 'text/html' : 'text/plain'});
  fs.createReadStream(file).pipe(response);
}

(async () => {
  const server = http.createServer(serve).listen(0, '127.0.0.1');
  const browser = await chromium.launch({args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader']});
  const page = await browser.newPage({viewport: {width: values.w * values.t.split(',').length, height: +values.h}});
  page.on('console', m => console.log(m.text()));
  await page.goto(`http://127.0.0.1:${server.address().port}/scene.html?${new URLSearchParams(values)}`);
  await page.waitForFunction('window.done === true');
  await page.screenshot({path: out, type: 'jpeg', quality: 90});
  await browser.close();
  server.close();
})();
