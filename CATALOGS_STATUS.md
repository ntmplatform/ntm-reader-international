# OPDS catalog status

Checked: 2026-12-08, one manual request per feed with curl, User-Agent `NTMReaderInternational/1.0 (Android; OPDS reader)`, at least 2 s between requests to the same host. Library file: `app/src/main/assets/catalogs/catalogs.json` (45 entries: 28 Gutenberg language feeds plus 17 catalogs).

Extra requests beyond the root feeds: the OpenSearch descriptions linked by feeds, the 44 Gutenberg language queries, one Internet Archive retry after a timeout, one OPDS 2 publications page, one Wolne Lektury epoch page, and one MEK sub-page (`/ujak/0`) to check the charset of book titles. Raw responses are in `.scratch/catalogs/raw/`.

## Catalogs

| Catalog | URL (final URL if redirected) | HTTP | Type | Entries (root) | Search | Cloudflare | Enabled |
|---|---|---|---|---|---|---|---|
| Project Gutenberg | https://www.gutenberg.org/ebooks.opds/ | 200 | OPDS 1 | 3 navigation | linked OSD `osd-books.xml` is **404**; `search.opds/?query={searchTerms}` works | no | yes |
| Gutenberg OPDS 2 test | https://opds-test.pglaf.org/opds/ | 200 | **OPDS 2** (`application/opds+json`) | 15 groups: 1 navigation (2 links) + 14 publication groups (15 each, 10 in one) | `search{?query,title,author}` (templated) | no | no (test server) |
| ManyBooks | https://manybooks.net/opds/index.php | 403 | n/a | n/a | n/a | **yes** (`cf-mitigated: challenge`, "Just a moment...") | no (challenge) |
| Unglue.it | https://unglue.it/api/opds/ | 200 | OPDS 1 | 18 navigation | none | no | yes |
| Feedbooks Public Domain | https://catalog.feedbooks.com/catalog/public_domain.atom | 404 | n/a | n/a | n/a | served via Cloudflare, no challenge | no (404, feed gone) |
| Standard Ebooks | https://standardebooks.org/feeds/opds | 401 | n/a | n/a | n/a | no | no (Basic auth, Patrons Circle) |
| Internet Archive bookserver | https://bookserver.archive.org/catalog/ | timeout | n/a | n/a | n/a | n/a | **excluded** (connection timed out twice, 40 s and 60 s) |
| Atramenta | https://www.atramenta.net/opds -> `/error_page?error_type=no_such_author` | 302 -> 404 | n/a | n/a | n/a | no | **excluded** (dead) |
| Читанка (bg) | https://chitanka.info/catalog.opds | 200 | OPDS 1 | 8 navigation | `books/search.opds?q={searchTerms}` (from OSD) | yes (proxy, no challenge); see note | yes |
| Knihi.com (be) | https://knihi.com/opds.xml | 200 | OPDS 1 | 19 navigation | none | no | yes |
| Wolne Lektury (pl) | https://wolnelektury.pl/opds/ | 200 | OPDS 1 | 5 navigation | `opds/search/?q={searchTerms}` (from OSD) | no | yes |
| textos.info (es) | https://textos.info/opds -> https://www.textos.info/catalogo.atom | 200 | OPDS 1 | 5 navigation | `busqueda.atom&query={searchTerms}` (from OSD, looks malformed, untested) | no | yes |
| Ebooks libres et gratuits (fr) | https://www.ebooksgratuits.com/opds/feed.php | 200 | OPDS 1 | 100 acquisition, rel=next | `feed.php?mode=search&query={searchTerms}` | no | yes |
| Gallica / BnF (fr) | https://gallica.bnf.fr/opds | 403 | n/a | n/a | n/a | **yes** ("Attention Required! \| Cloudflare" block page) | no (blocked) |
| OpenEdition (fr) | https://opds.openedition.org/ | 200 | OPDS 1 | 2 navigation | none | no | yes |
| MEK (hu) | https://bookserver.mek.oszk.hu/ | 200 | OPDS 1 | 5 navigation | OSD template `http://mek.oszk.hu/opds/opensearch/?q=...` (untested, left out) | no | yes (`charset: UTF-8`) |
| bokselskap.no (nb) | https://www.bokselskap.no/.../opds/root.xml | 200 | OPDS 1 | 2 navigation | none | no | yes |
| Всенаука (ru) | https://vsenauka.ru/opds -> `db-middleware.php?action=list_free_books&format=opds` | 200 | OPDS 1 | 91 (90 acquisition), no paging | `db-middleware.php?...&q={searchTerms}` (from OSD) | no | yes |
| Bloom Library | not queried | n/a | n/a | n/a | n/a | n/a | no (needs API key; template entry) |

