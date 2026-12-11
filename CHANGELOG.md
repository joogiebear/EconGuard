## 2026.50.5 - 2026-12-11

### Features
- expose young-account and flag status in the API (`4f1d0bc`)

## 2026.50.4 - 2026-12-10

### Features
- weigh a sale's price against the worth of the item sold (`6d287c9`)

### Fixes
- the young-sale alert names the item's own worth (`f395744`)
- count a sale only when price and worth are far apart (`70251a1`)

## 2026.50.3 - 2026-12-10

### Features
- alert staff when a new account is paid a large sum for priced items (`d9a2633`)

### Fixes
- check the coins of a trade less the worth of the items sold for them (`af00568`)

## 2026.50.2 - 2026-12-10

### Features
- value traded items and check the side that came out ahead (`d57982d`)

### Fixes
- price only the plain item by material, alert on unpriced items with what was paid (`c801928`)

## 2026.50.1 - 2026-12-10

### Features
- record item transfers in the ledger and show them in history and pair (`151d51d`)

### Fixes
- pair history filters money rows in SQL; note the shared ledger upgrade rule (`ab416cf`)

## 2026.50.0 - 2026-12-10

### Features
- report EcoBits pay transfers to the ledger (`a15a626`)
- report EssentialsX /pay transfers to the ledger (`f3658a8`)
- let several servers share one MySQL ledger and flag list (`5df353d`)

### Fixes
- look up a namespaced pay command under its own plugin (`813f8e1`)
- warn instead of registering the /pay reporter on an EssentialsX without the transaction event (`b765379`)
- keep ledger rows a bad row used to drop, and stop flagging offline veterans as young (#17) (`0fff063`)
- prune the ledger per player and once a day instead of with a whole-table window at startup (`049987c`)
- skip a ledger flush while the previous one is still running (`c3a5586`)
- bound cross-server checks, prune in batches and retry failed flushes (`6fe909c`)

### Documentation
- say each server needs its own database for now (`837d641`)

## 2026.41.0 - 2026-10-10

### Fixes
- check playtime for offline recipients (`a06118d`)
- keep velocity windows across a relog (`9750a00`)
- re-arm flag detection after a flag is cleared (`cbbc0a7`)

### Refactors
- read all player-facing text from config (`b3bb450`)

### Documentation
- add AGENTS.md with the suite's development standards (`a9ad220`)

## 2026.40.0 — 2026-10-03

### 🐛 Fixes
- apply every SQLite pragma, not just the first (`8efcb17`)

## 2026.39.1 — 2026-09-24

### 🐛 Fixes
- store the ledger as utf8mb4 so emoji item names save (`44dc8f5`)
- use the ISO week-year for release versions (`b887f39`)

### 📝 Documentation
- list RoyalTrade among plugins that honour the trade veto (`f48e800`)
- add MIT license (`9d157f5`)

## 2026.39.0 — 2026-09-23

### 🔧 Other
- paper-api 26.2.build.121-stable -> 26.2.build.123-stable (`c80f0a7`)

## 2026.37.0 — 2026-09-13

### 🐛 Fixes
- release at 10:00 Central or later, not exactly 10:00 (`f9176f8`)

## 2026.36.0 — 2026-09-06

### ✨ Features
- enforcement, pair inspection, and a staff join notice (`bbbdc3e`)

### ⚡ Performance
- run the query subcommands off the main thread (`a6e7325`)

### 📝 Documentation
- state the Paper 26.2-or-newer requirement (`676b0a7`)

## 2026.32.0 — 2026-08-07

### ✨ Features
- report anonymous usage stats via bStats (`9352065`)

### ⚡ Performance
- stop blocking the money-event handler on flag lookups (`9e95ac6`)

## 2026.29.1 — 2026-07-17

### 🐛 Fixes
- pass the Modrinth payload as a file, not inline (`27b57f5`)

## 2026.29.0 — 2026-07-17

### ✨ Features
- add flat reflection bridge for consumer plugins (`7503736`)

### ♻️ Refactors
- unify storage on HikariCP with SQLite default + MySQL option (`e924d0e`)
- rename core package to service for suite consistency (`141228b`)

### 📝 Documentation
- add full admin and developer README (`eceb6f3`)

