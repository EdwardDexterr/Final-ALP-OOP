# ALP OOP — MakanLagi: Surplus Food Rescue (Team Spec)

**Course:** ISB02503302 — Object Oriented Programming (2026–2027 Odd)
**Topic:** Topic 1 — MakanLagi (Surplus Food Rescue)
**SDGs:** SDG 2 (Zero Hunger) & SDG 12 (Responsible Consumption and Production)
**Team:** Edward, Joy, Darren, Reinhard (4 members)

Read this entire file before writing any code. Every class name, field name,
constructor, and method signature is standardized here so all four members can
work in parallel without compile errors or merge conflicts. **If anyone needs to
change a signature, update this file first and notify the group.**

---

## 1. Core Features & OOP Requirements Map

### Mandatory Application Features
1. **Post a Donation** (`FoodProvider` posts `FoodItem`s / `DonationBundle`s) + **Thank You message** shown in the UI after donating.
2. **Request a Donation** (`Recipient` submits a `PickupRequest` into the FIFO queue).
3. **Assign a Volunteer** (`DonationBoard` assigns an available `Volunteer` to the next queued request).
4. **Update Status** (`AVAILABLE`, `CLAIMED`, `PICKED_UP`, `EXPIRED`) with automatic expiry checks.
5. **Flag Food Near Unsafe Time** (`getDonationsNearUnsafe()`, sorted by urgency).
6. **Summary Report & Pickup History** (total portions rescued, recent pickup stack via `PickupHistory`).

### How MakanLagi Meets Every ALP Technical Requirement

| Requirement | Where It Lives |
|---|---|
| **Domain classes (min 6)** | `User` (abstract), `FoodProvider`, `Recipient`, `Volunteer`, `FoodItem` (abstract), `CookedMeal`, `BakeryItem`, `FreshProduce`, `DonationBundle`, `Donation`, `PickupRequest`, `PickupHistory`, `DonationBoard` (**13 domain classes**) |
| **Encapsulation** | All fields `private`. State mutators are `package-private` or validated. Overloaded constructors in `FoodProvider`, `Donation`, `CookedMeal`. |
| **Composition** | `DonationBoard` ◆ `PickupRequest` (queue + list); `DonationBoard` ◆ `PickupHistory` (stack). |
| **Aggregation** | `Donation` ◇ `FoodItem` / `DonationBundle`; `DonationBundle` ◇ `FoodItem` / sub-`DonationBundle`; `DonationBoard` ◇ `Donation`, `User`s. |
| **Association** | `PickupRequest` → `Donation`, `Recipient`, `Volunteer`; `Donation` → `FoodProvider`. |
| **Inheritance #1** | `abstract FoodItem` → `CookedMeal`, `BakeryItem`, `FreshProduce` (`super(...)`, `@Override hoursUntilUnsafe`). |
| **Inheritance #2** | `abstract User` → `FoodProvider`, `Recipient`, `Volunteer` (`super(...)`, `@Override getRoleLabel`). |
| **Polymorphism** | `List<Perishable>` (items + bundles) → `hoursUntilUnsafe(now)`; `List<User>` → `getRoleLabel()`. **No `instanceof` chains.** |
| **Interface** | `Perishable` implemented by `FoodItem` and `DonationBundle`. |
| **Enum** | `DonationStatus` (`label`, `isActive()`); `PickupStatus` (`label`). |
| **Anonymous class** | `Comparator<Donation>` in `DonationBoard.getDonationsSortedByUrgency()` (keep as `new Comparator<Donation>() { ... }`, do **not** convert to lambda). |
| **Queue (FIFO)** | `private Queue<PickupRequest> pickupQueue` in `DonationBoard` (`offer`, `peek`, `poll` only). |
| **Stack (LIFO)** | `private Deque<PickupRequest> historyStack` inside `PickupHistory` (`push`, `peek`, `pop` only). |
| **Recursion** | `DonationBundle.countTotalPortions()`, `hoursUntilUnsafe(now)`, `contains()`, `isEmpty()`, `seal()`. |

