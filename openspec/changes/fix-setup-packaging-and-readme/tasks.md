# Tasks

## 1. Setup

- [ ] 1.1 Add tests to `toolkit-autoconfiguration` that start a service without importing the configuration, with its own command bus, and with the explicit import; verify the first one fails
- [ ] 1.2 Register the configuration for discovery; verify all tests from 1.1 pass
- [ ] 1.3 Make Micrometer a regular dependency in the modules that declare it optional; verify that a service whose only dependency is `toolkit-autoconfiguration` starts
- [ ] 1.4 Mark Lombok as optional; verify with `dependency:tree` that a module depending on `toolkit-core` does not get it, and that all modules compile

## 2. Outbox partitions

- [ ] 2.1 Keep partition numbers in range and accept a null key; verify with unit tests over many keys, including that keys with a positive number keep it
- [ ] 2.2 Document the partition range in the outbox section of `README.md`; verify against the test

## 3. Runnable archives

- [ ] 3.1 Build `exec` archives for the relay and the performance test application; verify that the relay archive relays an event with the documented settings, and that the integration tests still run
- [ ] 3.2 Add the `java -jar` command to the `README.md` section on running the relay; verify by running it as written

## 4. README

- [ ] 4.1 Rewrite the quick start with `@AppendEvents` on the repository's `save` method, `push` instead of `dispatch`, every required method and constructor argument, and the components the service has to define; verify with an integration test that uses the same classes and finds the event in the outbox
- [ ] 4.2 Correct the versions, repository names, and addresses, remove the mention of a BOM, and state that the dependency is enough to activate the toolkit; verify that a search for `1.0-SNAPSHOT`, `java-toolkit` without its prefix, `dispatch(` on the command bus, and `BOM` finds nothing out of date

## 5. License

- [ ] 5.1 Add a `LICENSE` file with the MIT text and the owner's copyright line, and declare the license in the parent POM; verify that GitHub shows the license, and that a license scan reports MIT for every toolkit module
- [ ] 5.2 Replace the License section of `README.md`, including that libraries in the runnable archives keep their own licenses; verify by reading it

## 6. Integration check

- [ ] 6.1 Run `./mvnw clean verify` from a clean checkout; verify that all modules pass

## Workflow follow-up

- Release together with `upgrade-spring-boot-4-2-and-dependencies` as 3.0.0.
