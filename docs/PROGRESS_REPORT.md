# Phase 2A — Backend dependency review, 2026-12-29

**Local remediation, pending review and security sign-off.** [Work order](NEXT_TASK.md) on `development/phase-2-finalization`, HEAD `07b2116`. Fast-forward pull was already current. Backend sources and POM matched checkpoint `2fd33383bf68b20757a4958c3197b257c97b408b`. Only `frontend/.npmrc` was untracked and it remains untouched.

## Decision and scope

Changed `backend/pom.xml` and this report only. Preserved Java 21, all application and test code, migrations, APIs and the Testcontainers 2.0.5 BOM. [Spring Boot 3.5.16](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/) is the final public 3.5 maintenance release. There is no continuing OSS support on this line. The [published BOM](https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/3.5.16/spring-boot-dependencies-3.5.16.pom) keeps Spring Security modules together at 6.5.11. No Spring family overrides or private repositories were introduced.

Boot plus Commons Lang still matched 30 IDs across 12 packages, including two absent from the checkpoint (GHSA-f525-44xv-f2qj and GHSA-mhm7-754m-9p8w). Three additional Boot properties move Tomcat, Jackson and Log4j as families to published fixes. The Log4j change crosses a minor version to the 2.25 maintenance line. No resolved dependency downgrade was observed.

## Findings matrix

Representative IDs below use GitHub advisory severity from OSV. Fixes refer to the named examples. The next section lists every remaining ID. No application exploit was demonstrated. Test-only code is separated from deployed code.