---

## 2. Project Layout & Team Jobdesc

```
MakanLagi/
├── src/makanlagi/
│   ├── Main.java                    ← Darren (launches JavaFX UI, seeds demo data)
│   ├── model/                       ← ALL business logic (package makanlagi.model)
│   │   ├── Validation.java          ← Edward (push FIRST so everyone compiles)
│   │   ├── DonationStatus.java      ← Joy (enum)
│   │   ├── PickupStatus.java        ← Edward (enum)
│   │   ├── Perishable.java          ← Reinhard (interface)
│   │   ├── User.java                ← Darren (abstract)
│   │   ├── FoodProvider.java        ← Darren
│   │   ├── Recipient.java           ← Darren
│   │   ├── Volunteer.java           ← Reinhard
│   │   ├── FoodItem.java            ← Joy (abstract)
│   │   ├── CookedMeal.java          ← Joy
│   │   ├── BakeryItem.java          ← Joy
│   │   ├── FreshProduce.java        ← Joy
│   │   ├── DonationBundle.java      ← Reinhard (recursion)
│   │   ├── Donation.java            ← Joy
│   │   ├── PickupRequest.java       ← Edward
│   │   ├── PickupHistory.java       ← Reinhard (Deque stack)
│   │   └── DonationBoard.java       ← Edward (Queue + controller)
│   └── ui/                          ← Darren (JavaFX UI only, NO business logic)
│       └── MakanLagiApp.java        (plus FXML / controller / tab views as needed)
└── README.md                        ← Edward
```

### Jobdesc Summary

| Member | Owns |
|---|---|
| **Edward** | `Validation` (**push first**), `PickupStatus`, `PickupRequest`, `DonationBoard` (Queue + anonymous `Comparator`), Variable Spec (`README.md`), UML Diagram |
| **Joy** | `DonationStatus`, `FoodItem` (abstract), `CookedMeal`, `BakeryItem`, `FreshProduce`, `Donation`, **Laporan (Report)** |
| **Darren** | `User` (abstract), `FoodProvider`, `Recipient`, **JavaFX UI** (including Thank You message after donating), `Main` (demo data) |
| **Reinhard** | `Volunteer`, `PickupHistory` (`Deque` stack), `Perishable` (interface), `DonationBundle` (recursion + cycle check) |

---

## 3. Error-Handling Policy (Applies Everywhere)

| Situation | What the Model Does |
|---|---|
| Null argument, blank text, negative or `NaN` number, duplicate or unknown ID | `throw new IllegalArgumentException("clear message")` |
| Invalid state (e.g., claiming a `CLAIMED` donation, empty queue/stack, busy volunteer) | `throw new IllegalStateException("clear message")` |
| Peeking an empty queue or stack | Returns `Optional.empty()` |

- **Null policy:** No public method may ever throw `NullPointerException`. Every object parameter (including `now`) is checked. Optional text (`pickupNotes`) converts `null` to `""`.
- **`Validation.java` (Edward — package-private helper, not a domain class):**
  - `static String requireNonBlank(String value, String fieldName)` → returns trimmed string or throws `IAE`
  - `static <T> T requireNonNull(T value, String fieldName)` → returns `value` or throws `IAE`
  - `static void requireValidThreshold(double hours)` → throws `IAE` if `< 0` or `Double.isNaN(hours)`
- **JavaFX UI rule:** Wrap every button action in `try { ... } catch (IllegalArgumentException | IllegalStateException e)` and show `e.getMessage()` in a JavaFX `Alert(Alert.AlertType.ERROR)`.

---

## 4. Enums & Interface

