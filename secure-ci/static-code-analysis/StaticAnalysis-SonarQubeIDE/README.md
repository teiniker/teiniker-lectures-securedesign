# SonarQube for IDE

**SonarQube for IDE** (formerly **SonarLint**) is a free IDE extension by
SonarSource, which analyzes our code **while we write it**. It finds bugs,
code smells, and security issues and shows them directly in the editor,
like spelling mistakes in a word processor.

SonarQube for IDE is available for VS Code, the JetBrains IDEs (e.g.
IntelliJ IDEA), Eclipse, and Visual Studio. It supports many languages,
e.g. Java, JavaScript/TypeScript, Python, C#, C/C++, Go, PHP, HTML, and
infrastructure as code (Docker, Kubernetes).

In contrast to the tools in the other examples (PMD, SpotBugs, SonarQube
Server), which run **after** the code is written (e.g. in a build or a
CI/CD pipeline), SonarQube for IDE gives feedback **immediately**. This
follows the idea of **shift left**: the earlier a problem is found, the
cheaper it is to fix.


## Setup

We install the extension from the VS Code Marketplace:

1. Open the **Extensions** view (`Ctrl+Shift+X`).
2. Search for **SonarQube for IDE** (published by SonarSource).
3. Click **Install**.

![](figures/VSExtension-SonarQubeIDE.png)

After the installation, the **Get Started** walkthrough explains the most
important features.

The extension comes with everything it needs:

* A bundled **Java Runtime Environment** (Java 21) to run the analysis
    engine. A different Java installation can be configured with the
    setting `sonarlint.ls.javaHome`.

* The **analyzers** for all supported languages (e.g. `sonarjava.jar`,
    `sonarpython.jar`, `sonarjs.jar`), so no server is needed.

**Java projects** need one additional extension: **Language Support for
Java by Red Hat** (`redhat.java`). SonarQube for IDE requests the
**classpath**, the Java version, and the JDK of the project from this
extension. Without it, Java files are not analyzed.

## Using SonarQube for IDE

### Daily Work

When we open or edit a file, SonarQube for IDE analyzes it automatically
(**automatic analysis**):

* Issues are **underlined** in the editor and listed in the **Problems**
    view and the **SonarQube Findings** view.

* Hovering over an issue shows the message. **Show Rule Description**
    explains why it is a problem, with compliant and noncompliant code
    examples.

* For some issues, a **Quick Fix** (light bulb, `Ctrl+.`) can fix the code
    automatically.

* For issues with several locations (e.g. a null value which is assigned
    in one place and dereferenced in another), the **SonarQube Issue
    Locations** view shows the data flow.

Useful commands (`Ctrl+Shift+P`):

| Command                                     | Description                        |
|---------------------------------------------|------------------------------------|
| `SonarQube: Analyze Current File with ...`  | Analyzes the open file             |
| `SonarQube: Analyze Changed Files with ...` | Analyzes all changed files (Git)   |
| `SonarQube: Scan for Hotspots in Folder`    | Searches a folder for hotspots     |
| `SonarQube: Focus on New Code`              | Shows only issues in new code      |
| `SonarQube: Show Supported Languages ...`   | Lists the languages and analyzers  |

With **Focus on New Code**, only issues in recently changed code are
shown. This is helpful in legacy projects with many existing issues: we
make sure that at least **new code is clean** ("clean as you code").

We can try it with the analysis target of the other examples: when we
open `StaticAnalysis-Target` in VS Code, the classes like `BadPractice`,
`ErrorHandling`, and `Security` are underlined immediately, e.g. for the
`NullPointerException` in `BadPractice` or the predictable
`java.util.Random` in `Security`.


### Configuring the Rules

By default, SonarQube for IDE uses the rule set **Sonar way**, which is
the default quality profile of SonarQube. Single rules can be switched on
or off, or configured, in the **Rules** view or in `settings.json`:

```json
"sonarlint.rules": {
    "java:S106": {
        "level": "off"
    },
    "java:S107": {
        "level": "on",
        "parameters": {
            "max": "5"
        }
    }
}
```

Each rule has a key like `java:S106` (here: "Standard outputs should not
be used directly to log anything", i.e. `System.out`). The descriptions
of all rules are available at [rules.sonarsource.com](
https://rules.sonarsource.com/java/).

Further settings:

* `sonarlint.testFilePattern`: Glob pattern for **test files**, which are
    analyzed with test-specific rules.

* `sonarlint.analysisExcludesStandalone`: Glob pattern for files which
    should **not** be analyzed (e.g. generated code).

### How SonarQube for IDE Works

* **Local analysis**: The analysis runs completely on our machine, in a
    local **language server** process started by the extension. The code
    is not sent to a server (in standalone mode).

* **Source code analysis**: The analyzers parse the **source code** into
    a syntax tree and apply the rules to it, including data flow analysis
    within a method (e.g. for null pointer dereferences). In contrast to
    SpotBugs, the project's own bytecode is not analyzed. But for Java,
    the analyzer uses the compiled classes and libraries on the
    **classpath** to resolve types, e.g. to know that `s` is a
    `java.lang.String`. That's why it needs the classpath from the Red Hat
    Java extension.

* **Rules from the analyzers**: The rules are part of the bundled
    analyzers, the same analyzers which are used by SonarQube Server and
    SonarQube Cloud. Therefore, the IDE and the server report the same
    issues for the same rules.

* **Secrets detection**: Besides bugs and vulnerabilities, the extension
    detects **secrets** in the code, e.g. API keys or passwords.

### Standalone Mode and Connected Mode

By default, SonarQube for IDE runs in **standalone mode** with the local
rule set. In **connected mode**, the extension is connected to a
**SonarQube Server** or **SonarQube Cloud** project:

* The **quality profile** of the server (the team's rule set) is used
  instead of the local configuration, so all developers use the same
  rules.

* Issues which were marked as false positive or accepted on the server
  are also hidden in the IDE.

* **Taint vulnerabilities** are shown in the IDE. They are detected by a
  deeper analysis on the server, which follows user input across
  methods and classes to dangerous sinks (e.g. SQL injection).

* Additional languages and features become available (e.g. **AI
  CodeFix**, which suggests fixes generated by an LLM; it depends on the
  edition of the server).

The connection is created with the command `SonarQube: Connect to
SonarQube Server` (or Cloud) and needs an **access token**. The token is
stored in the IDE's secret storage; it must never be stored in a settings
file which is committed to the repository.


## References

* [SonarQube for VS Code Documentation](
    https://docs.sonarsource.com/sonarqube-for-vs-code/)
* [VS Code Marketplace: SonarQube for IDE](
    https://marketplace.visualstudio.com/items?itemName=SonarSource.sonarlint-vscode)
* [Sonar Rules for Java](https://rules.sonarsource.com/java/)

*Egon Teiniker, 2017-2026, GPL v3.0*
