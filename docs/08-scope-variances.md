# 08 — Scope Variances

Where the **master development brief** and the **governing SoW (SOURCE-A)** ask for
different things. Nothing here is dropped silently; each item states what is being
built, what is not, and what it would take to change that.

The master brief itself sets the rule being followed (§32): "If a requirement cannot
reasonably be completed within the current implementation stage, document it
explicitly and preserve the architecture needed to complete it later."

---

## V-01 — Spare Requisition workflow — **NOT in the pilot**

**Brief §13** asks for: stock shortage → Captain raises requisition → Ship Manager
review → approve/reject/clarify → RFQ → Coordinator → supplier → quotation →
procurement → delivery → inventory update.

**SOURCE-A §7** classifies "Spare Requisition & RFQ" as **Phase 2**, and §15 states
it "is treated as Phase 2 and is out of scope for this SoW unless separately
confirmed."

**Decision:** not built in the pilot. The SoW is the contractual baseline and the
five-week plan (§14) has no week allocated to it.

**Architecture preserved:** `replacement_part` already carries
`quantity_on_hand` / `minimum_quantity`, and the shortage condition is computed and
surfaced as a `PART_SHORTAGE` alert — which is exactly the trigger a requisition
would start from. A `procurement` module slots in beside `invoice` with no change
to existing modules.

**To enable:** a Change Request under SOURCE-A §19. Estimated 1.5–2 weeks on top of
the five-week plan.

---

## V-02 — RFQ / procurement — **NOT in the pilot**

**Brief §14** asks for the full RFQ and procurement workflow, and is emphatic that
"Every action should update the correct record and audit trail."

**SOURCE-A §7:** Phase 2, same classification as V-01.

**Decision:** not built. Deliberately **no** placeholder buttons or dead screens —
the brief §32 forbids "non-functional buttons," and a disabled RFQ menu item that
does nothing would be exactly that. The feature is simply absent from the
navigation until it is in scope.

---

## V-03 — Global search / command palette — **deferred**

**Brief §6** lists a "Global command/search interface where appropriate."
**SOURCE-B §31** requires global search across permitted data.
**SOURCE-A §7** classifies "Global Search" as **Phase 2**.

**Decision:** per-module search and filtering **are** built — the data tables need
them and the dashboards are unusable without them. The cross-module command palette
(⌘K over vessels, spares, serials, requests) is deferred.

**Architecture preserved:** every list endpoint already takes a `q` parameter
resolved against indexed columns within the caller's scope. A cross-module palette
becomes a fan-out over those endpoints, not new infrastructure.

---

## V-04 — Payment settlement — **explicitly out of scope, permanently**

**Brief §15** already says not to build a fake payment gateway — correctly.
**SOURCE-A §7** marks gateway integration **Out of Scope** (not Phase 2 — a
stronger classification), and §15 confirms settlement "remains part of Seastella's
existing finance process."

**Decision:** invoices are raise → review → accept/reject/query only. No `PAID`
status, no payment reference, no settlement fields, no gateway. Their absence is
recorded in `docs/03-data-model.md` §6 so it reads as a decision rather than an
omission.

**Note:** SOURCE-B §25 describes a full payment lifecycle including `Paid` and
payment references. That is superseded — see `docs/00-source-documents.md` override 5.

---

## V-05 — "Equipment" as a serviceable asset — **corrected**

**Brief §3** states the hierarchy as Platform → Organization → Vessel → Equipment →
Spare → Service Request, and §7/§12 refer throughout to "equipment/spare status,"
"equipment screens," and equipment-level documents and reports — language inherited
from SOURCE-B/C.

**SOURCE-A §9** overrides this: Equipment is a **category** and carries no service
history; the **Spare** is the serviceable item, and it nests.

**Decision:** follow SOURCE-A. This is the single most consequential correction in
the build — treating Equipment as an asset would put running hours, service history
and maintenance on the wrong entity and break the VMP import, the dashboards and the
service-history requirement simultaneously.

**Effect on the brief's wording:** where it says "equipment," the implementation
reads "spare," except for grouping, filtering and category-level reporting — which
is precisely what SOURCE-A §9.2 reserves the category for. The "Equipment PDF
Report" (brief §18) becomes a per-spare report with category rollups.

---

## V-06 — Chief Engineer — **excluded from the pilot, as the brief requires**

Agreement, recorded for completeness. **Brief §2** requires Chief Engineer not be
merged into the core six. **SOURCE-A §5** defers it to Phase 2. **SOURCE-B §5.5**
describes it as a full actor — superseded.