### `DonationStatus` (enum — Joy)
- Constants: `AVAILABLE("Available")`, `CLAIMED("Claimed")`, `PICKED_UP("Picked Up")`, `EXPIRED("Expired")`.
- Field: `private final String label`.
- Methods: `getLabel()`, `isActive()` (`true` only for `AVAILABLE` or `CLAIMED`).
- Allowed transitions: `AVAILABLE -> CLAIMED -> PICKED_UP`; `CLAIMED -> AVAILABLE` (cancel); `AVAILABLE`/`CLAIMED -> EXPIRED`.

### `PickupStatus` (enum — Edward)
- Constants: `PENDING("Pending")`, `ASSIGNED("Assigned")`, `COMPLETED("Completed")`, `CANCELLED("Cancelled")`.
- Field: `private final String label`. Method: `getLabel()`.

### `Perishable` (interface — Reinhard)
```java
public interface Perishable {
    double hoursUntilUnsafe(LocalDateTime now);
    default double hoursUntilUnsafe() {
        return hoursUntilUnsafe(LocalDateTime.now());
    }
    default boolean isNearUnsafe(double thresholdHours, LocalDateTime now) {
        Validation.requireValidThreshold(thresholdHours);
        return hoursUntilUnsafe(now) <= thresholdHours;
    }
    default boolean isNearUnsafe(double thresholdHours) {
        return isNearUnsafe(thresholdHours, LocalDateTime.now());
    }
}
```
Contract: never negative (`0.0` = unsafe); `Double.MAX_VALUE` if empty; `now == null` throws `IAE`.

---

## 5. Food Hierarchy & Recursion

### `abstract class FoodItem implements Perishable` (Joy)
Fields (all `private`): `itemId` (`String`), `name` (`String`), `portions` (`int`), `preparedAt` (`LocalDateTime`), `attached` (`boolean`, starts `false`).

| Member | Rule |
|---|---|
| `FoodItem(String itemId, String name, int portions, LocalDateTime preparedAt)` | `IAE` if blank id/name, `portions <= 0`, or `preparedAt == null` |
| `getItemId()`, `getName()`, `getPortions()`, `getPreparedAt()` | Public getters |
| `isAttached()`, `markAttached()` | Package-private (prevents double-counting the same item) |
| `public abstract double hoursUntilUnsafe(LocalDateTime now)` | Overridden by subclasses |
| `protected double remainingHours(double maxSafeHours, LocalDateTime now)` | `IAE` if `now == null`. `elapsedHours = Math.max(0L, Duration.between(preparedAt, now).getSeconds()) / 3600.0`. Returns `Math.max(0.0, maxSafeHours - elapsedHours)` |
| `toString()` | e.g., `"[F-01] Nasi Padang (10 portions)"` |

### Subclasses of `FoodItem` (Joy)
All call `super(...)` and `@Override public double hoursUntilUnsafe(LocalDateTime now)`. Cite USDA/BPOM in the report.

| Class | Extra Private Field | Constructors | Max Safe Hours |
|---|---|---|---|
| `CookedMeal` | `keptRefrigerated` (`boolean`) | `(id, name, portions, preparedAt, boolean keptRefrigerated)` and **overloaded** `(id, name, portions, preparedAt)` → `this(..., false)` | `2.0` unrefrigerated, `24.0` refrigerated |
| `BakeryItem` | `hasCreamFilling` (`boolean`) | `(id, name, portions, preparedAt, boolean hasCreamFilling)` | `4.0` cream, `48.0` plain |
| `FreshProduce` | `isCut` (`boolean`) | `(id, name, portions, preparedAt, boolean isCut)` | `4.0` cut, `72.0` whole |

### `DonationBundle implements Perishable` (Reinhard — Recursion)
Fields (all `private`): `bundleId` (`String`), `bundleName` (`String`), `items` (`List<FoodItem>`), `subBundles` (`List<DonationBundle>`), `sealed` (`boolean`), `attached` (`boolean`).

