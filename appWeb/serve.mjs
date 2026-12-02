import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const args = process.argv.slice(2);

if (['-h', '--help', 'help'].includes(args[0])) {
	console.log('Usage: node serve.mjs [help|local|network]');
	process.exit();
}

const root = path.join(path.dirname(fileURLToPath(import.meta.url)), 'dist');
const PORT = 3000;
const HOSTNAME = {
	local: '127.0.0.1',
	network: '0.0.0.0',
}[args[0] ?? 'local'];

const mime = {
  '.html': 'text/html',
  '.js': 'application/javascript',
  '.mjs': 'application/javascript',
  '.css': 'text/css',
  '.wasm': 'application/wasm',
  '.json': 'application/json',
  '.png': 'image/png',
  '.svg': 'image/svg+xml',
};

http.createServer((req, res) => {
  let urlPath = req.url.split('?')[0];

	if (urlPath === '/') urlPath = '/index.html';

  const abs = path.resolve(root, '.' + urlPath);
  if (!abs.startsWith(root + path.sep) && abs !== root) {
    res.writeHead(404);
    res.end('NotFound');
    return;
  }
  const ext = path.extname(abs);
  fs.readFile(abs, (err, data) => {
    if (err) {
      res.writeHead(404);
      res.end('Not found');
      return;
    }
    res.writeHead(200, { 'Content-Type': mime[ext] ?? 'application/octet-stream' });
    res.end(data);
  });
}).listen(PORT, HOSTNAME, () => {
  console.log(`Serving at http://${HOSTNAME}:${PORT}`);
});
