# Como editar a estrutura de uma música

A estrutura mostra, enquanto a música toca, **em que seção você está** (Intro, Verso, Refrão…), **em que frase** e **a contagem de 1 a 8**. Ela pode vir de três lugares:

1. **Catálogo do BeatTrack no GitHub**: se alguém já fez a estrutura dessa música e ela foi revisada, o app baixa sozinho ao abrir a música (precisa de internet e de título + artista iguais aos do catálogo).
2. **Análise automática**: o botão **Analisar estrutura** ouve a música inteira no aparelho e monta uma estrutura.
3. **Você**: no **lápis** do cartão Estrutura, para corrigir o que veio errado ou escrever do zero.

As três ficam no mesmo formato (o do site [emusicality](https://emusicality.co.uk)), então tudo o que foi detectado pode ser corrigido no formulário.

---

## 1. Abrir o formulário

Toque no **lápis** do cartão Estrutura. Se a música já tem estrutura, o formulário abre preenchido com ela.

Toque e segure qualquer botão de ícone para ver o que ele faz.

## 2. Música

| Campo | O que pôr |
|---|---|
| **Título** | nome da música, igual ao do arquivo (é com ele + artista que o catálogo encontra a música) |
| **Artista** | quem canta/toca |
| **Gênero** | Bachata, Salsa, Kizomba, Rock… Aparece no cartão: **Estrutura · Bachata** |

## 3. Tempo

| Campo | O que pôr |
|---|---|
| **BPM** | batidas por minuto da música original (30 a 300). Use o BPM detectado como ponto de partida |
| **1º tempo (s)** | segundo em que cai o **primeiro "1"** da música. Toque a música, pause no primeiro 1 e toque em **Agora** |
| **Atraso extra (s)** | ajuste fino somado ao 1º tempo; deixe **0** se não precisar |

> Dica: se a contagem estiver sempre adiantada ou atrasada, mexa no **1º tempo**. Se ela "escorregar" aos poucos ao longo da música, o **BPM** está errado.

## 4. Seções

Cada seção é um bloco: **Nome**, **Ritmo** (opcional) e **Frases**. A ordem dos blocos é a ordem da música. Use **↑** para subir uma seção, a **lixeira** para remover e **Adicionar seção** para criar outra.

### Nome
Livre. O app reconhece estes nomes para escolher a cor (em português ou inglês):

| Cor | Nomes |
|---|---|
| 🔵 Intro | Intro |
| 🟡 Verso | Verso, Verse |
| 🟠 Pré-refrão | Pré-refrão, Pre Chorus |
| 🩷 Refrão | Refrão, Chorus, Coro, Montuno |
| 🟣 Ponte | Ponte, Bridge, Mambo, Interlude, Breakdown (e qualquer outro nome) |
| ⚪ Final | Final, Outro, Ending, Coda |

### Ritmo (opcional)
O "jeito" de dançar aquela parte. Bachata: **Derecho**, **Majao**, **Breakdown**, **Acapella**, **Dembow**… Salsa: **Salsa**, **Coro-Pregón**, **Piano Montuno**… Aparece ao lado da frase: `Frase 2 de 4 · Majao`.

### Frases
Uma frase normal tem **4 compassos de 8 tempos** (32 tempos). Escreva as frases da seção separadas por vírgula:

| Você escreve | Significa |
|---|---|
| `4` | uma frase de 4 compassos de 8 tempos |
| `4, 4` | duas frases normais |
| `2` | uma frase curta, de 2 compassos |
| `[8, 8, 8, 8, 4]` | uma frase com um compasso por número; o `4` é **meio compasso**: depois dele o "1" muda de lugar (comum em pontes de bachata) |
| `["Majao", 8, "Derecho", 8]` | compassos de 8 que **trocam o ritmo**: Majao, depois Derecho |
| `[{"beats": 4, "offset": 4}, 8, 8, 8]` | começa no meio: o primeiro compasso conta **5 a 8** (anacruse) |
| `[8, 1]` | um compasso e uma **batida final** sozinha |

Se uma frase estiver escrita errado, o campo fica vermelho ao salvar.

## 5. Botões do formulário

| Botão | O que faz |
|---|---|
| **Salvar estrutura** | grava no aparelho (com backup na sua conta Google) e passa a valer no cartão |
| **Preencher com a análise automática** | troca o formulário pelo que a análise detectou (precisa ter analisado antes) |
| **Enviar para o GitHub** | abre uma issue pública já preenchida para entrar no catálogo (veja abaixo) |
| **Apagar estrutura** | apaga a estrutura desta música do aparelho; o cartão volta ao botão Analisar |

## 6. Corrigir o "1" sem abrir o formulário

Com a música tocando, **toque na contagem (1 a 8) no momento em que ouvir o 1**. Daquele ponto em diante a contagem recomeça ali, e fica salvo. Se a estrutura tiver **Ritmos** marcados à mão, o app pede para ajustar pelo formulário (para não perder os ritmos).

## 7. Enviar para o catálogo e receber de volta

1. No formulário, toque em **Enviar para o GitHub**. Abre o navegador com uma issue já preenchida (é preciso ter conta no GitHub). Revise e envie.
2. Depois de revisada, a estrutura entra na pasta [`structures/`](../structures) do repositório.
3. A partir daí, **qualquer aparelho** com o BeatTrack que abrir essa música (mesmo título e artista) recebe a estrutura pronta, se ainda não tiver uma salva. O catálogo é consultado no máximo uma vez por dia.

> O **1º tempo** depende do arquivo de áudio: outra versão ou master da mesma música pode começar alguns décimos antes ou depois. Se a contagem vier deslocada, toque na contagem no 1 ou ajuste o 1º tempo.

## 8. Formato dos arquivos

Para quem quer editar direto no GitHub: [structures/README.md](../structures/README.md) e o formato completo em [EMUSICALITY_FORMATO.md](EMUSICALITY_FORMATO.md).