| Member | Rule |
|---|---|
| `DonationBundle(String bundleId, String bundleName)` | `IAE` if blank |
| `getBundleId()`, `getBundleName()`, `isSealed()` | Public getters |
| `addItem(FoodItem item)` | `ISE` if sealed; `IAE` if null or `item.isAttached()`. Adds and calls `item.markAttached()` |
| `addSubBundle(DonationBundle b)` | `ISE` if sealed; `IAE` if null, `b.contains(this)` (cycle check), or `b.isAttached()`. Adds and calls `b.markAttached()` |
| `getItems()`, `getSubBundles()` | Return `new ArrayList<>(...)` |
| `boolean contains(DonationBundle target)` | **Recursive:** `this == target` or any sub-bundle `contains(target)` |
| `boolean isEmpty()` | **Recursive:** no items and every sub-bundle `isEmpty()` |
| `int countTotalPortions()` | **Recursive:** direct item portions + `sub.countTotalPortions()` for each sub-bundle |
| `double hoursUntilUnsafe(LocalDateTime now)` | `IAE` if `now == null`. **Recursive:** minimum across items and sub-bundles (`Double.MAX_VALUE` if empty) |
| `void seal()`, `boolean isAttached()`, `void markAttached()` | Package-private. `seal()` recursively seals this bundle and all sub-bundles |

---

## 6. Users (Darren & Reinhard)

### `abstract class User` (Darren)
Fields (all `private`): `userId` (`String`), `name` (`String`), `contact` (`String`). Validates all non-blank (`IAE`). Getters + `public abstract String getRoleLabel()` + `toString()`.

| Class (Owner) | Extra Private Fields | Constructors | `getRoleLabel()` | Extra Methods |
|---|---|---|---|---|
| `FoodProvider` (Darren) | `businessType`, `address`, `donationsPosted` (`int`) | `(id, name, contact, businessType, address)` and **overloaded** `(id, name, contact, address)` → `"General"` | `"Provider (" + businessType + ")"` | `getBusinessType()`, `getAddress()`, `getDonationsPosted()`, package-private `recordPosted()` |
| `Recipient` (Darren) | `organizationType`, `address`, `pickupsReceived` (`int`) | `(id, name, contact, organizationType, address)` | `"Recipient (" + organizationType + ")"` | `getOrganizationType()`, `getAddress()`, `getPickupsReceived()`, package-private `recordReceived()` |
| `Volunteer` (Reinhard) | `available` (`boolean`, starts `true`), `completedPickups` (`int`) | `(id, name, contact)` | `"Volunteer"` | `isAvailable()`, `getCompletedPickups()`, package-private `markBusy()`, `markAvailable()`, `recordCompletedPickup()` |

---

## 7. Core Donations, Queue & Stack

### `Donation` (Joy)
Fields (all `private`): `donationId`, `title`, `pickupNotes` (`String`), `provider` (`FoodProvider`), `status` (`DonationStatus`, starts `AVAILABLE`), `items` (`List<FoodItem>`), `bundles` (`List<DonationBundle>`), `posted` (`boolean`, starts `false`).

| Member | Visibility | Rule |
|---|---|---|
| `Donation(id, title, provider, pickupNotes)` | public | `IAE` if blank id/title or null provider; `null` notes → `""` |
| `Donation(id, title, provider)` | public | **Overloaded:** `pickupNotes = ""` |
| Getters + `getItems()`, `getBundles()` | public | Lists return `new ArrayList<>(...)` |
| `addFoodItem(FoodItem)` / `addBundle(DonationBundle)` | public | `ISE` if `posted`; `IAE` if null or `isAttached()`. Marks attached (`addBundle` also calls `bundle.seal()`) |
| `isPosted()`, `isEmpty()`, `getTotalPortions()` | public | `getTotalPortions()` sums items + `bundle.countTotalPortions()` |
| `getMinHoursUntilUnsafe(LocalDateTime now)` & no-arg | public | Loops over `List<Perishable>` (items + bundles); `Double.MAX_VALUE` if empty |
| `isNearUnsafe(double thresholdHours)` | public | `Validation.requireValidThreshold(thresholdHours)`; `getMinHoursUntilUnsafe() <= thresholdHours` |
| `markPosted()`, `markClaimed()`, `releaseClaim()`, `markPickedUp()`, `markExpired()` | package-private | Strict state guards (`ISE` on invalid transition) |

