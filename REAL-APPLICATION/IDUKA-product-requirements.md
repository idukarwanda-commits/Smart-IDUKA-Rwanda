# Feature Specification: IDUKA Advanced Shop Management for Umucuruzi

**Created**: 2026-12-01  
**Status**: Draft for community validation  
**Input**: Build a high-capability shop management system for Rwandan Umucuruzi that automates routine management, accounting, stock accountability, and practical business guidance without requiring the owner to act as a cashier, accountant, or system administrator.

## Scope Baseline

- **Discovery method**: User's product vision and review of the current Smart-IDUKA backend capabilities.
- **Total capability areas identified**: 10.
- **Items in scope**: 10. The specification covers the end-to-end owner experience, including capabilities already started in the backend and future product requirements.
- **Current baseline**: The backend now includes email/password owner registration, a Rwanda-default shop profile, and shop-scoped access for products, stock history, sales, customer loans, payments, and analytics. It also includes product image URLs, stock adjustments, low-stock reporting, and basic inventory/loan analytics.
- **Important distinction**: Requirements below describe the intended product. They are not a claim that every capability has already been implemented or verified.
- **Capability areas**: Rwanda-first setup and language; products; inventory and purchasing; sales and payments; customer credit; expenses and records; analytics and recommendations; owner accountability; low-connectivity operation; growth and integrations.

## Product Vision

IDUKA is intended to be a comprehensive shop operating system for Umucuruzi, not just an inventory tracker or a basic cashbook. It should connect sales, stock, customer credit, payments, expenses, purchasing, accountability, and business insights so the owner can understand and control the whole shop from one system.

The system should be powerful behind the scenes and simple in daily use. A small shop owner must be able to start with only the essentials, while a growing or high-volume shop can enable advanced purchasing, multi-location operations, and deeper reporting without replacing the system. IDUKA should keep accurate records as normal shop work happens, explain what needs attention in everyday language, and help the owner make better decisions. It should not require the owner to manage accounting roles, configure a complicated business process, or trust unexplained automated decisions.

The owner remains in control of consequential actions. IDUKA may calculate, reconcile, alert, and recommend automatically; it must explain its reasoning and request owner confirmation before actions that spend money, change prices, issue credit, write off debt, or submit official filings.

## Scope and Release Priorities

### P1 - Essential owner-ready product

- Owner onboarding and Rwanda-specific defaults.
- Simple products, stock, sales, payments, customer balances, and expenses.
- Accurate daily summary, explainable low-stock alerts, and basic reports.
- Trustworthy history, backups, privacy controls, and safe operation with intermittent connectivity.

### P2 - Stronger shop operations

- Suppliers and purchase orders, barcode workflows, customer reminders, cash reconciliation, richer forecasting, and multi-branch support.
- High-volume product and transaction handling for shops that grow beyond a small single-location operation.
- Kinyarwanda and English at launch; French and Swahili localization as community-tested follow-on language packs.
- Optional integrations only after partner access, reliability, and applicable Rwanda requirements are verified.

### Out of scope until validated

- Mandatory staff roles or an accountant/cashier workflow.
- Unreviewed AI actions that change prices, order stock, issue or forgive credit, transfer funds, or submit filings.
- Claims of tax, fiscal-receipt, or e-invoicing compliance without confirmation from the relevant Rwandan authority and an approved integration.

## User Scenarios & Testing

### User Story 1 - Know how the shop is doing today (Priority: P1)

As a shop owner, I want one clear daily view of sales, money received, expenses, stock warnings, and unpaid customer balances so I know what needs attention without doing accounting by hand.

**Why this priority**: A useful daily answer is the core promise of an owner-first shop assistant.

**Independent Test**: Seed a shop with products, sales, one expense, one unpaid loan, and one low-stock item. Confirm the owner can understand the day's position and open each supporting record.

**Acceptance Scenarios**:

1. **Given** a shop with recorded activity today, **When** the owner opens the daily view, **Then** it shows sales, payments by method, expenses, customer credit outstanding, and low-stock warnings with links to their source records.
2. **Given** there is no activity in one category, **When** the owner views the daily summary, **Then** that category is clearly shown as zero or “no activity,” not omitted or represented as an error.
3. **Given** IDUKA shows an estimated profit figure, **When** the owner opens its explanation, **Then** the system distinguishes recorded profit from estimates and identifies the sales, costs, discounts, refunds, and expenses used.

### User Story 2 - Complete an everyday sale quickly (Priority: P1)

As an owner serving a customer, I want to record a sale and how it was paid in a few simple steps so that money and stock stay aligned.

