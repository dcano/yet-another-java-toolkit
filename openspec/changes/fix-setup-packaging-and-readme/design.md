# Design

## Context

Checked on 2027-01-01 at commit `9af58bf`:

| Claim in the report | Result |
|---|---|
| The dependency activates nothing | Confirmed. With the missing imports file added, a query bus appears, also when the application imports the class as well |
| Fails without Micrometer | Confirmed: `ClassNotFoundException` for `MeterRegistry` |
| Negative partition numbers | Confirmed: 257 of 1,000 keys with 4 partitions. The share depends on the keys and the number of partitions |
| A null partition key fails | Confirmed: `NullPointerException` |
| `java -jar` fails | Confirmed: no main manifest attribute |
| Lombok reaches services | Confirmed in the POM of `toolkit-core` |
| The quick start publishes nothing | Confirmed from the code: the aspect ignores methods whose first argument is not an `Entity`, and the example annotates a method that takes a command |

## Goals / Non-Goals

**Goals:**

- The README quick start works when it is copied.

**Non-Goals:**

- Publishing a BOM. The README stops mentioning it.
- Creating more components automatically, such as the event appender or the transaction adapter.

## Decisions

**Register the configuration in the standard imports file and mark it as auto-configuration.** Besides discovery, this makes Spring evaluate it after the service's own components, which the "only if missing" conditions depend on.

**Make Micrometer a regular dependency.** Keeping it optional was tried first, by moving the meter registry to a separate conditional configuration. The application still failed without the library. The bus classes also have Micrometer types in their public constructors, so making it optional would take a larger redesign. The cost is one more library, and no metrics are recorded unless the service enables them.

**Mark Lombok as optional.** Generated code does not need it at runtime.

**Build the runnable archive with its own classifier, `exec`.** The normal archive stays as it is, so the integration tests can still load the classes from it. Tried for the relay: the archive starts with `java -jar`. It is about 105 MB.

**Use a modulo that is never negative.** `Math.floorMod` keeps the numbers of keys that were already positive. Events without a partition key have no ordering to protect, so they go to partition 0.

**Use the MIT license.** The owner chose it. All commits are theirs or automated, so nobody else has to agree. A scan of the runtime dependencies found none that is available only under the GPL: most use Apache 2.0, and the rest use permissive or weak copyleft licenses, or offer one as an option. Apache 2.0 was the alternative; it adds an explicit patent grant but is longer. The license is also declared in the parent POM, because license scanners read it there.

**Back the quick start with a test.** An integration test contains the same classes as the README and checks that the event is in the outbox. Without it, the example can drift again.

## Risks / Trade-offs

- [Keys that had a negative number move to another partition] → Nothing in the toolkit reads the number. Call it out for services that query the outbox by partition.
- [A component appears in services that did not ask for it] → Only the query bus, and the command bus when its two collaborators exist. Both give way to the service's own. Release with a major version.
- [Services that use Lombok through the toolkit stop compiling] → Listed under Breaking Changes, with the dependency to add.
- [The runnable archives contain libraries under other licenses] → They are packed as unmodified archives that keep their own license files. The README states that MIT covers only the toolkit's code.
- [Publishing two archives of this size on every push to `main` uses package storage] → Publish them only from the release workflow if that becomes a problem.