### `PickupRequest` (Edward)
Fields (all `private`): `requestId` (`String`), `donation` (`Donation`), `recipient` (`Recipient`), `assignedVolunteer` (`Volunteer`, starts `null`), `status` (`PickupStatus`, starts `PENDING`).
- Package-private constructor `PickupRequest(requestId, donation, recipient)` (`IAE` on blank/null). Public getters.
- Package-private methods:
  - `assignVolunteer(Volunteer v)`: `IAE` if null; `ISE` if not `PENDING` or `!v.isAvailable()`. Sets `ASSIGNED`, `v.markBusy()`.
  - `complete()`: `ISE` unless `ASSIGNED`. Calls `donation.markPickedUp()` **first**, then sets `COMPLETED`, `v.markAvailable()`, `v.recordCompletedPickup()`, `recipient.recordReceived()`.
  - `cancel()`: `ISE` if `COMPLETED`/`CANCELLED`. If `ASSIGNED`, `v.markAvailable()`. Sets `CANCELLED`.

### `PickupHistory` (Reinhard — Stack)
Encapsulates the **LIFO Stack** of completed pickups.
Fields (all `private`): `historyStack` (`Deque<PickupRequest>` = `new ArrayDeque<>()`).

| Member | Visibility | Rule |
|---|---|---|
| `recordPickup(PickupRequest request)` | package-private | `IAE` if null; calls `historyStack.push(request)` |
| `peekLatest()` | public | Returns `Optional.ofNullable(historyStack.peek())` |
| `popLatest()` | package-private | `ISE` `"Pickup history is empty"` if empty; otherwise `historyStack.pop()` |
| `getRecentPickups()` | public | Returns a `new ArrayList<>(historyStack)` (most recent first) |
| `size()`, `isEmpty()` | public | Delegates to `historyStack` |

### `DonationBoard` (Edward — Controller & Queue)
Fields (all `private`): `providers`, `recipients`, `volunteers`, `donations`, `allRequests` (`ArrayList`), `pickupQueue` (`Queue<PickupRequest>` = `new ArrayDeque<>()`), `pickupHistory` (`PickupHistory` = `new PickupHistory()`), `donationCounter`, `requestCounter` (`int`).