**Why this priority**: Sales are the most frequent source of stock and financial records.

**Independent Test**: Sell multiple products using cash and mobile money; verify the sale total, payment records, receipt, and remaining stock.

**Acceptance Scenarios**:

1. **Given** the selected products are in stock, **When** the owner completes a sale, **Then** IDUKA calculates the total, records the sale and payment details, and reduces stock exactly once.
2. **Given** a product does not have enough stock, **When** the owner tries to sell more than is available, **Then** IDUKA explains the shortage and does not create a partial sale.
3. **Given** the customer pays only part of the total, **When** the owner records the payment, **Then** IDUKA shows the remaining balance and does not mislabel the sale as paid.
4. **Given** an offline sale is saved, **When** connectivity returns, **Then** the sale synchronizes once and the owner can see whether it is pending or synchronized.

### User Story 3 - Know what to restock and why (Priority: P1)

As an owner, I want IDUKA to track stock automatically and warn me before a product is likely to run out so I can avoid lost sales without repeatedly counting everything.

**Why this priority**: Stock loss and missed sales directly affect a shop's ability to serve its community.

**Independent Test**: Receive stock, sell products, make a documented adjustment, and compare the resulting on-hand quantities and movement history.

**Acceptance Scenarios**:

1. **Given** a sale, purchase receipt, return, or adjustment is recorded, **When** stock changes, **Then** the new on-hand quantity and a dated reasoned movement record are available.
2. **Given** a product reaches its owner-defined minimum, **When** the daily view is opened, **Then** it identifies the product, current stock, minimum, and an understandable restock suggestion.
3. **Given** there is insufficient sales history for a forecast, **When** IDUKA presents a restock warning, **Then** it labels the warning as a simple threshold alert rather than a confident prediction.

### User Story 4 - Give and collect customer credit responsibly (Priority: P1)

As an owner who sells on credit, I want a clear customer balance and payment history so I can follow up fairly and avoid forgotten debts.

**Why this priority**: Informal customer credit is common in small retail and must be recorded without confusing the owner.

**Independent Test**: Create a customer credit sale, record partial payments, and verify the customer balance, due status, and history.

**Acceptance Scenarios**:

1. **Given** an owner records a credit sale, **When** it is saved, **Then** the customer balance and due date are visible and linked to the source sale.
2. **Given** a customer makes a partial or full payment, **When** the owner records it, **Then** the balance decreases by that amount and the payment remains in the history.
3. **Given** an optional reminder is due, **When** the owner has not enabled the chosen contact method, **Then** IDUKA does not send a message and instead shows a reminder for the owner.

### User Story 5 - Understand real profit, not just cash received (Priority: P1)

As an owner, I want IDUKA to explain money earned and money spent in plain language so I can make decisions without preparing accounts manually.

**Why this priority**: Accurate, understandable financial records help owners recognize losses and make sustainable decisions.

**Independent Test**: Record sales with known costs, a discount, a refund, and expenses; compare the displayed totals against an independently calculated expected result.

**Acceptance Scenarios**:

1. **Given** a sale is recorded, **When** product cost later changes, **Then** the original sale retains the cost basis used at the time of sale.
2. **Given** expenses and refunds are recorded, **When** the owner views profit, **Then** IDUKA includes them in the appropriate period and does not confuse revenue, payments received, and profit.
3. **Given** the owner opens a financial total, **When** the owner requests details, **Then** the system shows the contributing records and lets the owner correct an error through an auditable correction or reversal.

### User Story 6 - Keep working when the network is unreliable (Priority: P1)

As an owner in an area with weak or expensive connectivity, I want essential shop tasks to keep working and sync safely later so a network problem does not stop sales.

**Why this priority**: Connectivity and data costs vary across Rwanda; reliable use must not depend on constant high-speed internet.

**Independent Test**: Disconnect a supported device, record sales and stock events, reconnect, and confirm the queued work is neither lost nor duplicated.

**Acceptance Scenarios**:

1. **Given** the device loses connectivity, **When** the owner performs a supported sale or stock operation, **Then** IDUKA clearly identifies it as saved locally and pending synchronization.
2. **Given** local and server records conflict, **When** synchronization resumes, **Then** IDUKA preserves the records, flags the conflict, and does not silently overwrite a sale or payment.

### User Story 7 - Grow from one shop to several (Priority: P2)

As an owner with more than one shop, I want to see each location separately and together so I can grow without losing control of stock and cash.

**Why this priority**: The product should support growth, while keeping setup simple for a single shop.