Content-Type and encoding details:
- Gutenberg, Wolne Lektury, Unglue: `application/atom+xml; charset=UTF-8`, XML declares utf-8.
- Chitanka: `text/html; charset=UTF-8`, XML declares utf-8. Because the type is text/html, Cloudflare injects `<script>...</script>` **after `</feed>`**, so a strict XML parser fails with "junk after document element". The parser must stop at the root end tag or strip trailing content. Search returns HTTP 404 with an empty Atom feed when there are no hits.
- Knihi: `text/xml` (no charset), XML declares UTF-8 (correct). textos.info: `application/xml`, declares UTF-8. ebooksgratuits: `text/xml;charset=UTF-8`. OpenEdition and bokselskap: `application/xml`, declare UTF-8. Всенаука: `text/xml;charset=UTF-8`.
- Gutenberg OPDS 2: `application/opds+json`.

## Project Gutenberg per-language feeds

URL pattern `https://www.gutenberg.org/ebooks/search.opds/?query=l.<code>`. All 44 returned HTTP 200 Atom. A language with no books returns one placeholder entry titled "No records found.". Book entries are **navigation** entries (`rel="subsection"` to `/ebooks/<id>.opds`, which holds the acquisition links), 25 per page. Paging is `rel="next"` -> `&start_index=26`. Gutenberg uses `no` for Norwegian (mapped to `nb` in the library).

| Code | Entries on first page | Has next page | In library |
|---|---|---|---|
| en | 25 | yes | yes (`gutenberg-en`) |
| zh | 25 | yes | yes (`gutenberg-zh`) |
| hi | 0 ("No records found." placeholder entry) | no | no |
| es | 25 | yes | yes (`gutenberg-es`) |
| ar | 1 | no | yes (`gutenberg-ar`) |
| fr | 25 | yes | yes (`gutenberg-fr`) |
| bn | 0 ("No records found." placeholder entry) | no | no |
| pt | 25 | yes | yes (`gutenberg-pt`) |
| id | 0 ("No records found." placeholder entry) | no | no |
| ur | 0 ("No records found." placeholder entry) | no | no |
| bg | 6 | no | yes (`gutenberg-bg`) |
| el | 25 | yes | yes (`gutenberg-el`) |
| da | 25 | yes | yes (`gutenberg-da`) |
| et | 1 | no | yes (`gutenberg-et`) |
| ga | 10 | no | yes (`gutenberg-ga`) |
| it | 25 | yes | yes (`gutenberg-it`) |
| lv | 0 ("No records found." placeholder entry) | no | no |
| lt | 1 | no | yes (`gutenberg-lt`) |
| mt | 0 ("No records found." placeholder entry) | no | no |
| de | 25 | yes | yes (`gutenberg-de`) |
| nl | 25 | yes | yes (`gutenberg-nl`) |
| pl | 25 | yes | yes (`gutenberg-pl`) |
| ro | 5 | no | yes (`gutenberg-ro`) |
| sk | 0 ("No records found." placeholder entry) | no | no |
| sl | 5 | no | yes (`gutenberg-sl`) |
| hu | 25 | yes | yes (`gutenberg-hu`) |
| fi | 25 | yes | yes (`gutenberg-fi`) |
| hr | 0 ("No records found." placeholder entry) | no | no |
| cs | 12 | no | yes (`gutenberg-cs`) |
| sv | 25 | yes | yes (`gutenberg-sv`) |
| sq | 0 ("No records found." placeholder entry) | no | no |
| be | 0 ("No records found." placeholder entry) | no | no |
| bs | 0 ("No records found." placeholder entry) | no | no |
| is | 7 | no | yes (`gutenberg-is`) |
| ca | 25 | yes | yes (`gutenberg-ca`) |
| lb | 0 ("No records found." placeholder entry) | no | no |
| mk | 0 ("No records found." placeholder entry) | no | no |
| no | 23 | no | yes (`gutenberg-nb`) |
| ru | 9 | no | yes (`gutenberg-ru`) |
| sr | 4 | no | yes (`gutenberg-sr`) |
| tr | 0 ("No records found." placeholder entry) | no | no |
| uk | 0 ("No records found." placeholder entry) | no | no |
| la | 25 | yes | yes (`gutenberg-la`) |

