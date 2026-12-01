# Portal unit tests

The portal's JUnit tests live in `tools/developer_tools/code_testing/BelyPortalTest` (Maven), which
compiles these sources through a symlink and runs with `mvn test` (also part of `make test` and CI).

This folder stays because `nbproject/project.properties` declares it as the NetBeans test root
(`test.src.dir=test`); NetBeans reports a broken project if the folder is missing.