| Runtime family, before → final | Example advisory and fixed version | Exposure and decision |
| --- | --- | --- |
| Boot / Actuator 3.5.7 → 3.5.16 | GHSA-8hfc-fq58-r658 high, 3.5.12 | Public health routes justify managed patch. Review matcher residual below. |
| Tomcat 10.1.48 → 10.1.62 | GHSA-r29c-68gh-xp6x critical, 10.1.55 and GHSA-hjgg-fgrg-v37h critical, 10.1.62 | HTTP ingress matters. HTTP/2 and RewriteValve use unconfirmed. [Tomcat fixes](https://tomcat.apache.org/security-10.html) beyond managed 10.1.55 justify the patch. |
| MVC / Web / Core 6.2.12 → 6.2.19 | GHSA-cjpg-rgq5-fr37 moderate, GHSA-7m2p-62gw-p8qq moderate, GHSA-659m-px2c-25wj low, all 6.2.19 | Servlet MVC in use. Multipart, URI rebuilding and attacker-controlled pattern exposure unknown. Keep managed Framework set. |
| Security 6.5.6 → 6.5.11 | GHSA-mf92-479x-3373 critical, 6.5.9 | HTTP security filters active. Header omission conditions unconfirmed. Keep managed modules aligned. |
| Jackson Core / Databind 2.19.2 → 2.21.7 | GHSA-p6pp-m3f8-5c89 and GHSA-cxp5-3px4-pw24 high, 2.21.7 | JSON request bodies accepted. Specific parser and reference conditions unknown. [Jackson BOM](https://repo.maven.apache.org/maven2/com/fasterxml/jackson/jackson-bom/2.21.7/) replaces managed 2.21.4. Annotations follow BOM version 2.21. |
| Spring Data 3.5.5 → 3.5.13 | GHSA-88fw-v6x4-3f58 high, 3.5.12 | JPA active, arbitrary property path binding unconfirmed. Managed patch. |
| Logback 1.5.20 → 1.5.34 | GHSA-jhq6-gfmj-v8fx low, 1.5.34 | No identified untrusted object input to logging. Managed patch. |
| Log4j API / bridge 2.24.3 → 2.25.5 | GHSA-qv9r-c865-cp47 moderate, 2.25.5 | MapMessage JSON use unconfirmed. Align bridge and API via [2.25 maintenance release](https://logging.apache.org/log4j/2.x/release-notes.html). |
| Micrometer 1.15.5 → 1.15.12 | GHSA-g3pr-3p32-fp23 high, 1.15.12 | Actuator HTTP metrics present. Managed fix for instrumentation resource exhaustion. |
| JJWT 0.12.6 unchanged | GHSA-j78m-9g88-c867 high, no published fix found | Signed claims only. See residual assessment. |

| Test family, before → final | Advisory and fix | Decision |
| --- | --- | --- |
| Commons Lang 3.17.0 → 3.18.0 | GHSA-j288-q9x7-2f5v moderate, [3.18.0](https://commons.apache.org/proper/commons-lang/changes.html) | Testcontainers → Commons Compress → Lang. Long recursive input unconfirmed. Boot still manages 3.17.0 so override the property. |
| AssertJ 3.27.6 → 3.27.7 | GHSA-rqfh-9r24-8c9r high, 3.27.7 | Untrusted XML assertions unconfirmed. Managed patch. |
| Testcontainers 2.0.5 unchanged | No direct match, no fix indicated | Preserve Docker API compatibility and verify MySQL. |

## Remaining 10 distinct IDs

Spring links identify same-line **enterprise-only** fixes. Do not mix Framework 7 or Security 7 into Boot 3.5. Review actual deployment configuration before accepting any exception.

- **Boot** GHSA-qrf8-rpgm-gx6r critical, [3.5.18](https://spring.io/security/cve-2026-59414). Both autoconfigure artifacts share this ID. SecurityConfig uses explicit method/path matchers. No EndpointRequest or PathRequest use found. Keep explicit rules and test trailing slash variants before changing them.
- **Framework** [6.2.20](https://spring.io/security/cve-2026-59282). GHSA-96vf-qc2m-7q49 high concerns collection binding. Controllers use validated JSON DTOs. Review implicit model binding and enforce request limits. GHSA-53cv-4frm-9p27 high concerns reactive Jetty, GHSA-549f-4rpc-3rw9 moderate concerns EscapedErrors, GHSA-cqhh-73qg-8434 and GHSA-j9f9-w8pj-32f8 critical concern SSE, GHSA-pc63-qcmh-9cmg critical concerns XSLT views. These features were not identified in the current Tomcat REST paths. Reassess before introducing streaming or server views.
- **Security** GHSA-jvvm-h938-83p5 moderate, [6.5.13](https://spring.io/security/cve-2026-59273), no ELRequestMatcher identified. GHSA-vj7f-9q44-g5xv moderate, [6.5.12](https://spring.io/security/cve-2026-59276), shared by web and core. Timing exposure remains unassessed. Keep authentication rate limits at ingress.
- **JJWT** [GHSA-j78m-9g88-c867](https://osv.dev/vulnerability/GHSA-j78m-9g88-c867) affects releases through 0.13.0. JwtService signs HS256 and uses verifyWith and parseSignedClaims without JWE decryption. Compressed JWE handling appears unlikely here. Retain header limits, avoid enabling JWE and monitor releases.

## Verification and reproduction

Maven 3.9.16 from backend, Docker running. Commands in execution order. Use separate source copies for the checkpoint and final POM when reproducing. Set JAVA_HOME to JDK 21 for final verification.

```powershell
# Checkpoint backend, default JDK 25.0.4.1 compiling for 21
mvn.cmd -B -ntp dependency:tree '-DoutputFile=target/before.tree' package
# Intermediate Boot + Commons Lang, JDK 21
mvn.cmd -B -ntp dependency:tree '-DoutputFile=target/managed.tree' package
# Final JDK 21, also ran package from an isolated copy of src and pom.xml
mvn.cmd -B -ntp dependency:tree '-DoutputFile=target/after.tree'
mvn.cmd -B -ntp package
```

- Baseline passed 19/19. Intermediate tree resolved but Surefire failed to load MySqlMigrationIntegrationTests before testing. Cause undetermined. Both fresh and in-place final builds passed 19/19, zero errors, failures or skips. No test workaround applied.
- Each passing run included one Docker MySQL 8.4 migration test, four JWT, six setup/auth, three RBAC, four environment and one context test. Connector/J moved from 9.4.0 to 9.7.0. Flyway 11.7.2 still warns that its tested MySQL range ends at 8.1. Migration success does not establish full database compatibility. Remaining application integration tests use H2. Mockito warned about dynamic agent loading.
- From frontend using existing dependencies, `npm.cmd test` passed 20/20 in six files, `npm.cmd run lint` and `npm.cmd run build` passed. `npm.cmd audit --omit=dev` returned zero. `npm.cmd audit` exited 1 with two high development findings via jsdom and parse5 ([GHSA-wp8c-jm64-5g84](https://github.com/advisories/GHSA-wp8c-jm64-5g84)). No frontend changes.

### OSV method

| Tree | Packages matched / checked | Compile IDs | Runtime IDs | Test IDs | Distinct IDs |
| --- | ---: | ---: | ---: | ---: | ---: |
| Checkpoint, reproduced | 21 / 126 | 80 | 1 | 2 | 83 |
| Final | 8 / 126 | 9 | 1 | 0 | 10 |

Both trees contain 67 compile, 16 runtime and 43 test JARs. All final IDs were present at baseline, 73 disappeared. This checks Maven project dependencies only. Plugins, images, JDK and exploitability are outside these counts. OSV data can change.

Save this PowerShell block as `target/audit.ps1` in each backend copy after tree generation. Run `& ([scriptblock]::Create((Get-Content target/audit.ps1 -Raw))) after` or substitute `before` or `managed`. Confirm 126 parsed coordinates for these trees. The parser targets their unclassified JAR format. For each returned ID, inspect `Invoke-RestMethod "https://api.osv.dev/v1/vulns/$id"` for database_specific.severity and affected package ranges. Check enterprise availability separately against vendor advisories.

```powershell
param($name)
$ErrorActionPreference='Stop'
$deps=@(Get-Content "target/$name.tree" | ForEach-Object {
 if($_ -match '([\w.-]+:[\w.-]+):jar:([^: ]+):(compile|runtime|test|provided)\s*$'){
 [pscustomobject]@{package=@{ecosystem='Maven';name=$Matches[1]};version=$Matches[2];scope=$Matches[3]}
 }})
if($deps.Count -lt 100){throw 'Incomplete tree'}
$body=@{queries=@($deps|Select-Object package,version)}|ConvertTo-Json -Depth 5 -Compress
$r=Invoke-RestMethod -Method Post -Uri https://api.osv.dev/v1/querybatch -ContentType application/json -Body $body
if($r.results.Count -ne $deps.Count -or ($r.results|Where-Object next_page_token)){throw 'Incomplete response'}
$rows=for($i=0;$i -lt $deps.Count;$i++){
 $d=$deps[$i]
 [pscustomobject]@{artifact=$d.package.name;version=$d.version;scope=$d.scope;ids=($r.results[$i].vulns.id -join ',')}
}
$rows|Export-Csv "target/$name.csv" -NoTypeInformation
$rows.Count; ($rows|Where-Object ids).Count; ($r.results.vulns.id|Sort-Object -Unique).Count
$rows|Where-Object ids|ForEach-Object {$_.artifact.Split(':')[1]+' '+$_.version+' '+$_.ids}
```

## Handoff

Local changes only, unstaged. No commit or push. Obtain approval before publishing. Prioritize a supported Spring maintenance path (enterprise 3.5 or separately authorized major migration), confirm residual applicability and monitor JJWT. For Phase 2B, evaluate a compatible jsdom / parse5 fix against the project's Node version, then rerun clean installation, tests, lint, build and both audits. Keep Phase 2 sign-off pending.

## Phase 2B — Frontend dependency security remediation

**READY FOR REVIEW · 2026-12-29** on `development/phase-2-finalization` at `ff5b9207c55de8654ad0abaa3640bc23de172cbf`. The supplied Phase 2B order follows the Phase 2A work recorded above. Overall security sign-off remains pending.

### Finding and decision

The development path was frontend → jsdom 25.0.1 → parse5 7.3.0 → entities 6.0.1. Vitest 4.1.12 shares the same jsdom via an optional peer. npm counted the vulnerable parser and its parent separately. [GHSA-wp8c-jm64-5g84 / CVE-2026-133245](https://github.com/advisories/GHSA-wp8c-jm64-5g84) describes a high-severity denial of service on malformed surrogate input in parse5 >=7.0.0 and <8.1.1. npm flagged jsdom 20.0.0 through 27.0.0 through that dependency. No additional findings appeared. Neither package was in the production audit.

| Dependency | Baseline | Final | Reason |
| --- | --- | --- | --- |
| jsdom | 25.0.1 | 25.0.1 | Retain current DOM environment |
| parse5 | 7.3.0 | 8.1.1 | [First patched release](https://github.com/inikulin/parse5/releases/tag/v8.1.1) |
| entities | 6.0.1 | 9.0.0 | Required by [parse5 8.1.1](https://registry.npmjs.org/parse5/8.1.1) |

Registry review found no compatible 25.x patch or minor that accepts 8.x. jsdom 26.1.0 and 27.0.0 also select 7.x. [27.0.1](https://github.com/jsdom/jsdom/releases/tag/27.0.1) accepts 8.x but crossing two major jsdom releases would also change the [selector engine, event behavior and virtual console](https://github.com/jsdom/jsdom/releases/tag/27.0.0). npm's proposed 29.1.1 jump would be broader still.

Applied only a nested override for parse5 under `jsdom@^25.0.1` in `frontend/package.json`. npm regenerated `frontend/package-lock.json`. This report is the third changed file. No production code, test, configuration outside the manifest, Docker or backend changes.

**Compatibility boundary.** The pin exceeds [jsdom 25's declared ^7.1.2 range](https://registry.npmjs.org/jsdom/25.0.1). Compared the installed parser and HTML serializer calls against upstream jsdom 27.0.1 using its npm gitHead. The HTML parser integration was unchanged and the serializer differences affected the XML fallback. The newer parent uses the same CommonJS calls with ESM parse5 8. Node 22.13.1 supports this interop and satisfies entities >=20.19.0. Use Node 22.12+ on the 22 line. Earlier Node environments were not validated. Direct Node assertions for JSDOM document parsing, fragments, innerHTML and outerHTML passed (exit 0). This is project-level evidence, not a support guarantee from jsdom 25. Vitest accepts jsdom * and Vite 6.4.6. Testing Library React 16.3.3 accepts React 18 and DOM 10. No peer failures or framework changes.

### Verification evidence

PowerShell with Node v22.13.1 and npm 10.9.2. Numeric entries are exit codes captured after each command from frontend. The test script is `vitest run`. Sanitized JSON summaries were kept in temporary directories outside Git.

| Command | Before | After | Evidence |
| --- | ---: | ---: | --- |
| `npm.cmd ci` | 0 | 0 | 369 packages installed both times |
| `npm.cmd ls --all` | — | 0 | Valid tree |
| `npm.cmd ls jsdom parse5 --all` | 0 | 0 | Single deduplicated jsdom, patched child |
| `npm.cmd explain jsdom` | 0 | 0 | Direct dev dependency |
| `npm.cmd explain parse5` | 0 | 0 | jsdom child, final override |
| `npm.cmd test` | 0 | 0 | 20/20 in six files both times, zero skips |
| `npm.cmd run lint` | 0 | 0 | ESLint passed |
| `npm.cmd run build` | 0 | 0 | Vite production build passed |
| `npm.cmd audit` | 1 | 0 | Two high → zero |
| `npm.cmd audit --json` | 1 | 0 | High 2 → 0, all other severities zero |
| `npm.cmd audit --omit=dev` | 0 | 0 | Zero → zero |
| `npm.cmd audit --omit=dev --json` | 0 | 0 | All severities zero |
| `npm.cmd ls jsdom parse5 entities --all` | — | 0 | Confirmed final chain |

`npm.cmd pkg set "overrides.jsdom@25.parse5=8.1.1"` exited 0. Two `npm.cmd install --package-lock-only` attempts exited 1 with EOVERRIDE because the selector differed from the direct dependency range. Matching it exactly in the manifest resolved the conflict. The same lock generation command exited 0. No manual lock edits or forced fixes.

### Backend and HTTP verification

- `java -version`, `mvn.cmd -version` and `docker info --format "{{.ServerVersion}}"` each exited 0 with Java 21, Maven 3.9.16 and Docker 29.8.2. From backend, `mvn.cmd -B -ntp clean verify` exited 0. All 19 tests passed with zero errors, failures or skips, including MySqlMigrationIntegrationTests (1/1 on Docker MySQL 8.4). Flyway still warns about its tested range through 8.1.
- From root, `mvn.cmd -B -ntp -f backend/pom.xml dependency:build-classpath "-Dmdep.outputFile=$cp"` exited 0 with $cp pointing to a temporary classpath file. Used the documented test profile and an isolated H2 database. Reproduction commands below assume free ports, Java 21 and the same temporary classpath file. Run the two servers in separate terminals.

```powershell
# backend/
$env:CLASSPATH = "target/classes;" + (Get-Content $cp -Raw).Trim()
java.exe com.pulseops.PulseOpsApplication --spring.profiles.active=test '--spring.datasource.url=jdbc:h2:mem:pulse2b;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1' --spring.datasource.driver-class-name=org.h2.Driver --server.address=127.0.0.1 --server.port=8080
# frontend/
node.exe node_modules/vite/bin/vite.js --host 127.0.0.1 --port 5173 --strictPort
```

HTTP harness exited 0. PowerShell GETs on 127.0.0.1 returned actuator health UP on 8080 and frontend / HTTP 200 on 5173. Both direct and proxied GET /api/v1/system/status returned 200, setupRequired true and registrationEnabled false. Anonymous /api/v1/auth/me and /api/v1/users returned 401 on both ports. Only these two temporary processes were stopped in finally. No administrator or persistent data created. No browser E2E or production database smoke test.

### Integrity and handoff

Preflight ran `git branch --show-current`, `git status --short --branch`, `git rev-parse HEAD`, `git fetch origin`, `git rev-list --left-right --count HEAD...origin/development/phase-2-finalization`, `git merge-base --is-ancestor ff5b9207c55de8654ad0abaa3640bc23de172cbf HEAD`, `node --version` and `npm.cmd --version` successfully. Branch synchronized 0/0. Only the local npm configuration was untracked.

Final checks used `git status --short --branch`, `git diff --stat`, `git diff --check`, `git diff -- frontend/package.json frontend/package-lock.json`, `git diff --name-only` and `git diff --cached --name-only`. Three intended unstaged modifications, no staged files. Only line-ending conversion warnings. No generated output, credentials or audit evidence in the diff. Local main, origin/main and remote main stayed at `257642189e9a18884734ddb1224e0c0e907dc0c9`. The untracked frontend/.npmrc SHA-256 matched preflight. No commit or push.

Review the scoped pin and approve publication separately. Track removal when a parent with native patched-parser support is approved. Next, reassess the ten Phase 2A backend advisory matches and Spring support options. This work did not resolve or re-audit those backend matches.
