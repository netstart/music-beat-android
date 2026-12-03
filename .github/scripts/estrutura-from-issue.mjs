// Lê o corpo de uma issue do formulário estrutura.yml e grava structures/songs.json + structures/<id>/breakdown.json.
// Uso: ISSUE_BODY="..." node .github/scripts/estrutura-from-issue.mjs [--id | --anexo <arquivo>]   → imprime o id
// (com --id, só valida e não grava; com --anexo, grava só o arquivo anexo da issue).
// O id sai de título + artista, igual ao app (ManualStructure.slug): sem acento, minúsculo, só [a-z0-9].
// Assim a mesma música cai sempre no mesmo arquivo, e um novo envio edita o existente em vez de duplicar.
import fs from 'node:fs';
import path from 'node:path';

const body = process.env.ISSUE_BODY ?? '';
const block = (heading) => {
  const i = body.indexOf(`### ${heading}`);
  if (i < 0) throw new Error(`campo "${heading}" não encontrado`);
  const m = body.slice(i).match(/```(?:json)?\s*\n([\s\S]*?)\n```/);
  if (!m) throw new Error(`campo "${heading}" sem bloco JSON`);
  return JSON.parse(m[1]);
};
const slug = (s) => s.normalize('NFD').replace(/\p{M}+/gu, '').toLowerCase().replace(/[^a-z0-9]+/g, '');

const musica = block('Música (songs.json)');
const breakdown = block('breakdown.json');
const keys = Object.keys(musica);
if (keys.length !== 1) throw new Error('songs.json deve ter exatamente uma música');
const song = musica[keys[0]];
for (const k of ['title', 'artist', 'bpm']) if (song[k] === undefined || song[k] === '') throw new Error(`songs.json sem "${k}"`);
if (!(song.bpm > 0)) throw new Error('bpm inválido');
const id = slug(`${song.title} ${song.artist}`);
if (!/^[a-z0-9-]+$/.test(id)) throw new Error('id inválido');
if (!Array.isArray(breakdown.sections) || breakdown.sections.length === 0) throw new Error('breakdown.json sem sections');
for (const s of breakdown.sections) {
  if (typeof s.title !== 'string' || !s.title) throw new Error('seção sem title');
  if (s.phrases === undefined) throw new Error(`seção "${s.title}" sem phrases`);
}
if (process.argv.includes('--id')) {
  console.log(id);
  process.exit(0);
}
// --anexo <arquivo>: grava a estrutura enviada num JSON único (anexo da issue) e não toca em structures/.
const anexo = process.argv.indexOf('--anexo');
if (anexo >= 0) {
  fs.writeFileSync(process.argv[anexo + 1], JSON.stringify({ songs: { [id]: song }, breakdown }, null, 2) + '\n');
  console.log(id);
  process.exit(0);
}

const root = 'structures';
const catalogPath = path.join(root, 'songs.json');
const catalog = fs.existsSync(catalogPath) ? JSON.parse(fs.readFileSync(catalogPath, 'utf8')) : {};
// Atualização mantém a data em que a música entrou no catálogo.
const dateAdded = catalog[id]?.dateAdded ?? song.dateAdded ?? new Date().toISOString().slice(0, 10) + 'T00:00:00Z';
catalog[id] = { title: song.title, artist: song.artist, genre: song.genre ?? '', bpm: song.bpm, dateAdded };
const sorted = Object.fromEntries(Object.keys(catalog).sort().map((k) => [k, catalog[k]]));
fs.mkdirSync(path.join(root, id), { recursive: true });
fs.writeFileSync(catalogPath, JSON.stringify(sorted, null, 2) + '\n');
fs.writeFileSync(path.join(root, id, 'breakdown.json'), JSON.stringify(breakdown, null, 2) + '\n');
console.log(id);
