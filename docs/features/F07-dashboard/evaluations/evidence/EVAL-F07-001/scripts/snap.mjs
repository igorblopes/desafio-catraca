import * as L from './lib.mjs'; import fs from 'node:fs';
const A = await L.orgA(); const evs = (await A.call('GET', '/api/organizer/events')).body; const o = {};
for (const e of evs) o[e.id] = (await L.dash(A, e.id)).body;
fs.writeFileSync(process.argv[2], JSON.stringify(o, null, 1)); console.log(Object.keys(o).length, 'events');
