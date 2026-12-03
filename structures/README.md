# Catálogo de estruturas

Estruturas de músicas feitas à mão no BeatTrack (**Estrutura manual**), no mesmo formato do emusicality
(ver [docs/EMUSICALITY_FORMATO.md](../docs/EMUSICALITY_FORMATO.md)):

- `songs.json` — catálogo: `id → { title, artist, genre, bpm, dateAdded }`
- `<id>/breakdown.json` — `trim`, `lag`, `beatsPerMeasure`, `tracks` e `sections` (frases)

`trim` é o segundo do primeiro "1" no arquivo de áudio usado; outra versão/master da música pode precisar de outro valor.

**Uso no app:** ao abrir uma música sem estrutura salva, o BeatTrack baixa este `songs.json` (no máximo 1×/dia) e,
se o id `título + artista` estiver aqui, o `breakdown.json` dela. Manual de edição: [docs/MANUAL_ESTRUTURA.md](../docs/MANUAL_ESTRUTURA.md).

**Como contribuir:** no app, *Estrutura manual → Enviar para o GitHub*. Isso abre uma issue pública já preenchida
(formulário `.github/ISSUE_TEMPLATE/estrutura.yml`). Ao abrir, o workflow anexa a estrutura enviada como arquivo
(`estrutura-<id>-issue<N>.json` no release [`estruturas`](https://github.com/netstart/music-beat-android/releases/tag/estruturas))
e comenta o link na issue, para baixar depois. Depois de revisada, o rótulo `estrutura-aprovada` faz o
workflow `estrutura.yml` abrir um pull request com os arquivos aqui.

**Uma estrutura por música:** o id (título + artista, sem acento nem caixa) é a chave. Se a música já está aqui,
aprovar um novo envio **atualiza** o arquivo existente; se já há pull request aberto dela (branch `estrutura/<id>`),
ele é atualizado e a issue nova é fechada como duplicada; envio idêntico ao catálogo só fecha a issue.