**Independent Test**: Create two locations, record separate sales and stock, and verify that location and combined reports are correct.

**Acceptance Scenarios**:

1. **Given** an owner has one shop, **When** using IDUKA, **Then** multi-location setup is not required.
2. **Given** an owner adds another location, **When** viewing stock or reports, **Then** the owner can distinguish location totals and consolidated totals.

### Edge Cases

- Duplicate payment submissions, repeated offline synchronization, or a customer retrying after a slow response must not duplicate a sale, payment, or stock deduction.
- A payment greater than the outstanding amount must be rejected or handled as a clearly identified customer credit; it must never silently alter unrelated records.
- A stock correction must include a reason and preserve the original event; historical records must not be silently rewritten.
- A return, void, or refund must restore stock and reverse the correct financial amounts without deleting the original sale.
- A product price or cost change after a sale must not rewrite the historical sale.
- If an owner has not entered enough data, forecasts and profit summaries must disclose the limitation instead of inventing certainty.
- If a device is lost, the owner must be able to secure the account and recover shop records from a verified backup.
- Customer contact details and debt reminders must be optional, protected, and used only for the owner's stated purpose.
- Large or fast-growing shops must be able to search, page through, and export records without losing the simple owner-facing summary.

## Requirements

### Functional Requirements

#### Owner-first experience and Rwanda localization

- **REQ-001 (P1)**: IDUKA MUST allow an owner to create a shop profile with shop name, location, preferred language, time zone, and currency. Rwanda defaults MUST use Africa/Kigali and RWF.
- **REQ-002 (P1)**: IDUKA MUST allow one owner to operate the core product without creating or managing cashier, accountant, or other staff roles.
- **REQ-003 (P1)**: IDUKA MUST present primary shop workflows and financial summaries in plain language, define financial terms when shown, and make supporting transactions accessible from totals.
- **REQ-004 (P1)**: IDUKA MUST support Kinyarwanda and English for core workflows at initial launch. French and Swahili MUST be supported as planned localization options before broad regional expansion.
- **REQ-005 (P1)**: IDUKA MUST format RWF amounts, dates, and times consistently for Rwanda and MUST allow a shop's locale settings to be changed without changing historical transaction values.
- **REQ-006 (P1)**: IDUKA MUST let an owner quickly find products by name, category, SKU, or barcode and MUST permit optional product pictures.

#### Products, inventory, and restocking

- **REQ-007 (P1)**: IDUKA MUST store product name, SKU or barcode when available, category, selling price, cost basis, image URL or image, current stock, and owner-defined low-stock threshold.
- **REQ-008 (P1)**: IDUKA MUST maintain an append-only stock movement history containing product, quantity change, resulting quantity, event type, reason, time, and source transaction where applicable.
- **REQ-009 (P1)**: IDUKA MUST update stock consistently for sales, received purchases, approved returns, and owner adjustments, and MUST prevent accidental negative stock unless the owner explicitly enables a documented backorder workflow.
- **REQ-010 (P1)**: IDUKA MUST show configurable low-stock warnings and MUST distinguish a threshold warning from a forecast.
- **REQ-011 (P2)**: IDUKA MUST let the owner record suppliers, purchase orders, received quantities, supplier invoices, and supplier payments; receiving goods MUST increase stock and create a linked history entry.
- **REQ-012 (P2)**: IDUKA SHOULD support optional batch, expiry-date, and unit-of-measure tracking for applicable goods.
- **REQ-013 (P2)**: IDUKA SHOULD support inter-location stock transfers with a record at both the sending and receiving locations.

#### Sales, payments, and customer credit

- **REQ-014 (P1)**: IDUKA MUST let the owner record a sale with one or more products, quantities, applicable price, discount, total, time, and optional customer.
- **REQ-015 (P1)**: IDUKA MUST calculate sale totals consistently and preserve the sale's unit price and cost basis as they were when the sale was recorded.
- **REQ-016 (P1)**: IDUKA MUST record each payment as a separate durable transaction linked to its sale or customer balance, with amount, time, payment method, and optional reference.
- **REQ-017 (P1)**: IDUKA MUST support recording cash, mobile-money, card, bank-transfer, and other payments without requiring a direct provider integration.
- **REQ-018 (P1)**: IDUKA MUST show unpaid and partially paid balances clearly and MUST prevent accidental overpayment from silently changing another balance.
- **REQ-019 (P1)**: IDUKA MUST maintain customer credit balances, due dates, and payment history while allowing the owner to minimize optional personal information.
- **REQ-020 (P1)**: IDUKA MUST provide a printable or shareable receipt with the sale total, items, payment status, and shop identity; official fiscal-receipt behavior is subject to the clarification below.
- **REQ-021 (P1)**: IDUKA MUST support correction through voids, refunds, or reversal entries that retain the original transaction and update stock and balances consistently.
- **REQ-022 (P2)**: IDUKA MAY provide customer payment reminders through configured channels only after the owner enables the channel and confirms the required contact consent.
- **REQ-023 (P2)**: IDUKA MAY connect to mobile-money providers only through verified, authorized integrations that confirm payment status before marking an external payment as received.

