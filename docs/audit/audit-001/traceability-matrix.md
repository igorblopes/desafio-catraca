# AUDIT-001 — Apêndice A: matriz de rastreabilidade completa

> Gerada pelo auditor a partir da `main` @ `5d74a4753ed6514d8d4c5272e594edae3c6de02e` (script em [`evidence/trace.py.txt`](evidence/trace.py.txt)). Colunas: regra(s) R01–R13 citadas na linha do critério no PRD; critério canônico; tipo (IND = individual §25, XAC = cross-feature §26); feature(s) participante(s); item(ns) do contrato que mapeiam o critério (contrato da feature indicada); implementação = PR de integração da feature dona do item; relatório mais recente dessa feature (conforme `project-state.json`); veredito do item nesse relatório; evidência citada pelo relatório; SHA avaliado. Nenhum critério foi criado pelo auditor.

| Regra | Critério PRD | Tipo | Feature(s) | Item do contrato | Implementação (PR) | Relatório | Veredito | Evidência | SHA |
|---|---|---|---|---|---|---|---|---|---|
| — | AC-F01-001 | IND | F01 | CT-F01-001 (F01) | #7 | EVAL-F01-001 | PASS | `ct-f01-001-http.txt`, `e2e/ct-f01-001-ui-*.png`, `e2e/e2e-run.txt` | `1863881` |
| — | AC-F01-002 | IND | F01 | CT-F01-002 (F01) | #7 | EVAL-F01-001 | PASS | `ct-f01-002-http.txt` | `1863881` |
| — | AC-F01-003 | IND | F01 | CT-F01-003 (F01) | #7 | EVAL-F01-001 | PASS | `ct-f01-003-http.txt` | `1863881` |
| — | AC-F01-004 | IND | F01 | CT-F01-004 (F01) | #7 | EVAL-F01-001 | PASS | `ct-f01-004-http.txt`, `e2e/ct-f01-004-ui-*.png` | `1863881` |
| — | AC-F01-005 | IND | F01 | CT-F01-005 (F01) | #7 | EVAL-F01-001 | PASS | `ct-f01-005.txt` | `1863881` |
| R13 | AC-F01-006 | IND | F01 | CT-F01-006 (F01) | #7 | EVAL-F01-001 | PASS | `ct-f01-006.txt` | `1863881` |
| R13 | AC-F01-007 | IND | F01 | CT-F01-007 (F01) | #7 | EVAL-F01-001 | PASS | `ct-f01-007.txt` | `1863881` |
| — | AC-F01-008 | IND | F01 | CT-F01-008 (F01) | #7 | EVAL-F01-001 | PASS | `ct-f01-008.txt` | `1863881` |
| R13 | AC-F01-009 | IND | F01 | CT-F01-009 (F01) | #7 | EVAL-F01-001 | PASS | `ct-f01-009.txt` | `1863881` |
| R02 | AC-F02-001 | IND | F02 | CT-F02-005 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-005-http.txt`, `ui/ui-03…`, `ui/ui-04…` | `0ba8a30` |
| R01 | AC-F02-002 | IND | F02 | CT-F02-001 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-001.txt`, `E1-ui-sql.txt`, `ui/ui-02-gestao-E1-rascunho.png` | `0ba8a30` |
| R01 | AC-F02-003 | IND | F02 | CT-F02-003 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-003.txt` | `0ba8a30` |
| R01 | AC-F02-004 | IND | F02 | CT-F02-004 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-004.txt` | `0ba8a30` |
| R01 | AC-F02-005 | IND | F02 | CT-F02-002 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-002.txt` | `0ba8a30` |
| R01 | AC-F02-006 | IND | F02 | CT-F02-002 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-002.txt` | `0ba8a30` |
| R02 | AC-F02-007 | IND | F02 | CT-F02-006 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-006-http.txt`, `ui/ui-08…`, `ui/ui-10…`, `ui/ui-11…` | `0ba8a30` |
| — | AC-F02-008 | IND | F02 | CT-F02-007 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-007-http.txt`, `ui/ui-10-vitrine-publicado-e-esgotado.png`,… | `0ba8a30` |
| R04 | AC-F02-009 | IND | F02 | CT-F02-008 (F02) | #9 | EVAL-F02-001 | PASS | `ui/ui-05…`–`ui/ui-08…`, `ui/ui-log.txt` | `0ba8a30` |
| R03 | AC-F02-010 | IND | F02 | CT-F02-009 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-009.txt` | `0ba8a30` |
| R03, R07 | AC-F02-011 | IND | F02 | CT-F02-010 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-010.txt` | `0ba8a30` |
| R03, R07 | AC-F02-012 | IND | F02 | CT-F02-010 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-010.txt` | `0ba8a30` |
| R13 | AC-F02-013 | IND | F02 | CT-F02-011 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-011-http.txt`, `ui/ui-09…`, `ui/ui-12…` | `0ba8a30` |
| R13 | AC-F02-014 | IND | F02 | CT-F02-012 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-012-http.txt`, `ui/ui-13-*` | `0ba8a30` |
| R13 | AC-F02-015 | IND | F02 | CT-F02-012 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-012-http.txt`, `ui/ui-13-*` | `0ba8a30` |
| — | AC-F02-016 | IND | F02 | CT-F02-005 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-005-http.txt`, `ui/ui-03…`, `ui/ui-04…` | `0ba8a30` |
| R05, R06, R07 | AC-F03-001 | IND | F03 | CT-F03-001 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-001.txt | `a366b93` |
| R06 | AC-F03-002 | IND | F03 | CT-F03-002 (F03) | #13 | EVAL-F03-001 | PASS | timing/ (`ct002-*.json`, `pgstat.txt`) | `a366b93` |
| R09 | AC-F03-003 | IND | F03 | CT-F03-003 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-003.txt | `a366b93` |
| R06 | AC-F03-004 | IND | F03 | CT-F03-004 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-004-api.txt, ui/ct004-…png | `a366b93` |
| — | AC-F03-005 | IND | F03 | CT-F03-005 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-005.txt | `a366b93` |
| R08 | AC-F03-006 | IND | F03 | CT-F03-006 (F03) | #13 | EVAL-F03-001 | PASS | timing/timing-sql.txt | `a366b93` |
| R08 | AC-F03-007 | IND | F03 | CT-F03-007 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-007.txt | `a366b93` |
| R08 | AC-F03-008 | IND | F03 | CT-F03-008 (F03) | #13 | EVAL-F03-001 | PASS | timing (`ct008-*`, `ct002-*`) | `a366b93` |
| R08 | AC-F03-009 | IND | F03 | CT-F03-009 (F03) | #13 | EVAL-F03-001 | PASS | timing (`ct009-*`, `seats.txt`) | `a366b93` |
| R08 | AC-F03-010 | IND | F03 | CT-F03-010 (F03) | #13 | EVAL-F03-001 | PASS | timing (`ct010-*`) | `a366b93` |
| — | AC-F03-011 | IND | F03 | CT-F03-011 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-011.txt, gates/run2-async-07…json | `a366b93` |
| R07 | AC-F03-012 | IND | F03 | CT-F03-012 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-012-api.txt, ui/ct012-…png | `a366b93` |
| R02 | AC-F03-013 | IND | F03 | CT-F03-013 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-013.txt | `a366b93` |
| R03 | AC-F03-014 | IND | F03 | CT-F03-014 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-014.txt | `a366b93` |
| R09 | AC-F03-015 | IND | F03 | CT-F03-015 (F03) | #13 | EVAL-F03-001 | PASS | ui/ui-log.txt, `ui/ct015-*.png` | `a366b93` |
| R13 | AC-F03-016 | IND | F03 | CT-F03-016 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-016-api.txt, ui-log | `a366b93` |
| — | AC-F03-017 | IND | F03 | CT-F03-017 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-017.txt | `a366b93` |
| R07 | AC-F03-018 | IND | F03 | CT-F03-018 (F03) | #13 | EVAL-F03-001 | PASS | gates/run2-G4-TS-F03-009-rounds.txt, CT-F03-018-storefront.txt | `a366b93` |
| — | AC-F03-019 | IND | F03 | CT-F03-019 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-019-api.txt, `ui/ct019-*.png` | `a366b93` |
| — | AC-F03-020 | IND | F03 | CT-F03-020 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-020.txt | `a366b93` |
| — | AC-F04-001 | IND | F04 | CT-F04-001 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-001.txt | `b00037f` |
| R02 | AC-F04-002 | IND | F04 | CT-F04-002 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-002.txt, `ct002-*.json` | `b00037f` |
| R06 | AC-F04-003 | IND | F04 | CT-F04-003 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-003-004.txt | `b00037f` |
| — | AC-F04-004 | IND | F04 | CT-F04-004 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-003-004.txt | `b00037f` |
| — | AC-F04-005 | IND | F04 | CT-F04-005 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-005.txt | `b00037f` |
| — | AC-F04-006 | IND | F04 | CT-F04-006 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-006.txt | `b00037f` |
| — | AC-F04-007 | IND | F04 | CT-F04-006 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-006.txt | `b00037f` |
| — | AC-F04-008 | IND | F04 | CT-F04-007 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-007.txt | `b00037f` |
| — | AC-F04-009 | IND | F04 | CT-F04-008 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-008.txt | `b00037f` |
| R07 | AC-F04-010 | IND | F04 | CT-F04-009 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-009.txt | `b00037f` |
| — | AC-F04-011 | IND | F04 | CT-F04-010 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-010.txt | `b00037f` |
| — | AC-F04-012 | IND | F04 | CT-F04-010 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-010.txt | `b00037f` |
| — | AC-F04-013 | IND | F04 | CT-F04-010 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-010.txt | `b00037f` |
| — | AC-F04-014 | IND | F04 | CT-F04-011 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-011.txt | `b00037f` |
| — | AC-F04-015 | IND | F04 | CT-F04-012 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-012.txt | `b00037f` |
| — | AC-F04-016 | IND | F04 | CT-F04-013 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-013.txt, gates/ | `b00037f` |
| R10 | AC-F05-001 | IND | F05 | CT-F05-001 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-001.txt | `b00037f` |
| R10 | AC-F05-002 | IND | F05 | CT-F05-002 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-002.txt | `b00037f` |
| R10 | AC-F05-003 | IND | F05 | CT-F05-003 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-003.txt, screens/ct003-Y-code-from-X.png | `b00037f` |
| R10, R11 | AC-F05-004 | IND | F05 | CT-F05-004 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-004.txt | `b00037f` |
| R10 | AC-F05-005 | IND | F05 | CT-F05-005 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-005.txt | `b00037f` |
| R10 | AC-F05-006 | IND | F05 | CT-F05-005 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-005.txt | `b00037f` |
| R10 | AC-F05-007 | IND | F05 | CT-F05-006 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-006.txt | `b00037f` |
| R10 | AC-F05-008 | IND | F05 | CT-F05-007 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-007.txt, gates/TEST-…CheckInRulesTest.xml | `b00037f` |
| — | AC-F05-009 | IND | F05 | CT-F05-008 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-008.txt, gates/TEST-…CheckInConcurrencyIT.xml | `b00037f` |
| R13 | AC-F05-010 | IND | F05 | CT-F05-009 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-009.txt, `screens/ct009-*.png` | `b00037f` |
| R13 | AC-F05-011 | IND | F05 | CT-F05-009 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-009.txt, `screens/ct009-*.png` | `b00037f` |
| — | AC-F05-012 | IND | F05 | CT-F05-010 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-010-rows.txt | `b00037f` |
| R04, R10 | AC-F05-013 | IND | F05 | CT-F05-011 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-UI.txt, `screens/ct011-*.png` | `b00037f` |
| R11 | AC-F06-001 | IND | F06 | CT-F06-001 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-001.txt` | `f4735f8` |
| R11 | AC-F06-002 | IND | F06 | CT-F06-002 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-002.txt` | `f4735f8` |
| R11 | AC-F06-003 | IND | F06 | CT-F06-003 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-003.txt` | `f4735f8` |
| R11 | AC-F06-004 | IND | F06 | CT-F06-003 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-003.txt` | `f4735f8` |
| — | AC-F06-005 | IND | F06 | CT-F06-003 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-003.txt` | `f4735f8` |
| R11 | AC-F06-006 | IND | F06 | CT-F06-004 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-004.txt` (e `run1`) | `f4735f8` |
| R11 | AC-F06-007 | IND | F06 | CT-F06-005 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-005-api.txt`, `ui-log.txt`, `screens/ct005-*.png` | `f4735f8` |
| R13 | AC-F06-008 | IND | F06 | CT-F06-006 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-006.txt` | `f4735f8` |
| R11 | AC-F06-009 | IND | F06 | CT-F06-007 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-007.txt` | `f4735f8` |
| — | AC-F06-010 | IND | F06 | CT-F06-008 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-008.txt` | `f4735f8` |
| R05 | AC-F06-011 | IND | F06 | CT-F06-009 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-009.txt` | `f4735f8` |
| R04, R12 | AC-F07-001 | IND | F07 | CT-F07-001 (F07) | #31 | EVAL-F07-001 | PASS | `s1-results.json` (`CT-001`), `screens/step-6.4-empty.png` | `cf98056` |
| R12 | AC-F07-002 | IND | F07 | CT-F07-002 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log`, `fixtures.sql`, `screens/CT-F07-002a.png`, `CT-F07-002b.png` | `cf98056` |
| R12 | AC-F07-003 | IND | F07 | CT-F07-002 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log`, `fixtures.sql`, `screens/CT-F07-002a.png`, `CT-F07-002b.png` | `cf98056` |
| R12 | AC-F07-004 | IND | F07 | CT-F07-002 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log`, `fixtures.sql`, `screens/CT-F07-002a.png`, `CT-F07-002b.png` | `cf98056` |
| — | AC-F07-005 | IND | F07 | CT-F07-003 (F07) | #31 | EVAL-F07-001 | PASS | `s2.log` (`CT-F07-003-*`), `screens/CT-F07-003-*.png` | `cf98056` |
| R05, R12 | AC-F07-006 | IND | F07 | CT-F07-002 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log`, `fixtures.sql`, `screens/CT-F07-002a.png`, `CT-F07-002b.png` | `cf98056` |
| R12 | AC-F07-007 | IND | F07 | CT-F07-004 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log`, `screens/CT-F07-004.png` | `cf98056` |
| R12 | AC-F07-008 | IND | F07 | CT-F07-002 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log`, `fixtures.sql`, `screens/CT-F07-002a.png`, `CT-F07-002b.png` | `cf98056` |
| — | AC-F07-009 | IND | F07 | CT-F07-002 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log`, `fixtures.sql`, `screens/CT-F07-002a.png`, `CT-F07-002b.png` | `cf98056` |
| — | AC-F07-010 | IND | F07 | CT-F07-005 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log`, `screens/CT-F07-005.png`, `gates/frontend-junit.xml` | `cf98056` |
| — | AC-F07-011 | IND | F07 | CT-F07-005 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log`, `screens/CT-F07-005.png`, `gates/frontend-junit.xml` | `cf98056` |
| R12 | AC-F07-012 | IND | F07 | CT-F07-002 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log`, `fixtures.sql`, `screens/CT-F07-002a.png`, `CT-F07-002b.png` | `cf98056` |
| R13 | AC-F07-013 | IND | F07 | CT-F07-006 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log` (`AUTHZ`), `s3-results.json` (`E1.s11`), `screens/CT-F07-0… | `cf98056` |
| — | AC-F07-014 | IND | F07 | CT-F07-007 (F07) | #31 | EVAL-F07-001 | PASS | `CT-F07-007.txt`, `gates/summary.json` | `cf98056` |
| — | AC-F07-015 | IND | F07 | CT-F07-008 (F07) | #31 | EVAL-F07-001 | PASS | `CT-F07-008-samples.json`, `ct008.log` | `cf98056` |
| — | AC-F07-016 | IND | F07 | CT-F07-009 (F07) | #31 | EVAL-F07-001 | PASS | `ct009-results.json`, `screens/CT-F07-009-*.png` | `cf98056` |
| R13 | XAC-F01-F02-001 | XAC | F01, F02 | CT-F02-011 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-011-http.txt`, `ui/ui-09…`, `ui/ui-12…` | `0ba8a30` |
| R13 | XAC-F01-F02-002 | XAC | F01, F02 | CT-F02-012 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-012-http.txt`, `ui/ui-13-*` | `0ba8a30` |
| R13 | XAC-F01-F02-003 | XAC | F01, F02 | CT-F02-013 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-013-http.txt`, `ui/ui-14…`–`ui/ui-16…` | `0ba8a30` |
| R13 | XAC-F01-F03-001 | XAC | F01, F03 | CT-F03-016 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-016-api.txt, ui-log | `a366b93` |
| R13 | XAC-F01-F03-002 | XAC | F01, F03 | CT-F03-019 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-019-api.txt, `ui/ct019-*.png` | `a366b93` |
| — | XAC-F01-F04-001 | XAC | F01, F04 | CT-F04-006 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-006.txt | `b00037f` |
| R13 | XAC-F01-F05-001 | XAC | F01, F05 | CT-F05-009 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-009.txt, `screens/ct009-*.png` | `b00037f` |
| R13 | XAC-F01-F06-001 | XAC | F01, F06 | CT-F06-006 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-006.txt` | `f4735f8` |
| R13 | XAC-F01-F07-001 | XAC | F01, F07 | CT-F07-006 (F07) | #31 | EVAL-F07-001 | PASS | `s1.log` (`AUTHZ`), `s3-results.json` (`E1.s11`), `screens/CT-F07-0… | `cf98056` |
| R02 | XAC-F02-F03-001 | XAC | F02, F03 | CT-F03-013 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-013.txt | `a366b93` |
| R07 | XAC-F02-F03-002 | XAC | F02, F03 | CT-F03-001 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-001.txt | `a366b93` |
| R07 | XAC-F02-F03-003 | XAC | F02, F03 | CT-F03-012 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-012-api.txt, ui/ct012-…png | `a366b93` |
| R07 | XAC-F02-F03-004 | XAC | F02, F03 | CT-F03-021 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-021.txt | `a366b93` |
| — | XAC-F02-F03-005 | XAC | F02, F03 | CT-F03-014 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-014.txt | `a366b93` |
| R07 | XAC-F02-F03-006 | XAC | F02, F03 | CT-F03-007 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-007.txt | `a366b93` |
| R07 | XAC-F02-F03-007 | XAC | F02, F03 | CT-F03-022 (F03) | #13 | EVAL-F03-001 | PASS | CT-F03-022.txt, ct022/ | `a366b93` |
| — | XAC-F02-F04-001 | XAC | F02, F04 | CT-F04-002 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-002.txt, `ct002-*.json` | `b00037f` |
| R10 | XAC-F02-F05-001 | XAC | F02, F05 | CT-F05-003 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-003.txt, screens/ct003-Y-code-from-X.png | `b00037f` |
| R11 | XAC-F02-F06-001 | XAC | F02, F06 | CT-F06-002 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-002.txt` | `f4735f8` |
| R11 | XAC-F02-F06-002 | XAC | F02, F06 | CT-F06-002 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-002.txt` | `f4735f8` |
| R11 | XAC-F02-F06-003 | XAC | F02, F06 | CT-F06-005 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-005-api.txt`, `ui-log.txt`, `screens/ct005-*.png` | `f4735f8` |
| R11 | XAC-F02-F06-004 | XAC | F02, F06 | CT-F06-010 (F06) | #28 | EVAL-F06-001 | PASS | `ui-log.txt`, `screens/ct010-*.png`, `ct010-analise.txt` | `f4735f8` |
| R12 | XAC-F02-F07-001 | XAC | F02, F07 | CT-F07-013 (F07) | #31 | EVAL-F07-001 | PASS | `screens/CT-F07-013-after-edit.png`, `screens/CT-F07-013-panel.png` | `cf98056` |
| R07 | XAC-F03-F04-001 | XAC | F03, F04 | CT-F04-014 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-014.txt, screens/ | `b00037f` |
| — | XAC-F03-F04-002 | XAC | F03, F04 | CT-F04-015 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-015.txt | `b00037f` |
| R07 | XAC-F03-F04-003 | XAC | F03, F04 | CT-F04-016 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-016.txt | `b00037f` |
| R07 | XAC-F03-F04-004 | XAC | F03, F04 | CT-F04-014 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-014.txt, screens/ | `b00037f` |
| — | XAC-F03-F04-005 | XAC | F03, F04 | CT-F04-017 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-017.txt | `b00037f` |
| R10 | XAC-F03-F05-001 | XAC | F03, F05 | CT-F05-005 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-005.txt | `b00037f` |
| R10 | XAC-F03-F05-002 | XAC | F03, F05 | CT-F05-005 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-005.txt | `b00037f` |
| R10 | XAC-F03-F05-003 | XAC | F03, F05 | CT-F05-001 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-001.txt | `b00037f` |
| R10 | XAC-F03-F05-004 | XAC | F03, F05 | CT-F05-003 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-003.txt, screens/ct003-Y-code-from-X.png | `b00037f` |
| — | XAC-F03-F05-005 | XAC | F03, F05 | CT-F05-008 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-008.txt, gates/TEST-…CheckInConcurrencyIT.xml | `b00037f` |
| R11 | XAC-F03-F06-001 | XAC | F03, F06 | CT-F06-011 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-011.txt`, `logs-cancel.txt` | `f4735f8` |
| R11 | XAC-F03-F06-001 | XAC | F03, F06 | CT-F06-013 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-013.txt` | `f4735f8` |
| R11 | XAC-F03-F06-002 | XAC | F03, F06 | CT-F06-011 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-011.txt`, `logs-cancel.txt` | `f4735f8` |
| R11 | XAC-F03-F06-002 | XAC | F03, F06 | CT-F06-013 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-013.txt` | `f4735f8` |
| R11 | XAC-F03-F06-003 | XAC | F03, F06 | CT-F06-011 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-011.txt`, `logs-cancel.txt` | `f4735f8` |
| R11 | XAC-F03-F06-004 | XAC | F03, F06 | CT-F06-012 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-012.txt` | `f4735f8` |
| R11 | XAC-F03-F06-005 | XAC | F03, F06 | CT-F06-015 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-015.txt` | `f4735f8` |
| R11 | XAC-F03-F06-006 | XAC | F03, F06 | CT-F06-014 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-014.txt` | `f4735f8` |
| R12 | XAC-F03-F07-001 | XAC | F02, F03, F07 | CT-F07-010 (F07) | #31 | EVAL-F07-001 | PASS | `s2.log` (`CT-F07-010-*`), `s2-results.json`, `screens/CT-F07-010-*… | `cf98056` |
| R12 | XAC-F03-F07-002 | XAC | F03, F07 | CT-F07-014 (F07) | #31 | EVAL-F07-001 | PASS | `s2.log` (`CT-F07-014-*`), `s2-results.json` | `cf98056` |
| R12 | XAC-F03-F07-003 | XAC | F03, F04, F07 | CT-F07-015 (F07) | #31 | EVAL-F07-001 | PASS | `s2-results.json` (`CT-015`) | `cf98056` |
| R10 | XAC-F04-F05-001 | XAC | F04, F05 | CT-F05-012 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-012-api.txt, CT-F05-UI.txt, screens/ct012-partner-ticket.png | `b00037f` |
| R10 | XAC-F04-F05-002 | XAC | F04, F05 | CT-F04-021 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-021.txt | `b00037f` |
| R11 | XAC-F04-F06-001 | XAC | F04, F06 | CT-F06-011 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-011.txt`, `logs-cancel.txt` | `f4735f8` |
| R10, R11 | XAC-F05-F06-001 | XAC | F05, F06 | CT-F06-011 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-011.txt`, `logs-cancel.txt` | `f4735f8` |
| R10 | XAC-F05-F06-002 | XAC | F05, F06 | CT-F06-018 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-018.txt` | `f4735f8` |
| R10 | XAC-F05-F06-003 | XAC | F05, F06 | CT-F06-019 (F06) | #28 | EVAL-F06-001 | PASS | `ui-log.txt`, `ct019-checkin-evento-cancelado.png` | `f4735f8` |
| R12 | XAC-F05-F07-001 | XAC | F05, F07 | CT-F07-010 (F07) | #31 | EVAL-F07-001 | PASS | `s2.log` (`CT-F07-010-*`), `s2-results.json`, `screens/CT-F07-010-*… | `cf98056` |
| R11, R12 | XAC-F06-F07-001 | XAC | F06, F07 | CT-F07-011 (F07) | #31 | EVAL-F07-001 | PASS | `s2.log` (`CT-F07-011*`), `screens/CT-F07-011*.png` | `cf98056` |
| R13 | XAC-M-001 | XAC | F01, F03, F04 | CT-F04-018 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-018.txt | `b00037f` |
| R11 | XAC-M-002 | XAC | F02, F03, F04, F06 | CT-F06-011 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-011.txt`, `logs-cancel.txt` | `f4735f8` |
| R12 | XAC-M-003 | XAC | F03, F04, F07 | CT-F07-016 (F07) | #31 | EVAL-F07-001 | PASS | `s2.log` (`CT-F07-016`), `screens/CT-F07-016.png` | `cf98056` |
| R12 | XAC-M-004 | XAC | F05, F06, F07 | CT-F07-012 (F07) | #31 | EVAL-F07-001 | PASS | `s2.log` (`CT-F07-012-*`), `s2-results.json` | `cf98056` |
| R07 | XAC-M-005 | XAC | F02, F03, F04 | CT-F04-019 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-019.txt, verificação, `ct019-official/` | `b00037f` |
| R07 | XAC-M-006 | XAC | F02, F03, F04 | CT-F04-020 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-020.txt, complementar | `b00037f` |
| R10, R11 | XAC-M-007 | XAC | F03, F05, F06 | CT-F06-016 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-016.txt`, `gates/TEST-…CancellationConcurrencyIT.xml` (G4: … | `f4735f8` |
| R07, R12 | XAC-M-008 | XAC | F02, F03, F04, F07 | CT-F07-017 (F07) | #31 | EVAL-F07-001 | PASS | `conc-E4/`, `conc-E5/`, `screens/conc-E*-panel.png` | `cf98056` |
| — | XAC-FND-F01-001 | XAC | FND, F01 | CT-F01-006 (F01) | #7 | EVAL-F01-001 | PASS | `ct-f01-006.txt` | `1863881` |
| — | XAC-FND-F02-001 | XAC | FND, F02 | CT-F02-010 (F02) | #9 | EVAL-F02-001 | PASS | `CT-F02-010.txt` | `0ba8a30` |
| — | XAC-FND-F03-001 | XAC | FND, F03 | CT-F03-018 (F03) | #13 | EVAL-F03-001 | PASS | gates/run2-G4-TS-F03-009-rounds.txt, CT-F03-018-storefront.txt | `a366b93` |
| — | XAC-FND-F04-001 | XAC | FND, F04 | CT-F04-015 (F04) | #18 | EVAL-F04-002 | PASS | CT-F04-015.txt | `b00037f` |
| — | XAC-FND-F05-001 | XAC | FND, F05 | CT-F05-008 (F05) | #21 | EVAL-F05-002 | PASS | CT-F05-008.txt, gates/TEST-…CheckInConcurrencyIT.xml | `b00037f` |
| — | XAC-FND-F06-001 | XAC | FND, F06 | CT-F06-013 (F06) | #28 | EVAL-F06-001 | PASS | `CT-F06-013.txt` | `f4735f8` |
| — | XAC-FND-F07-001 | XAC | FND, F07 | CT-F07-016 (F07) | #31 | EVAL-F07-001 | PASS | `s2.log` (`CT-F07-016`), `screens/CT-F07-016.png` | `cf98056` |

**Totais:** 101 critérios individuais em 101 linhas; 65 critérios cross-feature em 67 linhas. Linhas sem PASS no relatório mais recente: 0.