| Method | Returns | Rule |
|---|---|---|
| `nextDonationId()`, `nextRequestId()` | `String` | `"D-001"`, `"Q-001"` … |
| `registerProvider(...)`, `registerRecipient(...)`, `registerVolunteer(...)` | `void` | `IAE` if null or duplicate `userId` |
| `getProviders()`, `getRecipients()` | `List<...>` | Copies |
| `getVolunteers()`, `getAvailableVolunteers()` | `List<Volunteer>` | *refresh.* Copies |
| `postDonation(Donation d)` | `void` | `IAE` if null, duplicate id, unregistered provider, `d.isEmpty()`, `getMinHoursUntilUnsafe() <= 0.0`, or `d.isPosted()`. Then `d.markPosted()`, add to `donations`, `provider.recordPosted()` |
| `submitPickupRequest(requestId, donationId, recipientId)` | `PickupRequest` | *refresh.* Validate all IDs & `AVAILABLE` status first, construct request, then `markClaimed()`, add to `allRequests`, `pickupQueue.offer(...)` |
| `cancelRequest(requestId)` | `void` | *refresh.* `IAE` if unknown. `request.cancel()`; if donation is `CLAIMED`, `releaseClaim()`. Skipped lazily in queue |
| `peekNextRequest()` | `Optional<PickupRequest>` | *refresh.* Polls away cancelled heads, then `peek()` |
| `assignNextRequest(volunteerId)` | `PickupRequest` | *refresh.* (1) `IAE` if volunteer unknown; (2) poll away cancelled heads, `ISE` `"No pending requests"` if empty; (3) `ISE` if volunteer busy. Then `poll()` and `assignVolunteer(...)` |
| `markRequestPickedUp(requestId)` | `void` | `IAE` if unknown; *refresh*. If `CANCELLED` due to expiry, throw `ISE`. Otherwise `request.complete()` and `pickupHistory.recordPickup(request)` |
| `expireOverdueDonations()` & `(LocalDateTime now)` | `int` | Expires active donations with `getMinHoursUntilUnsafe(now) <= 0.0` and cancels their `PENDING`/`ASSIGNED` requests |
| `getDonationsNearUnsafe(double threshold)` | `List<Donation>` | Validate threshold first (`IAE`), then *refresh*; active donations only |
| `getDonationsSortedByUrgency()` | `List<Donation>` | *refresh.* Active donations sorted ascending using an **anonymous `Comparator<Donation>`** |
| `getTotalPortionsRescued()` | `int` | Sum of `getTotalPortions()` over `PICKED_UP` donations |
| `getAllDonations()`, `getAllRequests()`, `getPendingRequests()` | `List<...>` | *refresh.* Defensive copies |
| `getPickupHistory()` | `List<PickupRequest>` | Returns `pickupHistory.getRecentPickups()` (most recent first) |
| `getLatestCompletedPickup()` | `Optional<PickupRequest>` | Returns `pickupHistory.peekLatest()` |

*Note:* Private `refreshExpiry()` calls `expireOverdueDonations(LocalDateTime.now())`. Private `find…` helpers trim IDs and throw `IAE` if unknown.

---

## 8. UML Diagram (PlantUML — Edward)

Paste into `plantuml.com` or IntelliJ PlantUML plugin to export PNG/PDF for the report.