`CHIEF_ENGINEER` exists in the role catalogue with `enabled = false` so Phase 2
needs no migration, and test **S-16** asserts that provisioning one fails.

---

## V-07 — Automated Troubleshooting Assistant is rule-based, not AI

**Brief §11** describes the assistant's behaviour without specifying the mechanism.

**SOURCE-A §13/§15** specify a **configurable rule engine** ("so Seastella can add
new Spare/problem combinations without code changes"), and place "AI-Assisted Chat"
in **Phase 2** (§7). §16 makes Seastella responsible for supplying the checklist
content.

**Decision:** a rule engine over authorable content, exactly as specified. Every
behaviour the brief §11 lists — identify the spare, identify the problem, guided
checks, capture responses, determine resolution, escalate, preserve the interaction
— is delivered by it.

**Dependency worth flagging:** SOURCE-A §16 makes the troubleshooting content a
*client* deliverable. Until Seastella supplies it, the assistant runs on seeded
demo content for the pilot spare categories. The engine is complete; the content is
not ours to invent. SOURCE-A §17 also asks Seastella to confirm whether to configure
all categories in §9.4 or a priority subset.

---

## V-08 — Live Agent Chat is human-to-human

**Brief §10** asks for a WhatsApp-style communication system, and §10 also lists
"Automated troubleshooting messages" and "Human-agent messages" in one thread —
consistent with the SoW.

**SOURCE-A §7:** "Human-to-human for the pilot — **not an AI-driven chatbot**."

**Decision:** built as specified — Captain ↔ Service Coordinator, real-time,
full transcript persisted against the request. The WhatsApp-style presentation the
brief asks for is the *interface* over that conversation; the assistant, the humans
and system events share one message stream so the history is continuous. No AI
participant.

---

## V-09 — Six dashboards vs the SoW's five

**Brief §7** requires six role-specific dashboards.

**SOURCE-A §8** details five (Technical Head, Ship Manager, Captain, Service
Coordinator, Platform Admin) — but §5's role table marks the Service Engineer
"✓ (view)," so a sixth surface is in scope, just not itemised.

**Decision:** six are built. The Service Engineer's is a **job-execution
workspace** (brief §7.6) rather than an analytics dashboard, which matches both the
brief and the "(view)" qualifier. No conflict in substance.

---

## V-10 — Replacement-part stock is view-only in the MVP

**Brief §12** asks for full spare stock management with shortage alerts.

**SOURCE-A §7** scopes "Replacement Parts Inventory" as **view-only** for the MVP:
"Stock levels and below-minimum flag."

**Decision:** stock levels and the below-minimum flag are displayed and alerted on;
the editing workflow (goods-in, adjustments, stock takes) is deferred, since without
V-01's requisition flow there is no approved process for it to feed. Quantities
arrive via the VMP master-data import, which **is** in scope.

**Amended 19 Sep 2026 — stock takes are now in.** A shortage alert that can only
ever be triggered by an import is not an alert; the quantity has to be able to
change on board for `SPR-14` to mean anything. The Captain therefore records a
**count** (what is on the shelf now), and the Technical Head sets the minimum to
hold. That is the whole of it. Goods-in, issue-against-a-job and requisition
remain deferred with V-01: they are the parts of stock management that need an
approved process behind them, and nothing here creates one.

---

## V-11 — Software currency uses green and red, which §7 reserves

**Client request (video feedback, 29 September 2026):** on a vessel's equipment
list, "there should be one column here for software status and it should write
whether it is like green or red" — green where the unit is on the latest release,
red where it is behind.

**SOURCE-A §7** reserves green / yellow / orange / red for **maintenance due
status** and nothing else. The design system holds that line deliberately:
criticality was given plum (`--c-critical`) rather than reuse the reserved four,
and `status.ts` says of `DUE_COLOUR` that it is "never used for anything that is
not a due status."

**Decision:** built as the client asked, in green and red, with three things done
to stop the two columns being confused for one another:

1. **Its own tokens.** `--c-software-current` / `--c-software-outdated` are not
   aliases of `--c-normal` / `--c-overdue`. They are close in hue but separately
   defined, so changing the maintenance palette cannot silently restyle this, and
   the reservation in `DUE_COLOUR` is still literally true.
2. **Its own glyphs.** The due-status chips use dot / half / triangle / square;
   the software chips use a tick and an up-arrow. Colour is not carrying the
   meaning on its own, which is the accessibility requirement behind §7 in the
   first place — these lists reach class surveyors on paper.
3. **Its own words.** "Up to date" and "Update due", never "Normal" or "Overdue".

**The residual risk, for the client to accept or reject:** a superintendent
scanning a printed equipment list sees red in two columns meaning two different
things. The shapes and headings distinguish them; the colour alone does not. If
that is not acceptable, the alternative is to give software currency a fifth hue
outside the reserved set — a one-line token change, no structural work.

---

## V-12 — Due-status bands widened to 60/15, and orange retired

**Client request (video feedback, 29 September 2026):** "If due date is in 60
Days — Yellow, and one email/SMS/App notification. If due date is in 15 Days —
Red, and one email/SMS/App notification."

**SOURCE-A §11** publishes a tighter table: more than 15 days Normal, 10–15
Approaching (yellow), 1–9 Urgent (orange), due today Due (red), past due
Overdue (red).

**Decision:** built as the client asked. The platform default bands are now
Normal above 60 days, Approaching 16–60, Urgent 1–15, Due today, Overdue past
(`V36__bands_60_15.sql`). The reasoning is sound and worth recording: parts for
a marine overhaul are ordered weeks ahead and a yard slot further ahead still,
so a first warning at 15 days and a red at 9 arrives after the point where a
superintendent could still act on it.

Two consequences follow, both deliberate:

1. **Orange is retired.** The client's escalation has two steps, not three. A
   third colour between them would be the platform inventing a distinction
   nobody downstream acts on differently. `DueStatus.URGENT` is now red and
   shares `--c-overdue`; it keeps its triangle, so Urgent, Due and Overdue are
   still three distinguishable states on paper and in greyscale. In a chart
   the three are separated by fill — solid, striped, and a lighter wash — not
   by hue. `--c-urgent` survives under its old name as the ordinary warning
   orange for tiles and meters, and is no longer a reserved status colour.
2. **These are defaults, not constants.** The Maintenance bands page still
   configures them per platform and per organization, and an organization that
   had already set its own bands is untouched by the migration.

**The residual risk, for the client to accept or reject:** three bands now share
red, so "red" alone no longer distinguishes *approaching its deadline* from
*past it*. The label and shape do. If the client wants those separated by colour
again, the middle band can take a distinct hue outside the reserved set — a
token change, no structural work.

---

## V-13 — Equipment expiry dates are banded and alerted like service dates

**Client request (video feedback, 29 September 2026):** equipment carries due
dates of its own, and "those should also come in colour."

**SOURCE-A** treats `spare.expiration_date` as a recorded fact. It is shown on
the equipment record and nothing watches it — no colour, no reminder. It is a
different clock from the service cycle: the day a unit stops being fit for use
whatever its service history says, such as a life-limited battery, a hydrostatic
release or a liferaft bottle. Servicing does not move it; only replacement or
re-certification does, and both take weeks to arrange.

**Decision:** built as the client asked, on the **same** ladder rather than a
parallel one.

1. **One engine.** The expiry date is banded by
   `MaintenanceStatusEngine.classify`, the same call that bands a service date.
   A yellow expiry and a yellow service therefore mean the same number of days
   and move together when the Platform Admin changes the bands. Deriving it in
   the browser would have been a second answer to the same question.
2. **Its own column.** "Service due" and "Expires" are separate columns on the
   vessel equipment list, because a unit can be freshly serviced and three weeks
   from expiry — the case a single worst-of chip would hide. The expiry chip
   leads with the date rather than the band word, since "12 Nov 2026" in yellow
   is actionable where "Approaching" is not.
3. **Its own reminders.** A nightly sweep announces one notice at 60 days and
   one at 15 (`EquipmentExpiryMonitor`, `V37__equipment_expiry_alerts.sql`),
   remembering the last threshold announced per unit so a date three months out
   does not alert every night for ninety nights. Correcting the date frees the
   unit to announce against the new one. Recipients are the Captain, Ship
   Manager and Technical Head — the same people an expiring certificate reaches,
   because it is the same problem by a different route.

**Channel limitation, for the client to note:** the notices go out **in-app and
by email**. This platform has no SMS channel — `NotificationDelivery` defines
`EMAIL` only — and adding one needs a paid SMS gateway account and a per-message
budget, neither of which is in the current scope. See the open item below.

---

## V-14 — Outdated software raises an alert, not just a colour

**Client request (video, 29 September 2026)** asked only for a **column**: "one
column here for software status and it should write whether it is like green or
red". That was built as V-11. The alert is a later addition, asked for once the
column was seen working.

**Decision:** built, as one alert per unit — the option the client chose over a
per-vessel digest, having been shown that uploading one new master sheet can
make forty units outdated in the same second.

Two things carry that decision without it becoming noise:

1. **Once per gap, not once per night.** `software_alert_state` remembers both
   versions announced, so a unit is reported when it *falls* behind and then
   stays quiet. It speaks again when the gap changes — the sheet moving to a
   newer release, or the vessel flashing a version that is still not current —
   because each is a different thing the office would want to know. Remembering
   only "already told them" would silence both.
2. **The first sheet is a backlog, not news.** The first sweep after a quiet
   start records what it finds without announcing it, the same reasoning as the
   alert toasts staying silent on the backlog at sign-in. Verified on the demo
   fleet: the first sweep recorded 71 units silently, and only the 13 whose gap
   then changed were announced.

Only OUTDATED is announced. A unit *ahead* of the sheet is a stale sheet and
belongs to whoever maintains it, not to the vessel; a unit with no version
recorded is an empty cell, not a finding.

**The residual risk, for the client to accept or reject:** one alert per unit
means a manufacturer shipping a fleet-wide release still produces one message
per affected unit. If that proves too much in service, the per-vessel digest is
a change to the fanout alone — the sweep and its bookmark stay as they are.

---

## V-15 — WhatsApp as a third alert channel

**Client request (October 2026):** urgent alerts on WhatsApp as well as in the
app and by email. SoW §7 commits in-app and email only, and §16 makes any
messaging provider's costs the client's, so this is a **Change Request** under
§19.

**Decision:** built ahead of the client's Meta account, switched off by the
absence of its two values, so the only work left when the account arrives is
configuration (`docs/09-deployment.md` §5a).

- **Provider:** Meta's own WhatsApp Cloud API, no reseller. The client's Meta
  Business account, the client's number, Meta's per-message price billed to the
  client directly.
- **Consent is the person's own.** Each user adds their own number with an
  explicit "I agree" (Meta forbids messaging anyone who has not opted in; the
  time of consent is stored). An administrator cannot add a number for someone.
- **What the client controls:** which alerts go to WhatsApp and to which roles
  (a WhatsApp switch on every alert rule), one switch for all WhatsApp alerts,
  which approved template each alert uses, and a test message to one's own
  phone.
- **Red only for colour-banded alerts.** Maintenance and expiry alerts reach
  WhatsApp only at 15 days or less, due or overdue; the 60-day yellow notice
  stays in-app and email. A phone that buzzes for planning prompts teaches
  people to ignore the one that matters.
- **Suggested starting set:** request raised, invoice raised and request
  completed (Ship Manager), engineer assigned (Engineer), maintenance and
  equipment expiry in the red (Captain, Ship Manager, Technical Head).

**What WhatsApp itself does not allow,** to set expectations: free text (every
message is a Meta-approved template), messaging anyone without opt-in, replies
that act in the app (alerts are one-way), promotional wording inside alerts,
and a sending number that is still on the ordinary WhatsApp app.

---

## V-16 — SBMC certificate, QM-F11 pre-survey form, and vessel pages for the Platform Admin

**Client request:** developer brief "SBMC, Pre-Survey Form & Admin Vessel
Details" (27 Oct 2026). Not in the SoW: §7 lists four PDF reports and
document *upload*, not documents the platform issues; §17 asked for
statutory formats before scope freeze and none were supplied. A **Change
Request** under §19.

**Built:**

- **Vessel pages.** The Platform Admin opens every vessel (Organizations →
  organization → vessel, or the new Vessels list); a Service Coordinator opens
  the vessels of the organizations they serve; a Technical Head's vessel name
  now opens the same page. Particulars, health, equipment register, SBMC
  history, pre-survey forms, documents and the vessel's activity. Edit vessel
  for Platform Admin and own-fleet Technical Head. The equipment register
  moved to `/fleet/vessels/{id}/equipment`; read-only for the coordinator.
- **SBMC** (Platform Admin only; 403 for everyone else). Printed on the
  client's own `SBMC- SAMPLE.pdf` with only its placeholders removed, values on
  the sample's baselines in fonts of the same widths (overlay against the
  sample: under 1 pixel). Numbered `TM-<year>-<0001>` under a row lock;
  a new one supersedes the last; revoke needs a reason; nothing is deleted.
  Filed in Vessel documents as a certificate, so the existing "certificate
  expiring" alert covers it (90/30/7/0 days).
