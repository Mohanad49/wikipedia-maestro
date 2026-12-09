# Wikipedia Android: Mobile UI Automation

[![Maestro Mobile Tests](https://github.com/Mohanad49/wikipedia-maestro/actions/workflows/maestro.yml/badge.svg)](https://github.com/Mohanad49/wikipedia-maestro/actions/workflows/maestro.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)

Mobile UI tests for the
[Wikipedia Android app](https://github.com/wikimedia/apps-android-wikipedia), written in
[Maestro](https://maestro.mobile.dev/) and run on a real Android emulator in CI.

The app under test is a genuine open-source production app pulled from F-Droid at a
pinned version, not a demo built to be automated. Its onboarding changes between
releases, its search results are network-dependent, and nothing in it was designed to
make a test's life easier. That is the whole reason it is the target.

---

## Why Maestro rather than Appium

I started this work in Appium and moved it. The comparison is worth being explicit about,
because "we use Appium" is still the default answer in most QA job descriptions.

| | Appium | Maestro |
|---|---|---|
| Setup | Server, driver, client bindings, capabilities | One binary |
| A flow | Tens of lines of client code | A YAML file that reads like the steps |
| Waiting | Explicit waits, and flakes when you forget one | Built into every command |
| Breadth | iOS, Android, web, desktop, any language | iOS and Android, YAML only |

Maestro's implicit waiting is the part that matters. Most mobile flakiness is a race
between the test and an animation, and Appium makes avoiding that race the test author's
job on every single interaction, so it gets forgotten, and the suite develops an
intermittent failure nobody can reproduce locally. Maestro retries and waits by default,
which removes the entire category.

What that costs is real and worth stating: YAML is not a programming language. There is
no clean way to express complex conditional logic, and once a flow needs it, the flow is
probably testing too much. For suites that need it, Appium is still the answer.

## The flows

Three journeys, each starting from a cleared app state so no flow depends on another
having run.

| Flow | What it exercises |
|---|---|
| `search_article` | Search for *Albert Einstein*, open the article, confirm the title rendered and the body scrolls |
| `reading_list` | Search for *Nikola Tesla*, save the article, confirm the control flips to **Remove from Saved** |
| `language_switch` | Add Arabic in settings and confirm the UI shows **العربية**: a right-to-left script, which is where localisation actually breaks |

Two things in these are deliberate.

**Assertions are on state, not on toasts.** `reading_list` does not assert that a
"Saved" snackbar appeared. It asserts the save control now reads *Remove from Saved*: a
persistent fact about the app, not a message that vanishes after two seconds and turns
the test into a race.

**`launch_and_onboard` is a subflow with optional taps.** Onboarding is several
carousel screens that vary between builds, so it is factored out once and every tap in it
is `optional: true`. A version that shows four screens and a version that shows two both
pass through it, and no test carries the knowledge of which one it is running against.
`clearState: true` means every flow starts from a first-launch app rather than inheriting
whatever the previous flow left behind.

## Layout

```
.maestro/
├── subflows/
│   ├── launch_and_onboard.yaml    launch with cleared state, dismiss whatever onboarding appears
│   ├── navigate_to_search.yaml    open the search surface
│   ├── open_search_field.yaml     open the search field, backing out of the beta search introduction
│   └── open_search_result.yaml    search for QUERY and open that article, through the beta results page if it appears
├── tests/
│   ├── search_article.yaml
│   ├── reading_list.yaml
│   └── language_switch.yaml
└── run_all.yaml                   runs all three
```

## Running it locally

Requires [Maestro](https://maestro.mobile.dev/getting-started/installing-maestro) and a
running Android emulator with the Wikipedia app installed.

```bash
maestro test .maestro/tests/search_article.yaml   # one flow
maestro test .maestro/run_all.yaml                # all three
maestro studio                                    # inspect the live view tree
```

## CI

`reactivecircus/android-emulator-runner` on a GitHub-hosted runner, on every push and
pull request **and nightly**. The job enables KVM, downloads a pinned Wikipedia APK from
F-Droid, boots a Pixel 6 / API 33 emulator with animations disabled, installs the APK and
runs the suite with JUnit output, which is then ingested into
[TestPulse](https://github.com/Mohanad49/testpulse).

The schedule is not decoration. Flake detection needs history, and a push-only trigger
produces none between pushes, this suite went two months without a run. An emulator suite
is also the one most likely to break with nobody touching it, because a new system image
or a slower runner is enough; nightly is what turns that into a dated signal instead of a
surprise found months later.

Ingest runs on `always()`, so a red run is recorded too, a flake history assembled only
from green runs describes a suite that never fails. It is skipped on pull requests, where
a branch that may never merge would pollute the history, and it checks the secret by
presence first so a fork PR gets a warning rather than a red build for a credential it
cannot have.

**CI runs `.maestro/tests/`, not `run_all.yaml`, and that is the whole reason the data is
usable.** `run_all.yaml` chains the three journeys with `runFlow`, which Maestro reports
as a single JUnit test case:

```xml
<testsuite tests="1" time="183.302">
  <testcase id="run_all" name="run_all" file=".maestro/run_all.yaml" time="183.242"/>
</testsuite>
```

One case, one duration, one verdict. If `language_switch` starts failing intermittently,
that arrives downstream as *`run_all` is flaky*, which identifies nothing and cannot be
acted on. Pointing at the directory gives each journey its own test id, its own history
and its own flake verdict, and turns one meaningless 183 s number into three honest ones.
`run_all.yaml` stays for local use, where a single pass/fail is exactly what you want.

Two details in that workflow are there because of what went wrong getting it green:

- **`captive_portal_detection_enabled` is turned off before the run.** A fresh emulator
  tries to reach Google's connectivity-check endpoint, and until it gives up, the app's
  own network calls behave unpredictably, which showed up as an article that
  intermittently failed to load and looked exactly like a flaky assertion. It went in
  under the commit message *"Fixing CI Timeout"*, which is what it looked like at the
  time.
- **The APK version is pinned** to a specific F-Droid build. Moving to a newer one
  already required changing the flows once, when element text shifted underneath them.
  That is the argument for pinning: an upstream release should not be able to turn this
  suite red overnight with nothing changed on this side, because a mobile suite that
  fails for reasons outside its own repository stops being read.

Screenshots are captured at each flow's assertion point and retained as artifacts.

## License

[MIT](LICENSE)
