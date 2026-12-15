# QuickShulker legacy behavior GameTests

This standalone test mod characterizes the public and observable behavior of
QuickShulker 3.0.4 and checks the same contract against the current build. It
deliberately compiles only against APIs that existed in 3.0.4.

The historical 3.0.4 jar targets an older game version. Use the corresponding
Minecraft branch to run the baseline profile, not a renamed jar on 26.4.

Run a current build from this directory:

```powershell
..\gradlew.bat -p .. jar
..\gradlew.bat -p . runGameTest `
  -PquickShulkerJar=..\build\libs\quickshulker-4.0.1+26.4.jar `
  -PlegacyBehaviorProfile=current
```

Normal contract tests have identical expectations in both profiles. Tests in
`LegacyKnownBugGameTests` describe historical defects explicitly: the baseline
profile proves that 3.0.4 really exhibited the defect, while the current profile
either verifies the fix or records that the compatibility quirk remains.