- **QM-F11 pre-survey form** (Platform Admin; coordinator for served
  organizations - 403 outside them). The client's fillable PDF supplies every
  field's position; equipment is matched by name within its VMP block, so
  both the client-sheet numbering (VDR 11, parts 11.1-11.4) and the standard
  fit (VDR 11.1) read correctly. Missing values amber in the preview; typed
  values change that form only and are audited. Status Good / Not Good from
  overdue items, expired parts and open requests, overridable.
- **Service history types** Service / Replacement / Gyro sphere replacement,
  so the form's "Last SSD replacement" and "Sphere" have a source.

**Open questions in the brief, answered with defaults (each a one-line change):**

| Question | Default chosen |
|---|---|
| Certificate number format | `TM-2026-0001`, per year, never reused - confirmed by the client |
| Expiry rule | Issue date + 1 year + 1 day, as the sample runs; editable in the preview - confirmed by the client |
| Block SBMC when equipment is overdue? | Not blocked |
| Who downloads issued SBMCs | Admin and coordinator from the certificate list; every role that sees the vessel's documents sees the filed copy |
| Owner differs from manager | Defaults to the organization; editable in the preview |
| Date format on the form | Full date, `30 Apr 2036` - the client's choice, 28 Oct 2026 (`seastella.pre-survey.date-format`) |
| Vessel names already starting "MV" | Printed once: "MV. KESTREL TRADER", not "MV. MV ..." |