#### Business records, insights, and accountability

- **REQ-024 (P1)**: IDUKA MUST let the owner record ordinary shop expenses with amount, category, date, and optional note or attachment.
- **REQ-025 (P1)**: IDUKA MUST distinguish sales revenue, payments received, expenses, customer credit outstanding, inventory value, and profit; it MUST explain which records contribute to each total.
- **REQ-026 (P1)**: IDUKA MUST provide a daily owner summary that highlights sales, payment methods, expenses, stock warnings, customer balances, and the next useful action.
- **REQ-027 (P1)**: IDUKA MUST generate restock and business recommendations from available shop records, show the evidence and uncertainty behind each recommendation, and label insufficient data.
- **REQ-028 (P1)**: IDUKA MUST require owner confirmation before a recommendation changes prices, creates an order, issues or writes off credit, moves money, or submits information externally.
- **REQ-029 (P1)**: IDUKA MUST retain an auditable history for financial and stock events, corrections, and owner-approved actions, and MUST show the source and time of each event.
- **REQ-030 (P1)**: IDUKA MUST let the owner search, filter, and export their own sales, payments, expenses, stock movements, and customer balances in a commonly usable format.
- **REQ-031 (P2)**: IDUKA SHOULD provide daily cash reconciliation that compares recorded cash transactions with the amount the owner says is physically present and highlights, rather than hides, differences.
- **REQ-032 (P2)**: IDUKA SHOULD flag unusual patterns such as repeated stock corrections, sales below recorded cost, and overdue balances as review prompts, not as proof of fraud or wrongdoing.
- **REQ-033 (P2)**: IDUKA MAY provide a plain-language question-and-answer assistant over the owner's records, with source links, permission boundaries, and a clear indication when an answer is an estimate.

#### Privacy, continuity, and growth

- **REQ-034 (P1)**: IDUKA MUST protect each shop's records from access by other shops and require secure email-and-password owner authentication and account recovery. Staff accounts MUST NOT be required for the owner to operate the shop.
- **REQ-035 (P1)**: IDUKA MUST let the owner see, export, and request deletion of personal data according to applicable retention obligations.
- **REQ-036 (P1)**: IDUKA MUST provide automatic backups and a tested recovery process that can restore shop records without silently omitting sales, payments, or stock history.
- **REQ-037 (P1)**: IDUKA MUST make core workflows usable on a phone and minimize unnecessary data transfer and large downloads.
- **REQ-038 (P1)**: IDUKA MUST clearly show when a transaction is saved, pending synchronization, synchronized, or in conflict; synchronization MUST NOT duplicate financial or stock events.
- **REQ-039 (P2)**: IDUKA SHOULD let a shop add locations without forcing a multi-location setup on a single-shop owner, and MUST keep per-location stock and reports distinguishable.
- **REQ-040 (P2)**: IDUKA MAY support optional integrations for bookkeeping exports, supplier catalogs, or regulated fiscal systems only after data ownership, security, and Rwanda-specific requirements are verified.

### Non-Functional Requirements

- **REQ-041 (P1)**: Core sale, payment, and stock actions MUST provide a clear success or failure response within 3 seconds under a normal connected mobile network, excluding external payment-provider delays.
- **REQ-042 (P1)**: IDUKA MUST prevent duplicate transaction creation when a user retries an action after a timeout or when an offline queue synchronizes more than once.
- **REQ-043 (P1)**: Financial totals MUST be reproducible from retained transaction records and use consistent RWF rounding rules.
- **REQ-044 (P1)**: The primary owner workflows MUST be usable on a small-screen phone without horizontal scrolling at common viewport sizes.
- **REQ-045 (P1)**: A community pilot MUST include urban and rural Rwandan shop owners and test Kinyarwanda and English usability before the product is declared ready for broad use.
- **REQ-046 (P1)**: IDUKA MUST use clear, recoverable error messages and MUST NOT report a payment, backup, synchronization, or external action as successful unless it has actually succeeded.
- **REQ-047 (P1)**: Shop data MUST be backed up at least daily, and the owner MUST be able to verify that a backup exists and request a recovery test.

