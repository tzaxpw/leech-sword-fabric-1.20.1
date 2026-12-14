# V26 verification fixtures

These are **test-only source snapshots** outside the mod source sets. They are not bundled, registered or run by the production Gradle build. They use Yarn 1.20.1 build 10. The XML is the successful Fabric GameTest result.

- WorldCheck.java: run as a separate test mod, entrypoint `fabric-gametest` → `validation.WorldCheck`, with the V26 jar, Fabric API 0.92.8, and the separate test module `fabric-gametest-api-v1:1.2.15+1802ada577`. Set JVM property `-Dfabric-api.gametest` for the test server. Uses an isolated world and a FakePlayer that accepts damage.
- Probe.java: standalone prelaunch fixture for an isolated JVM, entrypoint `preLaunch` → `com.yuheng.leech.handler.Probe`. Set `-DtestClasses=...` to a comma-separated list of runtime class names to force transformation. For production runs, use intermediary names for ServerPlayerEntity, ServerPlayNetworkHandler, ServerPlayerInteractionManager, plus GameRenderer and ClientPlayerEntity on the client. It explicitly exits the test process on success. Do not install test fixtures into a normal game.

Compile fixtures separately against the mod and remap test classes with their Minecraft and Fabric dependencies. The mock timer check in the report is a separate harness, not part of the world test.