Languages with results (28): en zh es ar fr pt bg el da et ga it lt de nl pl ro sl hu fi cs sv is ca no(nb) ru sr la. No results: hi bn id ur lv mt sk hr sq be bs lb mk tr uk.

## MEK charset finding

- **Root** (`https://bookserver.mek.oszk.hu/`): HTTP `Content-Type: application/atom+xml` with **no charset**. XML declaration `encoding="utf-8"`. The bytes are valid UTF-8 (ö = `C3 B6`, ő = `C5 91`, ű = `C5 B1`). The root is consistent.
- **Sub-pages** (for example `/ujak/0`, which holds the book titles): HTTP `Content-Type: text/html` with **no charset**, **no XML declaration**, and blank lines before `<feed>`. The bytes are again valid UTF-8 (e.g. `Az új világ első angyala`). A client that follows the HTTP rule for text/* without a charset (ISO-8859-1), or that sniffs it as HTML/Latin, gets mojibake: `elsÅ` plus a C1 control for "első", and `SarokhÃ¡z` for "Sarokház". ISO-8859-2 decoding gives `SarokhĂĄz`, and windows-1250 fails.
- **Correct decoding: UTF-8, always**, ignoring the HTTP Content-Type. This is why the library entry has `"charset": "UTF-8"`.
- Also: the root links use `http://bookserver.mek.oszk.hu/...`, which **301-redirects to `https://balassi.oszk.hu/...` and returns 404**. The app must rewrite `http://bookserver.mek.oszk.hu` to `https://bookserver.mek.oszk.hu` before following links. The `https` URLs work.

## Test fixtures (`app/src/test/resources/opds/`)

| File | Source | Notes |
|---|---|---|
| gutenberg_lang.xml | `search.opds/?query=l.de` | 3 entries, keeps rel=next/self/start/search links (8 KB) |
| opds2_feed.json | OPDS 2 test root | navigation group + 2 publication groups with 3 publications each, top-level links incl. templated search |
| opds2_publications.json | `opds/search?sort=release_date&sort_order=desc` | 3 publications, links incl. next/last, facets (30 KB) |
| mek_root.xml | MEK root | raw bytes exactly as received (2433 B) |
| mek_page.xml | MEK `/ujak/0` | byte-level trim to 3 entries; no XML declaration, leading blank lines, UTF-8 with ő/ű (charset test case) |
| wolnelektury.xml | `opds/epoch/pozytywizm/` | 3 acquisition entries (EPUB links) |

## Build-time recheck

On 2026-12-08 the build recheck made one request to each of 44 configured public feed URLs. 40 returned Atom or OPDS JSON. The non-200 results were gallica (HTTP 403), manybooks (HTTP 403), feedbooks (HTTP 404), standardebooks (HTTP 401). Their entries remain disabled by default. Bloom Library was skipped because it requires a key. The Gutenberg OPDS 2 test feed returned 200 and remains opt-in. Raw responses and HTTP status codes are in `.scratch/codex/catalog-live.tsv` and `.scratch/codex/catalog-*.body`.