### Clarifications Required Before Regulated Fiscal Work

- **REQ-048 (P1)**: IDUKA MUST support the applicable Rwanda Revenue Authority tax, invoice, and electronic billing requirements before claiming compliance or generating official fiscal documents. **[NEEDS CLARIFICATION: Which shop categories and RRA/Electronic Invoicing System requirements must the first release support, and is an authorized integration already available?]**
- **REQ-049 (P2)**: IDUKA MUST support at least 10,000 active products and 1,000,000 historical transactions per shop while keeping product searches under 2 seconds and the daily owner summary under 5 seconds in the agreed performance-test environment. Advanced capabilities MUST remain optional for small shops.

### Key Entities

- **Shop**: Owner's business identity, location, preferred language, time zone, currency, and optional branches.
- **Owner Account**: Authentication, recovery, preferences, and consent for integrations and reminders.
- **Product**: Name, SKU/barcode, category, price, cost basis, image, stock threshold, and optional batch or expiry data.
- **Stock Movement**: Signed quantity change, resulting quantity, reason, event source, location, and timestamp.
- **Sale and Sale Item**: Customer if supplied, products and quantities, historical price and cost basis, discounts, total, status, and timestamp.
- **Payment**: Amount, method, reference, time, status, and exactly one intended financial purpose such as a sale or customer balance.
- **Customer Balance**: Optional customer contact details, credit entries, due dates, payments, and outstanding amount.
- **Supplier and Purchase**: Supplier identity, order/receipt lines, costs, payment status, and linked stock receipts.
- **Expense**: Amount, category, date, optional note or evidence, and shop location.
- **Audit Event**: Actor or automated source, action, affected record, reason, timestamp, and before/after values where appropriate.
- **Recommendation**: Suggested action, supporting records, confidence or limitation, owner decision, and resulting action if approved.

### Assumptions

- The initial target is one owner managing one shop; additional locations are optional and introduced without adding staff-management roles.
- The owner selected email-and-password authentication. The initial API uses HTTP Basic authentication; deployments MUST protect credentials with HTTPS. Email verification and account recovery remain required before production rollout.
- RWF and Africa/Kigali are Rwanda defaults; the owner can select other supported currencies or time zones if the business needs them.
- Kinyarwanda and English are the first localization priorities; French and Swahili are planned after translation and usability testing.
- Early mobile-money and bank entries may be recorded manually; direct payment initiation or confirmation requires an authorized provider integration.
- The product may make recommendations automatically, but financial, legal, pricing, and purchasing decisions remain under owner control.
- Tax rates and official fiscal documents must be validated against current Rwanda requirements before being automated.
- Product pictures may initially be stored as URLs or uploaded through a later validated image-storage workflow.
- Any forecast must be based on the shop's own available records and must disclose when evidence is insufficient.
- Existing records created before shop ownership is introduced require an explicit, reviewed migration to the correct shop before those records can be used; unassigned legacy records remain hidden from owner-scoped APIs.

## Success Criteria

### Measurable Outcomes

- **SC-001**: In a representative pilot, at least 90% of owners can record a common sale, record its payment, and understand the remaining stock without assistance after onboarding.
- **SC-002**: An owner can complete a typical sale of up to five items in 60 seconds or less on a supported phone while connected.
- **SC-003**: Across tested sale and payment scenarios, displayed totals and balances match independently calculated expected RWF amounts in 100% of cases.
- **SC-004**: Across repeated online retries and offline synchronization tests, no sale, payment, or stock movement is duplicated or lost.
- **SC-005**: An owner can identify the day's sales, money received by method, expenses, low-stock products, and outstanding customer credit from one summary in under two minutes.
- **SC-006**: In a 30-day pilot, at least 80% of low-stock alerts for products with sufficient sales history are raised before the product reaches zero stock; alerts without sufficient history are explicitly marked as threshold-only.
- **SC-007**: At least 80% of pilot owners report that IDUKA reduces time spent manually checking shop records compared with their prior process.
- **SC-008**: Every tested sale, payment, refund, stock correction, and approved system action can be traced to its source record and timestamp.
- **SC-009**: A verified backup can restore all tested shop sales, payments, customer balances, and stock history without missing or duplicated records.
- **SC-010**: At least 90% of participating owners can complete core tasks in Kinyarwanda or English using the wording they selected.
- **SC-011**: In a performance trial using the agreed test environment, a shop with 10,000 active products and 1,000,000 historical transactions can return product searches within 2 seconds and display its daily summary within 5 seconds.

