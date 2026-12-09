# Voice licenses — NTM Reader International

Checked on **2026-12-08**. Source of truth for the in-app catalog `app/src/main/assets/voices/catalog.json`.

- Piper voices: `rhasspy/piper-voices` on Hugging Face, pinned to commit
  **`7e394cbe8861b97c4b4bccbae60f2ce57dcd916f`** (repo lastModified 2026-12-07). Every included and excluded
  Piper voice below was judged from its `MODEL_CARD` at that commit (and, where the card says "See URL" or names
  an upstream repo, from that upstream page).
- Coqui / Kokoro / espeak-ng-data: GitHub release `k2-fsa/sherpa-onnx` tag **`tts-models`**.
- Model sha256: Piper `.onnx` = Hugging Face LFS oid (sha256); Piper `.onnx.json` = hashed locally;
  Kokoro = GitHub asset digest; Coqui CV archives and `espeak-ng-data.tar.bz2` (no GitHub digest) = downloaded and hashed locally.
  No file in the catalog lacks a sha256.

## Licence policy applied

Allowed: CC0, public domain (incl. Unlicense), CC-BY-4.0, CC-BY-SA-4.0, MIT, Apache-2.0, BSD-2/3-Clause.
Rejected: anything NC / ND / research-only / "non-commercial", unknown or missing licence, and licences outside the
list (CC-BY 3.0 variants, AGPL, RAIL, custom institutional licences).

**Base checkpoints count.** When a card says a voice was fine-tuned from another Piper voice, the base voice's
dataset licence was also applied:

| Base checkpoint | Base dataset licence | Verdict |
|---|---|---|
| `nl_BE-rdh-medium` ("rdh base") | CC0 1.0 | OK |
| `en_US-hifi_tts_92-medium` (Hi-Fi TTS reader 92, NVIDIA) | CC BY 4.0 | OK — the effective licence of a CC0 voice fine-tuned from it becomes **CC-BY-4.0** (attribution) |
| `en_US-lessac-*` | Blizzard 2013 Lessac data, card cites `https://www.cstr.ed.ac.uk/projects/blizzard/2013/lessac_blizzard2013/license.html` (non-commercial research licence) | **Excluded**, together with every voice fine-tuned from it |
| `en_US-ryan-*` (RyanSpeech) | card: "CC BY-NC-SA 4.0" | **Excluded**, together with every voice fine-tuned from it ("Finetuned from U.S. English Ryan voice") |
| `ru_RU-irina-medium` | card: "License: Unknown" (RHVoice), itself from lessac | **Excluded** with its descendants |
| `hi_IN-rohan-medium` | IIT Madras IndicTTS licence PDF (not an allowed licence; PDF unreachable on check date) | **Excluded** with its descendants (Urdu Fasih, Aegis) |

The `license` field in the catalog is the **effective, most restrictive** licence of (dataset, base checkpoint, model).
Piper's own code is MIT; Kokoro-82M is Apache-2.0; Coqui NeonGecko CV models are BSD-3-Clause (Coqui `.models.json`:
`"license": "bsd-3-clause"`, author `@NeonGeckoCom`) trained on Mozilla Common Voice (CC0). espeak-ng is GPL-3.0-or-later.

### Attribution obligations (shown in the app's licences screen)

All CC-BY-4.0 / CC-BY-SA-4.0 voices require attribution — use the catalog's `attribution` string. CC-BY-SA-4.0 voices
(`en_GB-northern_english_male-medium`, `fr_FR-upmc-medium`, `bn_BD-google-medium`) are share-alike: the model
weights must stay under CC BY-SA if redistributed/modified; using them to synthesise speech in a paid app is allowed.
`bn_BD-google-medium` also uses CMU Indic data under the CMU permissive licence (any use, keep copyright notice,
mark modifications) — judged compatible but noted here.

### Technical caveat (not licence related)

35 included Piper voices are **Piper 1.5 models** (`piper_version` 1.5.0, cards say "Requires Piper 1.5 or higher").
Their config has `vowel_clusters` and multi-character phoneme ids (`aɪ`, `aʊ`, `eɪ`, …). sherpa-onnx 1.12.23 reads
only single-codepoint tokens (and the app filters multi-codepoint ones out of `tokens.txt`), so diphthongs are fed as
separate phonemes. The Bulgarian `dimitar` voice already shipped in the app is such a model; every other 1.5 voice
should get a listening test, or the tokenizer should merge clusters before synthesis.
Voices whose `phoneme_type` is not espeak (`text`, `pinyin`, `lithuanian`) were left out because the app's
sherpa-onnx path only feeds espeak phonemes.

## Included voices (by language)