```plantuml
@startuml
skinparam classAttributeIconSize 0

interface Perishable {
  +hoursUntilUnsafe(now: LocalDateTime): double
  +hoursUntilUnsafe(): double
  +isNearUnsafe(threshold: double): boolean
}
enum DonationStatus {
  AVAILABLE
  CLAIMED
  PICKED_UP
  EXPIRED
  -label: String
  +getLabel(): String
  +isActive(): boolean
}
enum PickupStatus {
  PENDING
  ASSIGNED
  COMPLETED
  CANCELLED
  -label: String
  +getLabel(): String
}

abstract class User {
  -userId: String
  -name: String
  -contact: String
  +{abstract} getRoleLabel(): String
}
class FoodProvider {
  -businessType: String
  -address: String
  -donationsPosted: int
  +getRoleLabel(): String
}
class Recipient {
  -organizationType: String
  -address: String
  -pickupsReceived: int
  +getRoleLabel(): String
}
class Volunteer {
  -available: boolean
  -completedPickups: int
  +isAvailable(): boolean
  +getRoleLabel(): String
}
User <|-- FoodProvider
User <|-- Recipient
User <|-- Volunteer

abstract class FoodItem {
  -itemId: String
  -name: String
  -portions: int
  -preparedAt: LocalDateTime
  -attached: boolean
  +{abstract} hoursUntilUnsafe(now: LocalDateTime): double
}
class CookedMeal {
  -keptRefrigerated: boolean
  +hoursUntilUnsafe(now): double
}
class BakeryItem {
  -hasCreamFilling: boolean
  +hoursUntilUnsafe(now): double
}
class FreshProduce {
  -isCut: boolean
  +hoursUntilUnsafe(now): double
}
FoodItem <|-- CookedMeal
FoodItem <|-- BakeryItem
FoodItem <|-- FreshProduce
Perishable <|.. FoodItem
Perishable <|.. DonationBundle

class DonationBundle {
  -bundleId: String
  -bundleName: String
  -sealed: boolean
  -attached: boolean
  +addItem(item: FoodItem)
  +addSubBundle(b: DonationBundle)
  +contains(target: DonationBundle): boolean
  ~seal()
  +isEmpty(): boolean
  +countTotalPortions(): int
  +hoursUntilUnsafe(now): double
}
class Donation {
  -donationId: String
  -title: String
  -pickupNotes: String
  -status: DonationStatus
  -posted: boolean
  +addFoodItem(item: FoodItem)
  +addBundle(b: DonationBundle)
  +getTotalPortions(): int
  +getMinHoursUntilUnsafe(now): double
  ~markPosted()
}
class PickupRequest {
  -requestId: String
  -status: PickupStatus
  ~assignVolunteer(v: Volunteer)
  ~complete()
  ~cancel()
}
class PickupHistory {
  -historyStack: Deque<PickupRequest>
  ~recordPickup(req: PickupRequest)
  +peekLatest(): Optional<PickupRequest>
  ~popLatest(): PickupRequest
  +getRecentPickups(): List<PickupRequest>
}
class DonationBoard {
  -pickupQueue: Queue<PickupRequest>
  -pickupHistory: PickupHistory
  +postDonation(d: Donation)
  +submitPickupRequest(reqId, donId, recId): PickupRequest
  +assignNextRequest(volId): PickupRequest
  +markRequestPickedUp(reqId)
  +expireOverdueDonations(): int
  +getDonationsSortedByUrgency(): List<Donation>
  +getTotalPortionsRescued(): int
}

DonationBoard "1" *-- "0..*" PickupRequest : pickupQueue,\nallRequests
DonationBoard "1" *-- "1" PickupHistory : pickupHistory
PickupHistory "1" o-- "0..*" PickupRequest : historyStack
DonationBoard "1" o-- "0..*" Donation
DonationBoard "1" o-- "0..*" User
Donation "1" o-- "0..*" FoodItem
Donation "1" o-- "0..*" DonationBundle
DonationBundle "1" o-- "0..*" FoodItem
DonationBundle "1" o-- "0..*" DonationBundle : subBundles
Donation "0..*" --> "1" FoodProvider
PickupRequest "0..*" --> "1" Donation
PickupRequest "0..*" --> "1" Recipient
PickupRequest "0..*" --> "0..1" Volunteer
Donation ..> DonationStatus
PickupRequest ..> PickupStatus
@enduml
```

---

## 9. JavaFX UI Guidelines (Darren)

- **Ready to run without extra setup:** Use Maven/Gradle with JavaFX dependencies (or bundle the JavaFX JARs in `lib/`) and test running the project on another teammate's laptop before submitting.
- **Thank You Message:** After `board.postDonation(d)` succeeds, display a friendly confirmation dialog (`Alert.AlertType.INFORMATION`), e.g., *"Thank you for donating! Your surplus food helps fight hunger and reduce waste."*
- **Auto-refresh:** Use a JavaFX `Timeline` (runs on the JavaFX Application Thread) every 30 seconds to call `board.expireOverdueDonations()` and refresh tables.
- **No business logic in UI:** Only read inputs, call `DonationBoard`, and display results or `Alert(Alert.AlertType.ERROR)` with `e.getMessage()`.

---

## 10. Schedule & Milestones

| Date | Target |
|---|---|
| **21–27 Dec** | Edward pushes `Validation.java` first; all model classes compile |
| **28 Dec–3 Jan** | Queue, `PickupHistory` stack, and `DonationBundle` recursion tested; UML exported |
| **6 Jan** | **Mentoring:** UML + domain classes running |
| **7–9 Jan** | Darren integrates JavaFX UI + Thank You dialog; team runs ≥ 10 test cases with screenshots |
| **10 Jan** | Joy finalizes Report (PDF); all members write individual reflections |
| **11 Jan, 18.00 WIB** | Submit `OOP_G[number].zip` on eLearn |
| **13 Jan** | Presentation & individual code defense |