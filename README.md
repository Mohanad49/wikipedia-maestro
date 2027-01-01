# Wikipedia Android: Mobile UI Automation

[![Maestro Mobile Tests](https://github.com/Mohanad49/wikipedia-maestro/actions/workflows/maestro.yml/badge.svg)](https://github.com/Mohanad49/wikipedia-maestro/actions/workflows/maestro.yml)
[![Appium Mobile Tests](https://github.com/Mohanad49/wikipedia-maestro/actions/workflows/appium.yml/badge.svg)](https://github.com/Mohanad49/wikipedia-maestro/actions/workflows/appium.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)

Mobile UI tests for the
[Wikipedia Android app](https://github.com/wikimedia/apps-android-wikipedia), written in
[Maestro](https://maestro.mobile.dev/) and run on a real Android emulator in CI. Two of
the three journeys are also written in [Appium](https://appium.io/) with Java, against the
same APK on the same emulator, so the comparison below rests on measurements.

The app under test is a genuine open-source production app pulled from F-Droid at a
pinned version, not a demo built to be automated. Its onboarding changes between
releases, its search results are network-dependent, and nothing in it was designed to
make a test's life easier. That is the whole reason it is the target.

---

## Why Maestro rather than Appium

I started this work in Appium and moved it. The comparison is worth being explicit about,
because "we use Appium" is still the default answer in most QA job descriptions. To check
it, I wrote two of the flows again in Appium, in [`appium/`](appium), asserting the same
title and the same language name.

| | Appium | Maestro |
|---|---|---|
| Setup | JDK, Node, server, driver, client library, capabilities | Java and one install script |
| A flow | A short test method, on page objects and setup code you write yourself | A YAML file that reads like the steps |
| Waiting | Explicit waits, and flakes when you forget one | Built into every command |
| Breadth | iOS, Android, web, desktop, any language | iOS and Android, YAML only |

Maestro's implicit waiting is the part that matters. Most mobile flakiness is a race
between the test and an animation, and Appium leaves avoiding that race to the test author,
so it gets forgotten, and the suite develops an intermittent failure nobody can reproduce
locally. Maestro retries and waits by default, which removes the entire category.

What that costs is real and worth stating: YAML is not a programming language. There is
no clean way to express complex conditional logic, and once a flow needs it, the flow is
probably testing too much. For suites that need it, Appium is still the answer.

### What the port measured

All of these numbers come from this repository's CI.

| | Appium | Maestro |
|---|---|---|
| Code for these two flows | 283 lines of Java and a 60-line `pom.xml` | 98 lines of YAML |
| Installing the tool | About 9 s, then 3 to 15 s to fetch libraries and compile | About 6 s |
| `search_article` | 44 s (33 to 46) | 98 s (67 to 131) |
| `language_switch` | 26 s (25 to 34) | 58 s (41 to 77) |

Lines leave out blanks and comments. Test times are medians, with the fastest and slowest
run in brackets: [three Appium runs of one commit](https://github.com/Mohanad49/wikipedia-maestro/actions/runs/53187253870)
on 1 January 2027, and 24 green Maestro runs from 16 December 2026 to that day. Each time
covers the whole test, from clearing and launching the app to the end. Starting Maestro or
the Appium server, which happens once per run, is not included. Hosted runners vary a lot,
so read these as rough sizes.

Maestro is the slower one here for two reasons I can point at. An `optional: true` tap on
something that is not there waits about 7 seconds before it moves on, which comes to about
25 seconds of `search_article` and 7 of `language_switch`. And each tap that does find its
target takes about 3 seconds, which includes Maestro's own waiting around it.

### What the port confirmed, and what it corrected

- **Maestro is less to write and less to install.** Confirmed. The two Appium test methods
  are as short as the YAML, but they stand on page objects, a session and a server that
  Maestro does not ask for.
- **Waiting is written once, not at every step.** An earlier version of this README said
  Appium leaves every wait to the test author. With page objects it is less than that: the
  waiting is in one base class,
  [`Screen.java`](appium/src/test/java/wikipedia/screens/Screen.java), and the two tests
  contain none. Somebody still has to write that class and get it right.
- **The race is real, and the port had one.** After its "Introducing Wikipedia games"
  dialog is closed, the app shows a message bar at the bottom of the article for a few
  seconds. My first swipe started on that bar, so the page did not move, and Appium reported
  nothing wrong. Once the test checked that the page moved, it failed whenever the
  swipe came before the bar was gone. The swipe now starts above the bar.
- **The limit on conditional logic is real, and `search_article` reached it.** Wikipedia
  puts some installs in a beta search experiment, where the first tap on a suggestion opens
  a results page instead of the article. In YAML I retry the tap until the article opens. In
  Java the test looks at which screen came up and does what that screen needs.

## The flows

Three journeys, each starting from a cleared app state so no flow depends on another
having run.

| Flow | Written in | What it exercises |
|---|---|---|
| `search_article` | Maestro, Appium | Search for *Albert Einstein*, open the article, confirm the title rendered, scroll the body |
| `reading_list` | Maestro | Search for *Nikola Tesla*, save the article, confirm the control flips to **Remove from Saved** |
| `language_switch` | Maestro, Appium | Add Arabic in settings and confirm the UI shows **العربية**: a right-to-left script, which is where localisation actually breaks |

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

The Appium tests assert the same title and the same **العربية**, and are stricter in two
places. They check that the page moved after the scroll, which the Maestro flow does not.
And they look for العربية in the list of added languages only. The language picker shows
the same word before anything is added, and the Maestro assertion does not say which of the
two screens it means.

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

appium/
├── pom.xml                        Java 21, TestNG, AssertJ and the Appium client, all pinned
└── src/test/java/wikipedia/
    ├── screens/                   page objects, one class per screen
    │   ├── Screen.java            the base class: every wait and every tap goes through it
    │   ├── HomeScreen.java        onboarding and the bottom tabs
    │   ├── SearchScreen.java      search, with the beta experiment handled
    │   ├── ArticleScreen.java
    │   └── LanguagesScreen.java
    └── tests/
        ├── TestBase.java          starts the server and a clean session, saves evidence on failure
        ├── SearchArticleTest.java
        └── LanguageSwitchTest.java
```

## Running it locally

Requires [Maestro](https://maestro.mobile.dev/getting-started/installing-maestro) and a
running Android emulator with the Wikipedia app installed.

```bash
maestro test .maestro/tests/search_article.yaml   # one flow
maestro test .maestro/run_all.yaml                # all three
maestro studio                                    # inspect the live view tree
```

The Appium tests need the same emulator with the app installed, plus JDK 21 or newer,
Maven, Node 24.15 or newer and `ANDROID_HOME` set. They start and stop the Appium server themselves.

```bash
npm install -g appium@4.1.0
appium driver install --source=npm appium-uiautomator2-driver@10.8.8
mvn -f appium/pom.xml test                            # both tests
mvn -f appium/pom.xml test -Dtest=SearchArticleTest   # one test
```

A failed test leaves a screenshot and the page source in `appium/target/failures/`, and the
server log is `appium/target/appium.log`.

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

Three details in that workflow are there because of what went wrong getting it green:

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

- **Android's own error dialogs are turned off with `hide_error_dialogs`.** On a slow start
  the emulator can open "System UI isn't responding" or "Pixel Launcher isn't responding"
  over the app. It turned the nightly of 18 December red, and later an Appium run, with
  nothing wrong in the app or the tests. With the setting on, Android closes the frozen app
  instead of asking. That applies to Wikipedia too, so if it freezes its test still fails.

Screenshots are captured at each flow's assertion point and retained as artifacts.

**The Appium tests run in a workflow of their own**, on the same triggers, with the same
APK, emulator settings and preparation steps. The server and the driver are pinned to exact
versions. JUnit XML and the server log are uploaded from every run, and a screenshot and the
page source from every failed test. Nothing is retried. These results are not sent to
TestPulse yet.

**A monthly keepalive protects the schedule.** GitHub disables scheduled workflows after 60
days without a commit, which would stop the nightly runs without telling anyone.
`keepalive.yml` checks once a month and pushes an empty commit only if the last one is at
least 45 days old.

## License

[MIT](LICENSE)