## V-17 — The annual survey's grace period (orange)

**Client request, Dec 2026.** The calendar rule is always the yearly survey (it
starts from the "last annual service" date, next due one year later). It is now
coloured by the issuing authority's window instead of the 60/15-day bands of
V-12:

| When | Colour | Status |
|---|---|---|
| More than 3 months before the due date | green | Normal |
| Within the 3 months before it | yellow | Approaching |
| From the due date to 3 months after (the authority's grace period) | **orange** | **Grace period** (new, `GRACE`) |
| After that | red | Overdue |

Months are calendar months. Running-hour services and a unit's own expiry date
keep the configurable bands; the Maintenance bands page says so. "Overdue"
everywhere (KPIs, lists, reports, the pre-survey form) now means red only, and
each dashboard shows the orange ones beside it. A survey entering its grace
period alerts by in-app, email and WhatsApp: the certificate has expired that
day. Orange is a status colour again (V-12 had retired it).

On the first startup after this change, surveys due 61-90 days out turn yellow
for the first time and raise one "approaching" alert each; surveys 1-90 days
past due turn from red to orange and raise nothing.

---

## Summary

| ID | Item | Brief | SoW | Building? |
|---|---|---|---|---|
| V-01 | Spare requisition | required | Phase 2 | ✗ architecture preserved |
| V-02 | RFQ / procurement | required | Phase 2 | ✗ architecture preserved |
| V-03 | Global search palette | requested | Phase 2 | ◐ per-module only |
| V-04 | Payment settlement | excluded | out of scope | ✗ by agreement |
| V-05 | Equipment as asset | implied | corrected | ✓ per SoW (Spare) |
| V-06 | Chief Engineer | excluded | Phase 2 | ✗ by agreement |
| V-07 | AI troubleshooting | unspecified | rule-based | ✓ rule engine |
| V-08 | AI chat | not asked | Phase 2 | ✓ human-to-human |
| V-09 | Six dashboards | required | 5 + 1 view | ✓ six |
| V-10 | Stock management | required | view-only | ◐ counts + alerts |
| V-11 | Software status colours | client asked | §7 reserves them | ✓ own tokens + glyphs |
| V-12 | 60/15 bands, orange retired | client asked | §11 says 15/10/9 | ✓ defaults moved, configurable |
| V-13 | Equipment expiry banded + alerted | client asked | recorded, unwatched | ✓ same engine, own column |
| V-14 | Outdated software raises an alert | client asked | column only | ✓ once per gap, per unit |
| V-15 | WhatsApp alerts | client asked | in-app + email only | ✓ built, waits for the client's Meta account |
| V-16 | SBMC, QM-F11 pre-survey form, admin vessel pages | client brief 27 Oct | not in SoW | ✓ on the client's own templates |
| V-17 | Annual survey grace period (orange) | client asked Dec 2026 | §7 bands | ✓ fixed 3-month window |

**V-01 and V-02 are the two that remove committed brief scope.** They are the items
to confirm before scope freeze: either accept the SoW's Phase-2 classification, or
raise a Change Request under SOURCE-A §19 and extend the timeline accordingly.

**Open item OI-14 — SMS notifications.** The client has twice asked for
"email/SMS/App" notification. In-app and email are built and working. **SMS is
not built and cannot be without a decision from the client:** it needs a gateway
account (Twilio, MSG91, Gupshup or similar), DLT registration for Indian
recipients, and a per-message budget. The notification layer is ready for it —
`NotificationDelivery` is keyed by channel (`EMAIL`, and now `WHATSAPP` - V-15),
so an `SMS` channel is an added delivery row and a sender, not a redesign. Estimate
once a provider is chosen.
