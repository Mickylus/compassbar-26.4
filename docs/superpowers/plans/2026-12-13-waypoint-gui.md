# Waypoint GUI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Thin compass bar, 12 tintable waypoint icons, and a B-key GUI to add / edit / delete / share waypoints.

**Architecture:** Pure logic (chat text, coordinate parsing, icon lookup) lives in plain classes covered by JUnit. Screens extend vanilla `Screen`, use vanilla `EditBox` for text and a custom `CompassButton` (extends `AbstractButton`) drawn with mod sprites. `WaypointManager` stays the single owner of the list and the JSON file.

**Tech Stack:** Java 25, Fabric Loader 0.20.1, Fabric API 0.169.3+26.4, Minecraft 26.4 (mojmap, retained-mode GUI), Gson 2.14, JUnit 5.

**Spec:** `docs/superpowers/specs/2026-12-13-waypoint-gui-design.md`

## Global Constraints
- Client only; no server code paths.
- Sprites 9×9 in the user's palette: outline `#1b1b1b`, `#ffffff`, `#c6c6c6`, `#8e8e8e`, light from top-left; tint by multiplying (white = base look).
- Colours: DB32 palette, 32 entries, order as in `WaypointColors.PALETTE`.
- Chat format exactly `Name: x | y | z`.
- Only key: B (`key.compassbar.open_waypoints`); N and G removed.
- Old JSON files (no `icon` field) must load; missing icon → `diamond`.
- Every UI string translatable, `en_us` + `it_it`.

## Review Focus
- Coordinate field with `-`, empty, `+5`, `1e3`, or > 30 000 000 → field red, Save disabled; `-340` accepted.
- Name empty or only spaces → falls back to the generated "Waypoint N" on save.
- Name longer than 32 chars → EditBox caps at 32 (chat line stays under 256).
- More waypoints than fit → wheel scrolls, delete of last row clamps scroll offset.
- Delete confirm state resets when another row's delete is pressed or list scrolls.

---

### Task 1: Pure logic + tests
**Files:** Create `WaypointIcon.java`, `WaypointColors.java`, `WaypointText.java`; modify `Waypoint.java` (add `String icon` last component, `iconOrDefault()`); modify `build.gradle` (JUnit 5); Test `src/test/java/net/mickylus/compassbar/WaypointTextTest.java`, `WaypointIconTest.java`.

**Produces:**
- `enum WaypointIcon { DIAMOND, STAR, SKULL, FLAG, BED, PICKAXE, TREE, PORTAL, CHEST, SWORD, MOUNTAIN, HEART; String id(); Identifier sprite(); static WaypointIcon byId(String) }` — `byId(null|unknown)` → `DIAMOND`; sprite `compassbar:hud/icons/<id>`.
- `WaypointColors.PALETTE : int[32]` (moved from `WaypointColorScreen`).
- `WaypointText.shareMessage(Waypoint) : String`, `WaypointText.parseCoordinate(String) : OptionalInt` (trimmed, optional leading `-`, digits only, |v| ≤ 30 000 000).

- [ ] Tests: `shareMessage(new Waypoint("Base",120,64,-340,"minecraft:overworld",0xFFFFFF,"bed"))` → `"Base: 120 | 64 | -340"`; `parseCoordinate("-340")` → 340 negated; `""`, `"-"`, `"+5"`, `"1e3"`, `"30000001"` → empty; `" 12 "` → 12; `byId(null)` and `byId("nope")` → `DIAMOND`; `byId("skull")` → `SKULL`.
- [ ] Run `gradlew test` → fail, implement, run → pass.

### Task 2: Sprites + thin bar
**Files:** scratch `make-sprites.ps1` extended; Create 12 PNGs in `textures/gui/sprites/hud/icons/`, `widget/button*.png` (+ nine-slice mcmeta), `widget/icon_edit|icon_chat|icon_delete.png`, `panel.png` (+ mcmeta); replace `hud/bar_background.png` with 16×5 (+ mcmeta border 1); delete `hud/waypoint.png`.
- [ ] `CompassBarHud`: band at `BAR_Y+2`, height 5; letters at `BAR_Y+1`; ticks inside band; waypoint sprite from `iconOrDefault().sprite()`.
- [ ] Compile.

### Task 3: Manager API
**Files:** modify `WaypointManager.java`.
**Produces:** `add(Waypoint)`, `update(Waypoint old, Waypoint updated)`, `remove(Waypoint)`, `nextName() : String` (public), keeps `inDimension`, `currentDimension`, `load`, `unload`. Removes `addAtPlayer`, `removeNearest`, `setColor`.

### Task 4: Widgets + list screen
**Files:** Create `CompassButton.java`, `WaypointListScreen.java`; delete `WaypointColorScreen.java`; modify `CompassBarClient.java` (one key B → `mc.gui.setScreen(new WaypointListScreen())`), lang files.
- `CompassButton(int x,int y,int w,int h, Component label, Identifier iconOrNull, Consumer<CompassButton> onPress)`; `setTint(int argb)`.
- List: 6 visible rows, wheel scroll, row = icon, name, `x / y / z · d m`, buttons edit/chat/delete (delete → red "Sure?" then removes), bottom New / Close. Rebuild widgets on any change.

### Task 5: Edit screen
**Files:** Create `WaypointEditScreen.java`.
- Constructor `(Screen parent, Waypoint existingOrNull)`; fields name / X / Y / Z (`EditBox`, name max 32), "Current position", icon row (12), colour grid 2×16, Save (disabled while any coordinate invalid; invalid box text red `0xFFFF5555`), Cancel → back to parent.

### Task 6: Verify
- [ ] `gradlew clean test compileJava`, boot client, grep log for `compassbar` warnings; user tests in world.
