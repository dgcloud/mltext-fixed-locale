# mltext-fixed-locale

Alfresco repository add-on (ACS 23+, tested on 25.3) that locks the stock `MLPropertyInterceptor`
to a **fixed locale**: every `d:mltext` property (e.g. `cm:title`, `cm:description`) is always read from
and written to the same locale entry, regardless of the caller's content locale / `Accept-Language`.

While active, the interceptor is also forced **non ML-aware**, so Share, REST and scripts always see a
single plain value instead of the whole `MLText` (translations are no longer shown or edited).

## How it works
The bean `mlPropertyInterceptor` (defined in `alfresco/node-services-context.xml`) is overridden with
`FixedLocaleMLPropertyInterceptor`, a subclass that wraps `invoke()`: it sets the thread's content locale
to the fixed one, disables ML-awareness, calls the stock logic, and restores both in a `finally`.

## Configuration (`alfresco-global.properties`)

| Property | Default | Meaning |
|---|---|---|
| `mltext.fixedLocale.enabled` | `false` | Opt-in. When `false`, stock behaviour. |
| `mltext.fixedLocale.value` | `pt_BR` | Locale to use. Empty/invalid fails at startup when enabled. |

## Install
```
mvn clean install
```
Add the jar as a dependency of your repo module (or drop it into `WEB-INF/lib` / `modules/platform`):

```xml
<dependency>
    <groupId>br.com.dgcloud</groupId>
    <artifactId>mltext-fixed-locale</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Limitations
- Values already stored under other locales are **not migrated**; reads use the stock closest-locale lookup
  if the fixed locale entry is absent.
- Only the public `NodeService` chain is affected.
- `docs/mltext-valores-divergentes.sql` lists nodes whose `d:mltext` values differ per locale (PostgreSQL,
  read-only) — run it before enabling in an existing repository.

## Verified behaviour
Checked on ACS 25.3 (REST API and Share, disabled → enabled → disabled): enabled, the same value is read
for any `Accept-Language`, and only one locale row is stored per property.

License: Apache-2.0.