### English (`en`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | kokoro | Heart (US) (`kokoro-v1_0-af_heart`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice af_heart; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 2 | piper | Cori (UK) (`piper-en_GB-cori-high`) | high | CC0-1.0 | Cori Samuel / LibriVox recordings (public domain); model by Bryce Beattie; Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/en/en_GB/cori/high |
| 3 | piper | LJ (US) (`piper-en_US-ljspeech-high`) | high | CC0-1.0 | LJ Speech dataset (public domain); model by Bryce Beattie; Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/en/en_US/ljspeech/high |
| 4 | kokoro | Michael (US) (`kokoro-v1_0-am_michael`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice am_michael; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 5 | piper | Norman (US) (`piper-en_US-norman-medium`) | medium | CC0-1.0 | LibriVox recordings (public domain); model by Bryce Beattie; Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/en/en_US/norman/medium |
| 6 | piper | Northern English Male (UK) (`piper-en_GB-northern_english_male-medium`) | medium | CC-BY-SA-4.0 | Google crowdsourced UK/Ireland English, OpenSLR 83 (CC BY-SA 4.0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/en/en_GB/northern_english_male/medium |
| 7 | piper | Kristin (US) (`piper-en_US-kristin-medium`) | medium | CC0-1.0 | LibriVox recordings (public domain); model by Bryce Beattie; Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/en/en_US/kristin/medium |
| 8 | piper | John (US) (`piper-en_US-john-medium`) | medium | CC0-1.0 | LibriVox recordings (public domain); model by Bryce Beattie (fine-tuned from his public-domain Kristin voice); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/en/en_US/john/medium |

### Chinese (Mandarin) (`zh`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | kokoro | 晓晓 Xiaoxiao (`kokoro-v1_0-zf_xiaoxiao`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice zf_xiaoxiao; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 2 | kokoro | 云希 Yunxi (`kokoro-v1_0-zm_yunxi`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice zm_yunxi; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 3 | kokoro | 晓伊 Xiaoyi (`kokoro-v1_0-zf_xiaoyi`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice zf_xiaoyi; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 4 | kokoro | 云健 Yunjian (`kokoro-v1_0-zm_yunjian`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice zm_yunjian; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |

### Hindi (`hi`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | kokoro | Alpha (`kokoro-v1_0-hf_alpha`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice hf_alpha; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 2 | kokoro | Omega (`kokoro-v1_0-hm_omega`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice hm_omega; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 3 | kokoro | Beta (`kokoro-v1_0-hf_beta`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice hf_beta; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 4 | kokoro | Psi (`kokoro-v1_0-hm_psi`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice hm_psi; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |

### Spanish (`es`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Davefx (`piper-es_ES-davefx-medium`) | medium | CC0-1.0 | Davefx dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/es/es_ES/davefx/medium |
| 2 | piper | Ald (MX) (`piper-es_MX-ald-medium`) | medium | Unlicense | Ald Mexican Spanish speech dataset by rmcpantoja (Unlicense / public domain); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/es/es_MX/ald/medium |
| 3 | kokoro | Dora (`kokoro-v1_0-ef_dora`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice ef_dora; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 4 | kokoro | Alex (`kokoro-v1_0-em_alex`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice em_alex; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 5 | piper | Carlfm (`piper-es_ES-carlfm-x_low`) | x_low | CC0-1.0 | carlfm01 my-speech-datasets (public domain); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/es/es_ES/carlfm/x_low |

### Arabic (`ar`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | ClArTTS (`piper-ar_JO-clartts-medium`) | medium | CC-BY-4.0 | ClArTTS Classical Arabic audiobook corpus (CC BY 4.0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/ar/ar_JO/clartts/medium |

### French (`fr`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Siwis (`piper-fr_FR-siwis-medium`) | medium | CC-BY-4.0 | SIWIS French Speech Synthesis Database, Univ. of Edinburgh (CC BY 4.0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/fr/fr_FR/siwis/medium |
| 2 | piper | UPMC Jessica (`piper-fr_FR-upmc-medium`) | medium | CC-BY-SA-4.0 | UPMC Jessica/Pierre (MaryTTS, CC BY-SA 4.0); 2 speakers, 0 = jessica, 1 = pierre; Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0); multi-speaker model (2 speakers), speaker 0 used | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/fr/fr_FR/upmc/medium |
| 3 | piper | MLS (multi-speaker) (`piper-fr_FR-mls-medium`) | medium | CC-BY-4.0 | Multilingual LibriSpeech, OpenSLR 94 (CC BY 4.0); 125 speakers; Piper voice from rhasspy/piper-voices (Piper: MIT); multi-speaker model (125 speakers), speaker 0 used | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/fr/fr_FR/mls/medium |
| 4 | kokoro | Siwis (Kokoro) (`kokoro-v1_0-ff_siwis`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice ff_siwis; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |

### Bengali (`bn`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Google Bangla (multi-speaker) (`piper-bn_BD-google-medium`) | medium | CC-BY-SA-4.0 | Google crowdsourced Bangla, OpenSLR 37 (CC BY-SA 4.0) + CMU Indic (CMU permissive licence); 16 speakers; Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0); multi-speaker model (16 speakers), speaker 0 used | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/bn/bn_BD/google/medium |

### Portuguese (`pt`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Cadu (BR) (`piper-pt_BR-cadu-medium`) | medium | CC0-1.0 | Cadu dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/pt/pt_BR/cadu/medium |
| 2 | piper | Tugão (PT) (`piper-pt_PT-tugao-medium`) | medium | CC-BY-4.0 | Tugão dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/pt/pt_PT/tug%C3%A3o/medium |
| 3 | piper | Faber (BR) (`piper-pt_BR-faber-medium`) | medium | CC-BY-4.0 | Faber dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/pt/pt_BR/faber/medium |
| 4 | piper | Jeff (BR) (`piper-pt_BR-jeff-medium`) | medium | CC0-1.0 | Jeff dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/pt/pt_BR/jeff/medium |
| 5 | kokoro | Dora (BR) (`kokoro-v1_0-pf_dora`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice pf_dora; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 6 | coqui | Common Voice (pt) (`coqui-pt-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/pt/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-pt-cv.tar.bz2 |

### Indonesian (`id`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | espeak | eSpeak NG (id) (`espeak-id`) | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |

### Urdu (`ur`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | espeak | eSpeak NG (ur) (`espeak-ur`) | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |

### Bulgarian (`bg`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | bgmtts | Глас БГ — жена (`bgmtts-woman`) | bundled | MIT | Глас БГ (BRAIN++) — monydochev/bgmtts, MIT | bundled in APK |
| 2 | bgmtts | Глас БГ — мъж (`bgmtts-man`) | bundled | MIT | Глас БГ (BRAIN++) — monydochev/bgmtts, MIT | bundled in APK |
| 3 | piper | Димитър (`piper-bg_BG-dimitar-medium`) | medium | CC0-1.0 | Dimitar dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/bg/bg_BG/dimitar/medium |
| 4 | coqui | Common Voice (bg) (`coqui-bg-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/bg/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-bg-cv.tar.bz2 |

### Greek (`el`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Rapunzelina (`piper-el_GR-rapunzelina-medium`) | medium | CC0-1.0 | CSS10 Greek single-speaker dataset (Kaggle, CC0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/el/el_GR/rapunzelina/medium |

### Danish (`da`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | coqui | Common Voice (da) (`coqui-da-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/da/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-da-cv.tar.bz2 |

### Estonian (`et`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Albert (news) (`piper-et_EE-news-medium`) | medium | CC-BY-4.0 | Speech corpus of Estonian news sentences, University of Tartu (CC BY, META-SHARE unrestricted use); 4 speakers, 0 = Albert; Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0); multi-speaker model (4 speakers), speaker 0 used | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/et/et_EE/news/medium |
| 2 | coqui | Common Voice (et) (`coqui-et-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/et/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-et-cv.tar.bz2 |

### Irish (`ga`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | coqui | Common Voice (ga) (`coqui-ga-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/ga/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-ga-cv.tar.bz2 |

### Italian (`it`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Serena (`piper-it_IT-serena-high`) | high | CC-BY-4.0 | serena-synthetic-it-27h by committa (CC BY 4.0; synthetic, generated with Qwen3-TTS, Apache-2.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/it/it_IT/serena/high |
| 2 | piper | Paola (`piper-it_IT-paola-medium`) | medium | CC-BY-4.0 | Paola dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/it/it_IT/paola/medium |
| 3 | piper | Serena (medium) (`piper-it_IT-serena-medium`) | medium | CC-BY-4.0 | serena-synthetic-it-27h by committa (CC BY 4.0; synthetic, generated with Qwen3-TTS, Apache-2.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/it/it_IT/serena/medium |
| 4 | kokoro | Nicola (`kokoro-v1_0-im_nicola`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice im_nicola; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |
| 5 | kokoro | Sara (`kokoro-v1_0-if_sara`) | high | Apache-2.0 | Kokoro-82M v1.0 by hexgrad (Apache-2.0), voice if_sara; packaged as kokoro-multi-lang-v1_0 by k2-fsa/sherpa-onnx (Apache-2.0) | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/kokoro-multi-lang-v1_0.tar.bz2 |

### Latvian (`lv`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Aivars (`piper-lv_LV-aivars-medium`) | medium | CC0-1.0 | Aivars by RaivisDejus (CC0; audiobooks of Latvijas Neredzīgo bibliotēka used with permission); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/lv/lv_LV/aivars/medium |
| 2 | coqui | Common Voice (lv) (`coqui-lv-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/lv/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-lv-cv.tar.bz2 |

### Lithuanian (`lt`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | coqui | Common Voice (lt) (`coqui-lt-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/lt/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-lt-cv.tar.bz2 |

### Maltese (`mt`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | coqui | Common Voice (mt) (`coqui-mt-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/mt/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-mt-cv.tar.bz2 |

### German (`de`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Thorsten (`piper-de_DE-thorsten-medium`) | medium | CC0-1.0 | Thorsten Müller — Thorsten-Voice dataset (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/de/de_DE/thorsten/medium |
| 2 | piper | Kerstin (`piper-de_DE-kerstin-medium`) | medium | CC-BY-4.0 | Kerstin dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/de/de_DE/kerstin/medium |
| 3 | piper | MLS (multi-speaker) (`piper-de_DE-mls-medium`) | medium | CC-BY-4.0 | Multilingual LibriSpeech, OpenSLR 94 (CC BY 4.0); 236 speakers; Piper voice from rhasspy/piper-voices (Piper: MIT); multi-speaker model (236 speakers), speaker 0 used | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/de/de_DE/mls/medium |

### Dutch (`nl`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Pim (`piper-nl_NL-pim-medium`) | medium | CC0-1.0 | Pim dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/nl/nl_NL/pim/medium |
| 2 | piper | Nathalie (BE) (`piper-nl_BE-nathalie-medium`) | medium | CC-BY-4.0 | Nathalie dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/nl/nl_BE/nathalie/medium |
| 3 | piper | Ronnie (`piper-nl_NL-ronnie-medium`) | medium | CC0-1.0 | Ronnie dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/nl/nl_NL/ronnie/medium |
| 4 | piper | RDH (BE) (`piper-nl_BE-rdh-medium`) | medium | CC0-1.0 | r-dh dutch-vl-tts (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/nl/nl_BE/rdh/medium |
| 5 | piper | Alex (`piper-nl_NL-alex-medium`) | medium | CC0-1.0 | Alex dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/nl/nl_NL/alex/medium |
| 6 | piper | MLS (multi-speaker) (`piper-nl_NL-mls-medium`) | medium | CC-BY-4.0 | Multilingual LibriSpeech, OpenSLR 94 (CC BY 4.0); 52 speakers; Piper voice from rhasspy/piper-voices (Piper: MIT); multi-speaker model (52 speakers), speaker 0 used | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/nl/nl_NL/mls/medium |

### Polish (`pl`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Gosia (`piper-pl_PL-gosia-medium`) | medium | CC-BY-4.0 | Gosia dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/pl/pl_PL/gosia/medium |
| 2 | piper | Darkman (`piper-pl_PL-darkman-medium`) | medium | CC0-1.0 | Darkman dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/pl/pl_PL/darkman/medium |
| 3 | piper | MC Speech (`piper-pl_PL-mc_speech-medium`) | medium | CC0-1.0 | The MC Speech Dataset by czyzi0 (Kaggle, CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/pl/pl_PL/mc_speech/medium |

### Romanian (`ro`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Mihai (`piper-ro_RO-mihai-medium`) | medium | CC0-1.0 | Mihai dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/ro/ro_RO/mihai/medium |
| 2 | coqui | Common Voice (ro) (`coqui-ro-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/ro/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-ro-cv.tar.bz2 |

### Slovak (`sk`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Lili (`piper-sk_SK-lili-medium`) | medium | CC-BY-4.0 | Lili dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/sk/sk_SK/lili/medium |
| 2 | coqui | Common Voice (sk) (`coqui-sk-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/sk/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-sk-cv.tar.bz2 |

### Slovenian (`sl`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | coqui | Common Voice (sl) (`coqui-sl-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/sl/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-sl-cv.tar.bz2 |

### Hungarian (`hu`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Anna (`piper-hu_HU-anna-medium`) | medium | CC-BY-4.0 | Anna dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/hu/hu_HU/anna/medium |
| 2 | piper | Imre (`piper-hu_HU-imre-medium`) | medium | CC0-1.0 | Imre dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/hu/hu_HU/imre/medium |
| 3 | piper | Berta (`piper-hu_HU-berta-medium`) | medium | CC-BY-4.0 | Berta dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/hu/hu_HU/berta/medium |

### Finnish (`fi`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Harri (`piper-fi_FI-harri-medium`) | medium | CC0-1.0 | CSS10 Finnish single-speaker dataset (Kaggle, CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/fi/fi_FI/harri/medium |

### Croatian (`hr`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | coqui | Common Voice (hr) (`coqui-hr-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/hr/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-hr-cv.tar.bz2 |

### Czech (`cs`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Jirka (`piper-cs_CZ-jirka-medium`) | medium | CC-BY-4.0 | Jirka dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/cs/cs_CZ/jirka/medium |
| 2 | piper | Kasandra (`piper-cs_CZ-kasandra-medium`) | medium | CC-BY-4.0 | Own recordings by ondrazarici (Cassandra-Kasandra-piper-cz, CC BY 4.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/cs/cs_CZ/kasandra/medium |
| 3 | coqui | Common Voice (cs) (`coqui-cs-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/cs/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-cs-cv.tar.bz2 |

### Swedish (`sv`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | NST (`piper-sv_SE-nst-medium`) | medium | CC0-1.0 | NST Swedish TTS (Språkbanken sbr-17, CC0); trained by KBLab, National Library of Sweden; Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/sv/sv_SE/nst/medium |
| 2 | piper | Alma (`piper-sv_SE-alma-medium`) | medium | CC-BY-4.0 | NST Swedish TTS (Språkbanken); model weights by yeagersthlm (CC BY 4.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/sv/sv_SE/alma/medium |
| 3 | coqui | Common Voice (sv) (`coqui-sv-cv`) | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/sv/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-sv-cv.tar.bz2 |

### Albanian (`sq`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | espeak | eSpeak NG (sq) (`espeak-sq`) | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |

### Belarusian (`be`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | espeak | eSpeak NG (be) (`espeak-be`) | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |

### Bosnian (`bs`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | coqui | Common Voice (hr) (`coqui-hr-cv-for-bs`) — closest: `hr` | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/hr/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-hr-cv.tar.bz2 |
| 2 | espeak | eSpeak NG (bs) (`espeak-bs`) | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |

### Icelandic (`is`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Ugla (`piper-is_IS-ugla-medium`) | medium | CC-BY-4.0 | Talrómur corpus, Reykjavík University / CLARIN-IS (CC BY 4.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/is/is_IS/ugla/medium |
| 2 | piper | Búi (`piper-is_IS-bui-medium`) | medium | CC-BY-4.0 | Talrómur corpus, Reykjavík University / CLARIN-IS (CC BY 4.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/is/is_IS/bui/medium |
| 3 | piper | Salka (`piper-is_IS-salka-medium`) | medium | CC-BY-4.0 | Talrómur corpus, Reykjavík University / CLARIN-IS (CC BY 4.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/is/is_IS/salka/medium |
| 4 | piper | Steinn (`piper-is_IS-steinn-medium`) | medium | CC-BY-4.0 | Talrómur corpus, Reykjavík University / CLARIN-IS (CC BY 4.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/is/is_IS/steinn/medium |

### Catalan (`ca`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | espeak | eSpeak NG (ca) (`espeak-ca`) | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |

### Luxembourgish (`lb`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | espeak | eSpeak NG (lb) (`espeak-lb`) | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |

### Macedonian (`mk`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | espeak | eSpeak NG (mk) (`espeak-mk`) | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |

### Norwegian Bokmål (`nb`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Talesyntese (`piper-no_NO-talesyntese-medium`) | medium | CC0-1.0 | Språkbanken (National Library of Norway) NST/talesyntese corpus sbr-15 (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/no/no_NO/talesyntese/medium |
| 2 | piper | NVCC (multi-speaker) (`piper-no_NO-nvcc-medium`) | medium | CC0-1.0 | Språkbanken (National Library of Norway) sbr-75 (CC0); 10 speakers; Piper voice from rhasspy/piper-voices (Piper: MIT); multi-speaker model (10 speakers), speaker 0 used | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/no/no_NO/nvcc/medium |

### Russian (`ru`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Дмитрий (`piper-ru_RU-dmitri-medium`) | medium | CC-BY-4.0 | Dmitri dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/ru/ru_RU/dmitri/medium |
| 2 | piper | Денис (`piper-ru_RU-denis-medium`) | medium | CC0-1.0 | Denis dataset, OHF-Voice voice-datasets (CC0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint nl_BE-rdh-medium (CC0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/ru/ru_RU/denis/medium |

### Serbian (`sr`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | coqui | Common Voice (hr) (`coqui-hr-cv-for-sr`) — closest: `hr` | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/hr/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-hr-cv.tar.bz2 |
| 2 | espeak | eSpeak NG (sr) (`espeak-sr`) | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |

### Turkish (`tr`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | espeak | eSpeak NG (tr) (`espeak-tr`) | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |

### Ukrainian (`uk`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | piper | Тетяна (`piper-uk_UA-tetiana-high`) | high | Apache-2.0 | Ukrainian TTS datasets (egorsmkv, Apache 2.0); model by Roman Stasyshyn (Apache 2.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/uk/uk_UA/tetiana/high |
| 2 | piper | Микита (`piper-uk_UA-mykyta-high`) | high | Apache-2.0 | Ukrainian TTS datasets (egorsmkv, Apache 2.0); model by Roman Stasyshyn (Apache 2.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/uk/uk_UA/mykyta/high |
| 3 | piper | Олекса (`piper-uk_UA-oleksa-high`) | high | Apache-2.0 | Ukrainian TTS datasets (egorsmkv, Apache 2.0); model by Roman Stasyshyn (Apache 2.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/uk/uk_UA/oleksa/high |
| 4 | piper | Лада (`piper-uk_UA-lada-medium`) | medium | CC-BY-4.0 | opentts-lada (speech-uk, Apache 2.0); Piper voice from rhasspy/piper-voices (Piper: MIT); base checkpoint en_US-hifi_tts_92-medium (Hi-Fi TTS, NVIDIA, CC BY 4.0) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/uk/uk_UA/lada/medium |
| 5 | piper | Лада (x-low) (`piper-uk_UA-lada-x_low`) | x_low | Apache-2.0 | Lada, ukrainian-tts-datasets (egorsmkv, Apache 2.0); Piper voice from rhasspy/piper-voices (Piper: MIT) | https://huggingface.co/rhasspy/piper-voices/tree/7e394cbe8861b97c4b4bccbae60f2ce57dcd916f/uk/uk_UA/lada/x_low |

### Montenegrin (`cnr`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | coqui | Common Voice (hr) (`coqui-hr-cv-for-cnr`) — closest: `hr` | medium | BSD-3-Clause | Coqui TTS VITS model tts_models/hr/cv/vits by NeonGecko (BSD-3-Clause), trained on Mozilla Common Voice (CC0); packaged by k2-fsa/sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-coqui-hr-cv.tar.bz2 |
| 2 | espeak | eSpeak NG (sr) (`espeak-sr-for-cnr`) — closest: `sr` | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |

### Latin (`la`)

| Rank | Engine | Voice | Quality | License | Dataset / attribution | Source |
|---|---|---|---|---|---|---|
| 1 | espeak | eSpeak NG (la) (`espeak-la`) | robotic | GPL-3.0-or-later | eSpeak NG (GPL-3.0-or-later), https://github.com/espeak-ng/espeak-ng | espeak-ng (built in app) |


## Excluded Piper voices (licence or compatibility)

Only voices in the 36 Piper language families relevant to the app's 44 book languages are listed (152 voices
checked; 60 included, 77 excluded, 15 allowed-but-not-included). The quoted text is the card's licence line at commit
`7e394cbe8861b97c4b4bccbae60f2ce57dcd916f`.

| Piper voice | Card licence line (quoted) | Reason |
|---|---|---|
| `ar_JO-kareem-low` | License: See URL | No licence on card ('See URL') + lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `ar_JO-kareem-medium` | License: See URL | No licence on card ('See URL') + lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `ca_ES-upc_ona-medium` | License: CC BY-SA 3.0 ES | CC BY-SA 3.0 ES is not on the allowed list (only 4.0 versions allowed) |
| `ca_ES-upc_ona-x_low` | License: CC BY-SA 3.0 ES | CC BY-SA 3.0 ES is not on the allowed list |
| `ca_ES-upc_pau-x_low` | License: CC BY-SA 3.0 ES | CC BY-SA 3.0 ES is not on the allowed list |
| `cs_CZ-jirka-low` | License: CC0 | Fine-tuned from lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `da_DK-talesyntese-medium` | License: CC0 | Dataset CC0, but fine-tuned from lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `de_DE-eva_k-x_low` | License: See URL | No licence line ('See URL'); M-AILABS custom licence is not on the allowed list |
| `de_DE-karlsson-low` | License: See URL | M-AILABS custom licence ('See URL') + Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `de_DE-kerstin-low` | License: CC0 | Dataset CC0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `de_DE-pavoque-low` | License: http://creativecommons.org/licenses/by-nc-sa/4.0/ | Non-commercial (CC BY-NC-SA 4.0) + Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `de_DE-ramona-low` | License: See URL | No licence line ('See URL'); M-AILABS custom licence is not on the allowed list |
| `de_DE-thorsten-high` | License: CC0 | Dataset CC0, but fine-tuned from lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `de_DE-thorsten-low` | License: CC0 | Dataset CC0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `de_DE-thorsten_emotional-medium` | License: CC0 | Fine-tuned from an older German thorsten medium checkpoint whose lineage is not documented (current thorsten-medium is a 2026 retrain) — doubt, excluded |
| `el_GR-joy-medium` | License: CC BY-NC 4.0 | Non-commercial (CC BY-NC 4.0) |
| `el_GR-rapunzelina-low` | License: CC0 | Dataset CC0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `en_GB-alan-low` | License: All rights reserved ("Copyright 2022 Mycroft AI, All Rights Reserved" in the voice's LICENSE file). **Not licensed for commercial use.** | All rights reserved, not licensed for commercial use |
| `en_GB-alan-medium` | License: All rights reserved ("Copyright 2022 Mycroft AI, All Rights Reserved" in the voice's LICENSE file). **Not licensed for commercial use.** | All rights reserved, not licensed for commercial use |
| `en_GB-jenny_dioco-medium` | License: See URL | No licence line ('See URL'); Jenny dataset uses a custom licence not on the allowed list |
| `en_GB-semaine-medium` | License: http://creativecommons.org/licenses/by-nc-sa/4.0/ | Non-commercial (SEMAINE, CC BY-NC-SA 4.0) |
| `en_GB-southern_english_female-low` | License: CC-BY-SA 4.0 International | Dataset CC BY-SA 4.0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `en_US-amy-low` | License: See URL | No licence line ('See URL', mimic3-voices) + Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `en_US-amy-medium` | License: See URL | No licence line ('See URL', mimic3-voices) |
| `en_US-arctic-medium` | License: The seven original CMU ARCTIC speakers (awb, bdl, clb, jmk, ksp, rms, slt) are under the CMU license below, which permits any use, commercial or otherwise. The eleven additional speakers (aew, ahw, aup, axb, eey, fem, gka, ljm, lnh, rxr, slp) are distributed without a license statement. | 11 of 18 speakers 'distributed without a license statement' (card) — mixed/unknown, excluded |
| `en_US-danny-low` | License: See URL | No licence line ('See URL') + Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `en_US-hfc_female-medium` | License: https://creativecommons.org/licenses/by-nc-sa/4.0/deed.en | Non-commercial (Hi-Fi-CAPTAIN, CC BY-NC-SA 4.0) |
| `en_US-hfc_male-medium` | License: https://creativecommons.org/licenses/by-nc-sa/4.0/deed.en | Non-commercial (Hi-Fi-CAPTAIN, CC BY-NC-SA 4.0) |
| `en_US-kathleen-low` | License: CC0 | Dataset CC0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `en_US-kusal-medium` | License: See URL | No licence line ('See URL', mimic2) + lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `en_US-l2arctic-medium` | License: https://creativecommons.org/licenses/by-nc/4.0/ | Non-commercial (CC BY-NC 4.0) + lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `en_US-lessac-high` | License: https://www.cstr.ed.ac.uk/projects/blizzard/2013/lessac_blizzard2013/license.html | Blizzard 2013 Lessac licence (non-commercial research) |
| `en_US-lessac-low` | License: https://www.cstr.ed.ac.uk/projects/blizzard/2013/lessac_blizzard2013/license.html | Blizzard 2013 Lessac licence (non-commercial research) |
| `en_US-lessac-medium` | License: https://www.cstr.ed.ac.uk/projects/blizzard/2013/lessac_blizzard2013/license.html | Blizzard 2013 Lessac licence (non-commercial research) |
| `en_US-libritts_r-medium` | License: CC BY 4.0 | Dataset CC BY 4.0, but fine-tuned from lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `en_US-reza_ibrahim-medium` | License: CC0 | Dataset CC0, but fine-tuned from lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `en_US-ryan-high` | License: CC BY-NC-SA 4.0 | Non-commercial (RyanSpeech CC BY-NC-SA 4.0) |
| `en_US-ryan-low` | License: CC BY-NC-SA 4.0 | Non-commercial (RyanSpeech CC BY-NC-SA 4.0) |
| `en_US-ryan-medium` | License: CC BY-NC-SA 4.0 | Non-commercial (RyanSpeech CC BY-NC-SA 4.0) |
| `es_AR-daniela-high` | License: Attribution-ShareAlike 4.0 International | Dataset CC BY-SA 4.0, but fine-tuned from lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `es_ES-mls_10246-low` | License: CC BY 4.0 | Dataset CC BY 4.0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `es_ES-mls_9972-low` | License: CC BY 4.0 | Dataset CC BY 4.0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `es_ES-sharvard-medium` | License: http://creativecommons.org/licenses/by/3.0/ | CC BY 3.0 is not on the allowed list |
| `es_MX-ald-x_low` | (no licence line) | Card has no licence line (synthetic data from ald-medium) |
| `es_MX-claude-high` | License: apache-2.0 | Card names only a HF Space (apache-2.0) — training data and base checkpoint not identified; doubt, excluded |
| `fi_FI-harri-low` | License: CC0 | Dataset CC0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `fr_FR-gilles-low` | License: CC0 | Dataset CC0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `fr_FR-mls_1840-low` | License:  CC BY 4.0 | Dataset CC BY 4.0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `fr_FR-siwis-low` | License: CC-BY 4.0 | Dataset CC BY 4.0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `fr_FR-tom-medium` | License: AGPLv3 | AGPLv3 is not on the allowed list |
| `hi_IN-pratham-medium` | License: http://creativecommons.org/licenses/by-nc-sa/4.0/ | Non-commercial (CC BY-NC-SA 4.0) |
| `hi_IN-priyamvada-medium` | License: http://creativecommons.org/licenses/by-nc-sa/4.0/ | Non-commercial (CC BY-NC-SA 4.0) |
| `hi_IN-rohan-medium` | License:  https://www.iitm.ac.in/donlab/indictts/downloads/license.pdf | IIT Madras IndicTTS licence (custom PDF, not an allowed licence) |
| `id_ID-news_tts-medium` | License:  See URL | No licence line ('See URL' points to an unrelated Malayalam Kaggle notebook) + lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `it_IT-riccardo-x_low` | License: See URL | No licence line ('See URL'); M-AILABS custom licence is not on the allowed list |
| `lb_LU-marylux-medium` | License: http://creativecommons.org/licenses/by-nc-sa/4.0/ | Non-commercial (MaryLux, CC BY-NC-SA 4.0) + lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `lt_LT-ingute-medium` | machine-generated: the licence requires it, and the EU AI Act (Article 50,; License: NewGenLTU Open RAIL-D License 1.0 | NewGenLTU Open RAIL-D licence with mandatory use-based restrictions; also descends from reginute1 (irina→lessac); phoneme_type 'lithuanian' unsupported |
| `lt_LT-reginute1-medium` | License: CC-BY-4.0; named here on purpose (the licence credits the publishers, not the person) — | Dataset CC BY 4.0, but fine-tuned from ru_RU-irina-medium (licence Unknown) which is fine-tuned from lessac; phoneme_type 'lithuanian' unsupported |
| `nl_NL-mls_5809-low` | License:  CC BY 4.0 | Dataset CC BY 4.0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `nl_NL-mls_7432-low` | License: CC BY 4.0 | Dataset CC BY 4.0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `pl_PL-bass-high` | [Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0) | Model Apache 2.0, but 'Fine-tuned from en_US-lessac-high' — lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `pl_PL-mls_6892-low` | License:  CC BY 4.0 | Dataset CC BY 4.0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `pt_BR-edresson-low` | License: CC BY 4.0 | Dataset CC BY 4.0, but fine-tuned from Ryan base (RyanSpeech CC BY-NC-SA 4.0) |
| `ru_RU-irina-medium` | License: Unknown | Licence Unknown (RHVoice) |
| `ru_RU-ruslan-medium` | License: https://creativecommons.org/licenses/by-nc-sa/4.0/ | Non-commercial (RUSLAN, CC BY-NC-SA 4.0) + lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `sl_SI-artur-medium` | License: https://creativecommons.org/licenses/by/4.0/ | Card says CC BY 4.0 but the linked dataset (ppisljar/artur_studio_tts) declares cc-by-3.0; training lineage undocumented — conflict, excluded |
| `sq_AL-edon-medium` | License: CC0 | Dataset CC0, but fine-tuned from lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `sr_RS-serbski_institut-medium` | License: https://creativecommons.org/licenses/by-nc-sa/4.0/ | Non-commercial (CC BY-NC-SA 4.0) + lessac base (Blizzard 2013 Lessac licence, non-commercial research); also it is Lower/Upper Sorbian (dsb/hsb), not Serbian |
| `sv_SE-lisa-medium` | (no licence line) | Card has no licence line |
| `tr_TR-dfki-medium` | License: https://creativecommons.org/licenses/by-nc-sa/4.0/ | Non-commercial (DFKI, CC BY-NC-SA 4.0) + lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `uk_UA-ukrainian_tts-medium` | License: CC0 | Licence CC0 OK, but phoneme_type 'text' is not supported by the app's espeak/sherpa path |
| `ur_PK-aegis_female-medium` | license: mit | Model MIT, but fine-tuned from Fasih (Rohan/IndicTTS lineage) and upstream README states the data licence is not given |
| `ur_PK-fasih-medium` | license: mit | Model MIT, but base checkpoint is hi_IN-rohan-medium (IndicTTS licence, not allowed) |
| `zh_CN-chaowen-medium` | License:  CC0 | Licence CC0 OK (hifi base), but phoneme_type 'pinyin' is not supported by the app's espeak/sherpa path |
| `zh_CN-huayan-medium` | License: Unknown | Licence Unknown + lessac base (Blizzard 2013 Lessac licence, non-commercial research) |
| `zh_CN-huayan-x_low` | License: Unknown | Licence Unknown |
| `zh_CN-xiao_ya-medium` | License: Non-commercial use (see https://www.data-baker.com/data/index/TNtts/) | Non-commercial (DataBaker BZNSYP) |

### Allowed licence, but not in the catalog (kept out only to respect the per-language cap)

These can be added later without further licence work (remember: those fine-tuned from `hifi_tts_92` are effectively CC-BY-4.0).

| Piper voice | Card licence line (quoted) | Note |
|---|---|---|
| `en_GB-alba-medium` | License: https://creativecommons.org/licenses/by/4.0/ | Allowed licence — not included only to keep the per-language list short (cap) |
| `en_GB-aru-medium` | License: https://creativecommons.org/licenses/by/4.0/ | Allowed licence — not included only to keep the per-language list short (cap) |
| `en_GB-cori-medium` | License: CC BY 4.0 (Hi-Fi Multi-Speaker English TTS Dataset, NVIDIA Corporation) | Allowed licence — not included only to keep the per-language list short (cap) |
| `en_GB-vctk-medium` | License: https://creativecommons.org/licenses/by/4.0/ | Allowed licence — not included only to keep the per-language list short (cap) |
| `en_US-bryce-medium` | License: public domain | Allowed licence — not included only to keep the per-language list short (cap) |
| `en_US-hifi_tts_92-medium` | License: CC BY 4.0 (Hi-Fi Multi-Speaker English TTS Dataset, NVIDIA Corporation) | Allowed licence — not included only to keep the per-language list short (cap) |
| `en_US-joe-medium` | License: CC0 | Allowed licence — not included only to keep the per-language list short (cap) |
| `en_US-kathleen-medium` | License: CC0 | Allowed licence — not included only to keep the per-language list short (cap) |
| `en_US-libritts-high` | License: CC BY 4.0 | Allowed licence — not included only to keep the per-language list short (cap) |
| `en_US-ljspeech-medium` | License: public domain | Allowed licence — not included only to keep the per-language list short (cap) |
| `en_US-mike-medium` | License: CC0 | Allowed licence — not included only to keep the per-language list short (cap) |
| `en_US-sam-medium` | License: https://www.apache.org/licenses/LICENSE-2.0.txt | Allowed licence — not included only to keep the per-language list short (cap) |
| `nl_BE-flemishguy-medium` | License: CC0 | Allowed licence — not included only to keep the per-language list short (cap) |
| `nl_BE-nathalie-x_low` | License:  CC0 | Allowed licence — not included only to keep the per-language list short (cap) |
| `nl_BE-rdh-x_low` | License:  CC0 1.0 Universal | Allowed licence — not included only to keep the per-language list short (cap) |

## Other engines / sources

| Source | Decision | Reason |
|---|---|---|
| Coqui CV VITS (`vits-coqui-<lang>-cv`, NeonGecko) | **Included**: bg, cs, da, et, ga, hr, lt, lv, mt, pt, ro, sk, sl, sv | BSD-3-Clause model, Common Voice CC0 data. Archives in `tts-models` have no GitHub digest; each (~67 MB) was downloaded and hashed. Sample rate 22050 (from `config.json` of the bg archive; all NeonGecko CV VITS share the config). `speaker_ids.json` names one speaker; gender recorded as unknown. |
| Coqui CV for el, fi | Not available | Coqui has `el/cv/vits`, but no `vits-coqui-el-cv` archive exists in the sherpa-onnx `tts-models` release; fi is only `css10` there. |
| Coqui `css10` / `mai_female` / `bn custom` archives | Not used | Not requested; dataset licences (CSS10, M-AILABS, mobassir94 Bangla data) were not verified. |
| Kokoro-82M v1.0 (`kokoro-multi-lang-v1_0.tar.bz2`, 349,886,476 B) | **Included** for en, es, fr, hi, it, pt-BR, zh | Apache-2.0 (hexgrad). Speaker ids from the sherpa-onnx docs (0–53, e.g. `af_heart` = 3). Smaller `kokoro-int8-multi-lang-v1_0.tar.bz2` (132,353,410 B, sha256 `72c347230107ef8a31098ec4d468a605244beef5f1ed00db97efa13518800653`) is an alternative. Japanese voices not used. |
| Glas BG `bgmtts` | **Included** (bundled) for bg | MIT, © 2026 Mony Dochev (`app/src/main/assets/bgmtts/LICENSE`). |
| eSpeak NG | Fallback for be, mk, la (required) and for ca, id, lb, sq, tr, ur, sr/bs/cnr where no allowed neural voice exists | GPL-3.0-or-later; robotic quality. |
| Meta MMS-TTS | Excluded | CC-BY-NC 4.0. |
| ABAIR (Irish) | Excluded | Not openly licensed for commercial use. |
| Microsoft Edge voices | Excluded | Online service, proprietary terms. |

## Languages without an allowed neural voice

- **Native eSpeak only:** Belarusian (`be`), Macedonian (`mk`), Latin (`la`), Catalan (`ca` — all Piper voices are CC BY-SA 3.0 ES),
  Indonesian (`id` — only voice is lessac-based with no licence), Albanian (`sq` — lessac-based), Turkish (`tr` — NC + lessac),
  Luxembourgish (`lb` — NC + lessac), Urdu (`ur` — both voices descend from IndicTTS Rohan).
- **Closest-language neural voice:** Serbian (`sr`), Bosnian (`bs`), Montenegrin (`cnr`) use the Croatian Coqui CV voice
  (`closestLanguage: "hr"`, Latin script only — Serbian Cyrillic must be transliterated), with an eSpeak fallback at rank 2.
  The only Serbian Piper voice (`sr_RS-serbski_institut-medium`) is NC, lessac-based, and actually Sorbian.
