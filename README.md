# J-Aide

J-Aide is a local AI-powered developer assistant consisting of a Spring Boot backend and an IntelliJ IDEA plugin.

The plugin sends selected source code, runtime errors, and editor context to the local backend. The backend uses Ollama and Qwen2.5-Coder to generate structured responses that are displayed inside the J-Aide Tool Window.

J-Aide follows an explicit user-control model: AI suggestions never modify project files automatically. Code changes are applied only after a deliberate user action and additional safety checks.

## MVP Scope

The `v0.1.0-mvp` release includes:

- `Explain Selected Code` with `FAST`, `SMART`, and `DEEP` explanation modes;
- `Improve Selected Code` with structured preview, Copy Code, Diff View, explicit Apply, safety checks, and Undo;
- `Explain Runtime Error` for selected editor text, console output, and clipboard input;
- `Generate Tests` with structured preview and generated test code copying;
- `Check AI Setup` through the Tools menu and the J-Aide Tool Window;
- local Spring Boot backend integration with Ollama;
- quick backend/provider/model diagnostics through `GET /backend-info`;
- full AI readiness diagnostics with trial generation through `GET /ai/health`.

### Scope Freeze

The feature scope of `v0.1.0-mvp` is frozen.

New functionality must not be added to the MVP unless it fixes a confirmed release-blocking defect.

The following improvements are not required for the MVP release:

- guided remediation and automatic Ollama problem fixing;
- onboarding wizard;
- automatic test file creation;
- cloud AI providers and managed model runtime;
- streaming responses;
- RAG and project-wide context;
- Mentor View;
- telemetry, request history, and production security.

These items remain in the Post-MVP or Future Research backlog.

## Tech Stack

- Java 21
- Spring Boot
- Spring Web
- Maven
- LangChain4j
- Ollama
- Qwen2.5-Coder 7B

## Running the Application

### Requirements

- Java 21
- Ollama
- The `qwen2.5-coder:7b` model
- Windows PowerShell for the commands below

Verify the installed Java version:

```powershell
java -version
```

Verify that Ollama is available:

```powershell
ollama --version
```

Check the installed models:

```powershell
ollama list
```

The expected model is:

```text
qwen2.5-coder:7b
```

If the model is missing, download it:

```powershell
ollama pull qwen2.5-coder:7b
```

### Start Ollama

Run one Ollama server instance only.

Use either the Ollama desktop application or start the server manually:

```powershell
ollama serve
```

Do not start `ollama serve` if another Ollama process is already listening on port `11434`.

### Build the Backend

From the repository root:

```powershell
cd .\j-aide

.\mvnw.cmd clean verify
```

The command builds all backend modules, runs the tests, and creates the executable JAR:

```text
j-aide-app\target\j-aide-app-0.1.0.jar
```

### Run the Backend

```powershell
cd .\j-aide

java -jar .\j-aide-app\target\j-aide-app-0.1.0.jar
```

By default, the backend starts at:

```text
http://localhost:8080
```

Verify that it is running:

```powershell
Invoke-RestMethod http://localhost:8080/backend-info |
    ConvertTo-Json -Depth 10
```

The response should contain:

```text
backendVersion: 0.1.0
status: UP
```

The backend uses Ollama with `qwen2.5-coder:7b` and a low temperature of `0.1` to reduce response variance.

## API Endpoints

### GET /backend-info

Returns backend metadata, default settings, available endpoints, and supported capabilities.
Example curl request:

```bash
curl http://localhost:8080/backend-info
```

Example response:

```json
{
  "metadata": {
    "backendName": "J-Aide",
    "backendVersion": "0.1.0",
    "status": "UP"
  },
  "defaults": {
    "defaultMode": "SMART",
    "defaultLanguage": "JAVA"
  },
  "llmInfo": {
    "llmProvider": "OLLAMA",
    "llmModel": "qwen2.5-coder:7b"
  },
  "health": {
    "backendStatus": "READY",
    "providerStatus": "READY",
    "modelStatus": "READY",
    "providerVersion": "0.30.10",
    "responseTimeMs": 104,
    "message": "AI provider and configured model are available."
  }
}
```
Current `/backend-info` health behavior:

- Performs a quick health check without sending a trial generation request to the model.
- `backendStatus` reports whether the J-Aide backend is ready.
- `providerStatus` reports whether the configured AI provider is reachable.
- `modelStatus` reports whether the configured model is present in the provider.
- `providerVersion` reports the detected Ollama version when available.
- If Ollama is unavailable, `providerStatus` becomes `FAILED` and `modelStatus` becomes `UNKNOWN`.
- If Ollama is reachable but the configured model is missing, `providerStatus` remains `READY` and `modelStatus` becomes `FAILED`.
- Automatic Ollama startup, model downloads, and environment repair are not performed.

### GET /ai/health

Runs a full AI setup health check, including a trial generation request to the configured model.

Example curl request:

```bash
curl http://localhost:8080/ai/health
```

Example response:

```json
{
  "backendStatus": "READY",
  "providerStatus": "READY",
  "modelStatus": "READY",
  "providerVersion": "0.30.10",
  "responseTimeMs": 3187,
  "message": "AI provider and configured model are ready."
}
```

Current `/ai/health` behavior:

- Performs the provider reachability and configured model checks.
- Stops before trial generation if the provider or model prerequisite check fails.
- Sends a lightweight trial generation request when the prerequisites are ready.
- Reports `READY` only after the trial generation succeeds.
- May take longer than `/backend-info` because Ollama may need to load the model.
- Reports the full check duration in `responseTimeMs`.
- Does not automatically start Ollama, download a missing model, or change local environment settings.

Optional diagnostic metadata is available through `GET /ai/health?diagnostics=true`.

- Without the parameter, `/ai/health` preserves the original six response fields for compatibility with older plugins.
- With `diagnostics=true`, the response also includes `diagnosticCode` and `configuredModel`.
- The `health` section of `/backend-info` preserves its original six fields.
- Diagnostic codes distinguish a missing model (`MODEL_NOT_FOUND`), a failed trial generation (`MODEL_TRIAL_FAILED`), and an invalid model list (`INVALID_PROVIDER_RESPONSE`).
- Provider version and model-list checks report HTTP error responses as `PROVIDER_HTTP_ERROR`. Other `RestClientException` failures remain grouped under `PROVIDER_UNREACHABLE`.
- The updated plugin also accepts older backend responses without diagnostic metadata.

Example request with diagnostic metadata:

```bash
curl "http://localhost:8080/ai/health?diagnostics=true"
```

### POST /ai/explain

Explains a source code snippet and returns a structured AI response with metadata and context.
Example curl request:

```bash
curl -X POST http://localhost:8080/ai/explain \
  -H "Content-Type: application/json" \
  -d "{\"code\":\"public class Test {}\",\"mode\":\"SMART\",\"language\":\"java\"}"
```

Example request:

```json
{
  "code": "public class Test {}",
  "mode": "SMART",
  "language": "java",
  "fileName": "Test.java",
  "lineStart": 1,
  "lineEnd": 1,
  "projectName": "TESTING",
  "moduleName": "app",
  "pluginVersion": "0.1.0",
  "ideVersion": "26.2"
}
```

Example response:

```json
{
  "success": true,
  "explanation": {
    "summary": "Short explanation",
    "details": "Detailed explanation",
    "complexity": "easy",
    "suggestion": "Improvement suggestion",
    "bestPractice": "Relevant best practice",
    "riskHint": "Possible risk",
    "confidence": "high",
    "codeSmell": "Code quality note",
    "inputType": "code"
  },
  "metadata": {
    "traceId": "generated-trace-id",
    "backendVersion": "0.1.0",
    "responseTimeMs": 1234,
    "retried": false
  }
}
```

### POST /ai/improve

Improves selected source code and returns a structured AI response. The endpoint does not modify user files.

Example request:

```json
{
  "code": "public int sum(int a, int b) {\n    return a + b;\n}",
  "mode": "SMART",
  "language": "java",
  "fileName": "Calculator.java",
  "lineStart": 1,
  "lineEnd": 3,
  "projectName": "j-aide-test",
  "moduleName": "app",
  "pluginVersion": "0.1.0",
  "ideVersion": "2025.1"
}
```

Example response:

```json
{
  "success": true,
  "improvement": {
    "summary": "Improved readability and clarified the method intent.",
    "improvedCode": "public int sum(int firstNumber, int secondNumber) {\n    return firstNumber + secondNumber;\n}",
    "changes": [
      "Renamed method parameters to make their purpose clearer."
    ],
    "riskHint": "The method behavior is unchanged.",
    "confidence": "high"
  },
  "metadata": {
    "traceId": "example-trace-id",
    "backendVersion": "0.1.0",
    "responseTimeMs": 1234,
    "retried": false
  }
}
```

The IntelliJ plugin displays the original and improved code together with the change descriptions, risk hint, and confidence. The user can copy the suggestion, open the Diff View, or apply it explicitly. Before applying, the plugin verifies that the original selected text still matches the current document. Applied changes can be reverted through IntelliJ Undo.

### POST /ai/tests

Generates JUnit 5 / Mockito-style test code for explicitly selected source code and returns a structured AI response.

This endpoint supports the implemented `Generate Tests` IntelliJ plugin action. The plugin displays the generated test code in a structured preview and allows the user to copy it. The MVP does not create test files automatically and does not modify user code.

Generate Tests sends explicitly selected source code together with limited structural metadata:

- `code` contains only the source code explicitly selected by the user.
- `structuralContext` contains minimal structural metadata extracted by the plugin, such as package, enclosing class declaration, and selected method signature.
- Structural metadata can reveal package and class names and method parameter or return types even when their declarations are outside the selection.
- `structuralContext` must not contain unselected method bodies or neighboring implementation code.
- `surroundingContext` is part of the transport contract for future compatibility but is empty by default.
- The current backend does not include `surroundingContext` in the AI prompt.
- The selected source code is the boundary for raw source; the structural metadata described above is also sent with the request.
- Before the first Generate Tests request in a project, the plugin asks for approval. It discloses that selected code, structural details (including details outside the selection), project/module/file names, and line numbers go to the local backend and its configured AI provider. Plugin and IDE versions go to the backend.
- Canceling sends no request. Approval is stored for that project and reused after restarting the IDE.
- The `Revoke Generate Tests Approval` button in the J-Aide Tool Window clears approval for the current project. The next Generate Tests request shows the disclosure again.

Example request:

```json
{
  "code": "public int sum(int a, int b) {\n    return a + b;\n}",
  "structuralContext": "package com.example\nclass Calculator\nint sum(int a, int b)",
  "surroundingContext": "",
  "mode": "SMART",
  "language": "java",
  "fileName": "Calculator.java",
  "lineStart": 5,
  "lineEnd": 7,
  "projectName": "j-aide-test",
  "moduleName": "app",
  "pluginVersion": "0.1.2",
  "ideVersion": "2025.1"
}
```

Example response:

```json
{
  "testResult": {
    "summary": "Tests for the sum method of Calculator",
    "testCode": "import static org.junit.jupiter.api.Assertions.assertEquals;\n\nimport org.junit.jupiter.api.Test;\n\nclass CalculatorTest {\n\n    @Test\n    void testSumWithPositiveNumbers() {\n        Calculator calculator = new Calculator();\n        assertEquals(5, calculator.sum(2, 3));\n    }\n}",
    "testFramework": "JUnit 5",
    "coveredScenarios": [
      "sum of two positive numbers"
    ],
    "riskHint": "No explicit risks detected",
    "confidence": "high"
  },
  "rawJson": null,
  "success": true,
  "metadata": {
    "traceId": "example-trace-id",
    "backendVersion": "0.1.2",
    "responseTimeMs": 11109,
    "retried": false
  }
}
```

Current status:

- Backend endpoint `POST /ai/tests` is implemented.
- IntelliJ plugin action `Generate Tests` is implemented.
- The plugin displays a structured test generation preview.
- Generated test code can be copied from the preview.
- The endpoint returns `summary`, `testCode`, `testFramework`, `coveredScenarios`, `riskHint`, and `confidence`.
- Generated `testCode` is validated to reject markdown-fenced output and is expected to contain a complete test class with required imports when sufficient context is available.
- Generate Tests uses a language-aware request and prompt flow.
- The plugin extracts minimal `structuralContext` through UAST without sending neighboring method bodies.
- Java and Kotlin structural-context behavior is covered by automated plugin regression tests.
- Default-package Java files omit the package line from `structuralContext`.
- The backend includes `structuralContext` in the actual test-generation AI prompt.
- `surroundingContext` remains empty by default and is not included in the current AI prompt.
- Empty `riskHint` values are normalized to a safe default message.
- Automatic test file creation and direct project modification are not included in the MVP.
- Backend unit tests, IntelliJ plugin automated tests, full regression suites, and end-to-end Sandbox runtime smoke tests are used to verify the flow.

### POST /ai/explain-error

Explains a runtime error, exception stack trace, or application log and returns a structured AI response.

This endpoint is intended for analyzing errors such as Java exceptions, Spring Boot startup failures, Maven errors, Docker errors, database connection errors, and similar runtime diagnostics.

Example request:

```json
{
  "errorText": "java.lang.NullPointerException: Cannot invoke \"String.length()\" because \"name\" is null\n    at com.example.UserService.getNameLength(UserService.java:12)\n    at com.example.UserController.getUser(UserController.java:25)",
  "mode": "SMART",
  "language": "java",
  "fileName": "UserService.java",
  "lineStart": 12,
  "lineEnd": 12,
  "projectName": "j-aide-test",
  "moduleName": "app",
  "pluginVersion": "0.1.0",
  "ideVersion": "2025.1"
}
```

Example response:

```json
{
  "success": true,
  "errorExplanation": {
    "summary": "Short explanation of what happened",
    "likelyCause": "Most probable root cause",
    "whereToLook": "Class, method, configuration, dependency, port, database, Docker, or Spring bean to inspect",
    "suggestedFixes": [
      "Suggested fix step 1",
      "Suggested fix step 2"
    ],
    "riskHint": "Possible risk or side effect to consider",
    "confidence": "high"
  },
  "metadata": {
    "traceId": "generated-trace-id",
    "backendVersion": "0.1.0",
    "responseTimeMs": 1234,
    "retried": false
  }
}
```

Current status:

- Backend endpoint `POST /ai/explain-error` is implemented.
- Runtime error explanation prompt is implemented.
- The endpoint was tested manually through Postman.
- IntelliJ plugin action `J-Aide: Explain Runtime Error` is implemented.
- The plugin can explain selected error text from the editor.
- The plugin can also explain error text copied to the clipboard through `Tools > J-Aide > J-Aide: Explain Runtime Error`.
- The plugin action is also available from the console popup menu for build output and runtime logs.
- Runtime error input is validated before sending the request: regular source code is rejected with a warning, while stack traces, compiler errors, and build logs are accepted.
- Runtime error explanations are displayed in the J-Aide Tool Window using a structured preview panel aligned with the existing Explain/Improve UI style.
- The endpoint returns structured error explanation with summary, likely cause, where to look, suggested fixes, risk hint, confidence, and metadata.
- Full error text is not logged; backend logs request length, context metadata, success status, confidence, and response time.
- Runtime error explanation uses a dedicated error text length limit.
- Default maximum error text length is `15000` characters through `J_AIDE_ERROR_MAX_LENGTH`.
- Plugin-side runtime error input validation supports JVM, Java/Kotlin compiler errors, JavaScript/Node.js, SQL, XML/config, and common system log markers.

## Explain Modes

J-Aide currently supports three explanation modes for source code explanation:

- `FAST` — short and quick explanation.
- `SMART` — balanced explanation, used by default.
- `DEEP` — more detailed explanation.

Current mode behavior:

- `POST /ai/explain` uses `FAST`, `SMART`, and `DEEP` to select different prompt templates.
- `POST /ai/improve` currently uses one dedicated improve prompt template.
- `POST /ai/explain-error` currently uses one dedicated runtime error explanation prompt template.
- The `SMART` explain prompt is strengthened to reduce inaccurate claims and better highlight nullable calls, weak names, and `System.out.println` usage.

In the IntelliJ plugin, the selected Explain mode is controlled from the J-Aide Tool Window. The default mode is `SMART`.

The Explain mode selector is shown only for `J-Aide: Explain Selected Code` previews. It is hidden for Improve Code and Explain Runtime Error previews because those flows use dedicated prompt templates.

## Supported Languages

Currently supported languages:

- `JAVA`
- `KOTLIN`
- `SQL`
- `XML`
- `JAVASCRIPT`
- `PLAIN_TEXT`

If an unknown language is provided, the backend falls back to `PLAIN_TEXT`.

## Response Structure

The `/ai/explain` response is organized into several blocks:

- `explanation` — structured AI explanation.
- `metadata` — technical response metadata.
- `effectiveContext` — normalized backend values used for processing.
- `fileContext` — source file and project context.
- `requestContext` — original values received from the client.

## Observability

Each `/ai/explain` response contains technical metadata:

- `traceId` — request trace identifier used in logs.
- `responseTimeMs` — total backend response time in milliseconds.
- `retried` — indicates whether the backend had to retry parsing the AI response.

## Validation

The backend validates incoming `/ai/explain` requests.

Examples of validation rules:

- `code` must not be empty.
- `code` must not exceed the configured maximum length.
- `lineStart` and `lineEnd` must be greater than or equal to `1`.
- `lineStart` must be less than or equal to `lineEnd`.
- Optional text fields must not be blank when provided.

## Project Status

Current status:

- J-Aide `v0.1.3` is the current stable patch-release baseline.
- The current `main` branch includes optional AI health diagnostics and missing-model guidance added after `v0.1.3`; these changes are not yet released.
- The original `v0.1.0-mvp` release remains frozen and is not rewritten or retagged.
- The Spring Boot backend and IntelliJ plugin are implemented and connected end-to-end.
- Explain Selected Code supports `FAST`, `SMART`, and `DEEP` modes.
- Improve Selected Code supports structured preview, code copying, Diff View, explicit Apply, safety checks, and Undo.
- Explain Runtime Error supports editor selection, console selection, and clipboard fallback.
- Generate Tests supports structured preview, generated test code copying, language-aware generation, deterministic response validation, and minimal structural context.
- Generate Tests sends explicitly selected raw source together with minimal `structuralContext`; raw surrounding source is not sent automatically.
- Check AI Setup reports backend, provider, and model health through the IntelliJ Tool Window and the `Tools` menu.
- Backend flows are covered by automated Maven tests and runtime smoke testing.
- IntelliJ plugin behavior is covered by automated regression tests where test infrastructure exists, together with Sandbox runtime smoke testing.
- Java and Kotlin structural-context extraction is tested through IntelliJ fixture tests.
- The plugin was installed and verified in a regular IntelliJ IDEA instance outside the Gradle Sandbox.
- `0.1.x` development is limited to focused UX, correctness, validation, and stability improvements.
- Larger new capabilities belong to `0.2.0` or later.
- RAG context, Mentor View, cloud AI providers, automatic remediation, security expansion, and advanced project-wide analysis remain future work.

## IntelliJ Plugin MVP

The project includes an IntelliJ IDEA plugin MVP.

Current plugin capabilities:

In the current version, both `Tools > J-Aide` and the editor context menu's `J-Aide` submenu provide the same five actions: Explain Selected Code, Improve Selected Code, Generate Tests, Explain Runtime Error, and Check AI Setup. The first three remain visible but are disabled without selected text. Explain Runtime Error can use clipboard text when nothing is selected and is also available directly from the console context menu.

- Reads selected code from the editor.
- Sends selected code and editor context to the backend.
- Explain Selected Code, Improve Selected Code, and Generate Tests use a recognized editor PSI language with a file extension fallback; Explain Runtime Error uses a file name when available.
- Generate Tests uses the resolved source language to decide whether to run Java-specific checks on generated test code.
- Displays structured AI explanation in the J-Aide Tool Window.
- Allows selecting Explain mode (`FAST`, `SMART`, `DEEP`) from the J-Aide Tool Window for source code explanations.
- Rejects runtime error text in `J-Aide: Explain Selected Code` and suggests using `J-Aide: Explain Runtime Error`.
- Explains selected runtime errors, stack traces, and application logs through `J-Aide: Explain Runtime Error`.
- Supports clipboard fallback for runtime error explanation through `Tools > J-Aide > J-Aide: Explain Runtime Error`.
- Supports runtime error explanation directly from the console popup menu.
- Validates runtime error input to avoid sending regular source code to the error explanation flow.
- Displays runtime error explanations in a structured Tool Window preview aligned with the existing Explain/Improve UI style.
- Plugin UI labels, colors, and shared preview layout constants are centralized in dedicated configuration classes.
- Uses a shared action button factory for consistent borders, accent colors, sizes, and spacing across Tool Window, AI Health, Empty State, and Diff dialog actions.
- Wraps Tool Window actions adaptively when the panel becomes too narrow, without hiding available actions.
- Restores the previous Improve Preview when the Diff Viewer is closed or canceled.
- Hides the Tool Window after Apply only when the source code replacement completes successfully.
- Displays a dedicated Tool Window empty state when no AI result is available.
- The empty state provides clear guidance for Explain, Improve, Generate Tests, Runtime Error, and AI Setup flows.
- Provides a `Start with Code` button that hides the Tool Window and returns the user to the editor.
- After an IDE restart, IntelliJ restores the Tool Window visibility while J-Aide shows the safe empty state instead of restoring stale AI results or Apply context.
- Sends selected code to the backend for code improvement.
- Displays suggested improved code in the J-Aide Tool Window.
- Allows copying improved code through a dedicated `Copy Code` action without applying changes to the file.
- Improve Selected Code restores missing common indentation from the selected block before validation and preview; Diff and Apply use the same aligned code. A response that only removes this indentation is treated as a no-op.
- Provides `J-Aide: Generate Tests` through the `J-Aide` submenu in both the `Tools` menu and the editor context menu.
- Sends explicitly selected source code together with minimal `structuralContext` to the backend `POST /ai/tests` endpoint.
- Extracts `structuralContext` through UAST as minimal metadata such as package, enclosing class declaration, and selected method signature.
- Does not include neighboring method bodies or other unselected raw source in `structuralContext`.
- Keeps `surroundingContext` empty by default; raw surrounding source is not sent automatically.
- Displays generated test code in the J-Aide Tool Window through a dedicated Generate Tests Preview.
- Generate Tests Preview follows the same Tool Window UI style as Explain, Improve, and Runtime Error previews.
- Generate Tests Preview shows structured sections: status, summary, test framework, generated test code, covered scenarios, risk hint, and confidence.
- Generate Tests Preview reports completion in its status section without a separate success notification.
- The generated test code is shown as a preview; the plugin does not compile or run it.
- Generate Tests shows separate warnings for an AI response that could not be parsed and for empty generated test code; neither is displayed as a successful preview.
- Generate Tests Preview supports copying generated test code through the shared `Copy Code` button.
- Generate Tests MVP does not create test files automatically and does not modify user code.
- Provides `J-Aide: Check AI Setup` through the `J-Aide` submenu in both the `Tools` menu and the editor context menu.
- Provides a permanent `Check AI Setup` button in the J-Aide Tool Window.
- Opens the J-Aide Tool Window automatically when the check is started from either menu.
- Shows a loading state directly in the Tool Window while the AI setup check is running.
- Explains that the check may load the model into memory and run a short trial generation, so the first check may take longer.
- Displays the full AI health result directly in the Tool Window.
- Shows backend, provider, and model statuses together with the configured model name when available, Ollama version, response time, and diagnostic message.
- Uses colored health status indicators: `READY` is green, `DEGRADED` uses a warning color, `FAILED` is red, and `UNKNOWN` is gray.
- Displays a `Retry` action for backend connection errors and non-ready health results with `DEGRADED`, `FAILED`, or `UNKNOWN` statuses.
- Shows a `Recommended Action` when backend diagnostics confirm that the configured model is missing.
- Suggests an `ollama pull` command with the exact configured model name, to be run manually on the machine hosting Ollama.
- Limits model download guidance to confirmed missing-model results.
- Uses `GET /ai/health?diagnostics=true`, including a lightweight trial generation request when the provider and configured model are available.
- Reports unavailable Ollama and missing model states without requiring an IntelliJ or backend restart after the local AI setup is restored.
- Uses the Tool Window as the primary UX channel for AI setup checks instead of popup notifications.
- Uses Jackson for safe backend request serialization and response parsing.

### Build and Install the IntelliJ Plugin

From the repository root, open the plugin module:

```powershell
cd .\j-aide\j-aide-intellij-plugin
```

Build the installable plugin distribution:

```powershell
.\gradlew.bat buildPlugin
```

The generated plugin archive is located at:

```text
build\distributions\j-aide-intellij-plugin-0.1.0.zip
```

Do not extract the ZIP archive before installation.

Install the plugin in IntelliJ IDEA:

- Open `File -> Settings -> Plugins`.
- Open the plugin settings menu.
- Select `Install Plugin from Disk`.
- Choose `j-aide-intellij-plugin-0.1.0.zip`.
- Restart IntelliJ IDEA only if the IDE requests it.

Before using the plugin:

- Start Ollama.
- Start the J-Aide backend on `http://localhost:8080`.
- Open the J-Aide Tool Window.
- Run `Check AI Setup` and confirm that the backend, provider, and model statuses are `READY`.

The plugin was manually installed and verified in a regular IntelliJ IDEA instance outside the Gradle Sandbox.

Current request context sent by the plugin:

- `code`
- `mode`
- `language`
- `fileName`
- `lineStart`
- `lineEnd`
- `projectName`
- `moduleName`
- `pluginVersion`
- `ideVersion`

## IntelliJ Plugin Architecture

The IntelliJ plugin is organized by responsibility.

| Package        | Responsibility                                   |
|----------------|--------------------------------------------------|
| `config`       | Plugin configuration and constants               |
| `context`      | Extracting selected code and full editor context |
| `dto`          | Backend request and response DTOs                |
| `error`        | Plugin-specific exceptions and error handling    |
| `factory`      | Request creation and object construction         |
| `language`     | Resolves supported PSI language IDs with file extension fallback |
| `model`        | Internal plugin models                           |
| `notification` | User notifications inside IntelliJ IDEA          |
| `ui`           | J-Aide Tool Window and UI rendering              |

### Explain Code Flow

1. The user selects code in IntelliJ IDEA.
2. The user runs the Explain Code action.
3. The plugin extracts the selected code and editor context.
4. The plugin rejects selected runtime error text, stack traces, or logs and suggests using `J-Aide: Explain Runtime Error`.
5. Explain Code uses a recognized IntelliJ PSI language and falls back to the file extension when PSI is unavailable or unsupported.
6. The plugin builds a backend request JSON using Jackson.
7. The plugin sends the request to the J-Aide backend.
8. The backend returns a structured JSON response.
9. The plugin parses the response using Jackson.
10. The explanation is displayed in the J-Aide Tool Window.
11. If an error occurs, the plugin shows a friendly notification.

## Project Structure

```text
j-aide/
├── README.md
├── .env.example
├── .gitignore
└── j-aide/
    ├── pom.xml
    ├── j-aide-api/
    ├── j-aide-app/
    ├── j-aide-core/
    └── j-aide-intellij-plugin/
```

The repository contains the backend Maven multi-module project and the IntelliJ IDEA plugin module.

Module responsibilities:

| Module | Responsibility |
|---|---|
| `j-aide-api` | REST controllers, API DTOs, and global API error handling |
| `j-aide-app` | Spring Boot application entry point, backend configuration, and tracing filter |
| `j-aide-core` | AI service logic, prompt templates, backend properties, supported modes and languages |
| `j-aide-intellij-plugin` | IntelliJ IDEA plugin implementation |

## Capabilities Status

| Capability                       | Status          | Notes                                                                            |
| -------------------------------- | --------------- | -------------------------------------------------------------------------------- |
| Explain Selected Code            | Done MVP        | Structured explanation is displayed in the J-Aide Tool Window                    |
| Explain modes                    | Done MVP        | Supports `FAST`, `SMART`, and `DEEP`                                             |
| Explain input validation         | Done MVP        | Rejects runtime error text and redirects the user to the correct action          |
| Improve Selected Code            | Done MVP        | Backend flow, IntelliJ action, structured preview, and validation                |
| Copy improved code               | Done MVP        | Copies the suggestion without modifying the source file                          |
| Diff View                        | Done MVP        | Custom J-Aide dialog with the IntelliJ side-by-side Diff Viewer                  |
| Apply Improvement                | Done MVP        | Available from the Tool Window and Diff dialog with safety checks                |
| Undo applied improvement         | Done MVP        | Applied editor changes can be reverted through IntelliJ Undo                     |
| Improve response validation      | Done MVP        | Rejects blank, no-op, markdown-fenced, and incomplete responses                  |
| Explain Runtime Error            | Done MVP        | Supports stack traces, compiler failures, build output, and runtime logs         |
| Runtime error editor input       | Done MVP        | Reads selected error text from the active editor                                 |
| Runtime error clipboard fallback | Done MVP        | Available through `Tools > J-Aide > J-Aide: Explain Runtime Error`               |
| Runtime error console popup      | Done MVP        | Reads selected build output and runtime logs from the console                    |
| Runtime error input validation   | Done MVP        | Rejects regular source code and accepts supported diagnostic formats             |
| Generate Tests                   | Done MVP        | Sends selected source context to `POST /ai/tests`                                |
| Generate Tests preview           | Done MVP        | Displays summary, framework, code, scenarios, risk, and confidence               |
| Copy generated test code         | Done MVP        | Copies the generated test class from the Tool Window preview                     |
| Automatic test file creation     | Post-MVP        | The MVP does not create or modify project test files                             |
| Unified J-Aide menus             | Done MVP+       | Five shared actions in Tools and editor; selected-code actions disabled without selection |
| Check AI Setup from menus        | Done MVP+       | Opens the J-Aide Tool Window and runs the full setup check from either menu       |
| Check AI Setup from Tool Window  | Done MVP+       | Shows loading, result, error, and Retry for connection failures or non-ready statuses |
| Quick backend health             | Done MVP        | `/backend-info` checks backend, provider reachability, and model presence        |
| Full AI health check             | Done MVP        | `/ai/health` includes a lightweight trial generation request                     |
| AI setup recovery check          | Done MVP        | Restored Ollama or model availability is detected without restarting the backend |
| Colored health indicators        | Done MVP+       | READY is green, DEGRADED uses a warning color, FAILED is red, and UNKNOWN is gray |
| Missing model guidance           | Done MVP+       | Shows the configured model, a manual download recommendation, and Retry          |
| Automatic AI setup recovery      | Post-MVP        | Automatic startup, model download, and environment repair remain future work     |
| Structured backend responses     | Done MVP        | Explain, Improve, Runtime Error, and Generate Tests return structured data       |
| Request metadata                 | Done MVP        | Includes file, project, module, IDE, plugin, trace, and timing information       |
| Plugin notifications             | Done MVP        | Information, warning, and error notifications expire automatically               |
| Installable plugin ZIP           | Done MVP        | Built with `buildPlugin` and verified outside the Gradle Sandbox                 |
| Diff Viewer flicker              | Known Issue     | The Tool Window is hidden before opening the Diff Viewer                         |
| Explain mode persistence         | Done MVP        | The selected `FAST`, `SMART`, or `DEEP` mode persists between IDE sessions       |
| Tool Window empty state          | Done MVP+       | Shows guided startup content and `Start with Code` when no AI result is available |
| Unified action button styling    | Done MVP+       | Shared borders, accent colors, sizes, and spacing across plugin action buttons     |
| Adaptive Tool Window actions     | Done MVP+       | Visible actions wrap to additional rows when the Tool Window becomes narrow        |
| Diff Viewer cancellation UX      | Done MVP+       | Closing or canceling the dialog restores the previous Improve Preview              |
| Safe Apply completion UX         | Done MVP+       | The Tool Window hides only after the source replacement succeeds                   |
| Last-view persistence            | Post-MVP        | AI previews and Apply context are not restored after an IDE restart              |
| RAG project context              | Future Research | Project-wide retrieval and context indexing                                      |
| Mentor View                      | Future Research | Architectural and educational project analysis                                   |
| Cloud AI providers               | Future Research | Alternative remote providers and managed runtime options                         |

## Known Limitations and Post-MVP Work

The following limitations apply to the current J-Aide `v0.1.3` stable baseline.

### Known Current Limitations

- Generate Tests displays and copies generated test code but does not create test files automatically.
- Generated test quality depends on the explicitly selected source code and the available structural metadata.
- Raw surrounding source is intentionally not sent automatically to improve test quality; `surroundingContext` remains empty by default.
- AI setup checks report problems but do not automatically start Ollama, download models, or repair environment settings.
- IntelliJ restores the J-Aide Tool Window visibility after restart, while J-Aide intentionally shows a safe empty state instead of restoring stale AI previews or Apply context.
- Opening the Diff Viewer may cause a short visual flicker while the Tool Window is hidden.
- Automated IntelliJ plugin regression tests are enabled for supported service and fixture-level behavior, but not every UI/action path is covered automatically; Sandbox runtime smoke testing remains part of regression verification.
- AI-generated improvements and tests must be reviewed by the user before use.

### Post-MVP Backlog

- Guided Ollama installation, model download, and environment remediation.
- Clearer guided AI health diagnostics and remediation instructions.
- Optional persistence for safe, non-actionable Tool Window previews; stale Apply context must not be restored.
- Automatic test file creation with explicit user confirmation.
- Expand generated-test semantic and compilation-oriented validation beyond the current deterministic checks.
- Strengthen semantic consistency validation of Improve Code descriptions against the actual code diff.
- Additional Runtime Error input formats and console integrations.
- Cleaner Tool Window mode and visibility state management.
- Expand automated IntelliJ plugin test coverage for action and UI integration while keeping Sandbox runtime smoke tests for end-to-end verification.

### Future Research

- RAG-based project context and project-wide indexing.
- Mentor View for architectural and educational analysis.
- Cloud AI providers and managed model runtimes.
- Streaming AI responses.
- Project history, telemetry, and advanced observability.
- Deeper IntelliJ project and build-system integration.

## IntelliJ Plugin Testing Notes

Automated tests are enabled in `j-aide-intellij-plugin`.

- The Gradle `test` task uses JUnit Platform with JUnit Jupiter and the JUnit Vintage engine.
- IntelliJ Platform and Java test frameworks support tests that depend on IDE APIs.
- Automated coverage includes service and validation logic, request factories, JSON handling, language resolution, and editor/structural-context extraction.
- Sandbox runtime smoke tests remain part of verification for UI rendering, threading, and end-to-end action flows. Automated tests do not cover every UI/action path.

From the repository root, run the plugin tests:

```powershell
cd .\j-aide\j-aide-intellij-plugin
.\gradlew.bat test
```

The standard `.\gradlew.bat build` also includes automated tests.

Reports are written under the plugin module:

- HTML report: `build/reports/tests/test/index.html`
- XML reports: `build/test-results/test/`

## Troubleshooting

### Maven Dependency Download Failure

If Maven reports that a dependency download was interrupted and the failure was cached locally, force Maven to download that dependency again.

```powershell
cd .\j-aide

.\mvnw.cmd -U dependency:get "-Dartifact=groupId:artifactId:version"
```

Replace `groupId:artifactId:version` with the dependency coordinates shown in the Maven error.

After the download succeeds, reload all Maven projects in IntelliJ IDEA.

### Maven Cannot Delete the Backend JAR

If `mvnw clean verify` cannot delete the backend JAR because it is being used by another process, stop the running backend before rebuilding.

- Find the PowerShell window where the backend is running.
- Stop the backend with `Ctrl + C`.
- Keep Ollama running.
- Run the Maven build again.

Windows cannot delete or replace the executable JAR while its Java process is still running.

### Ollama Uses the Wrong Model Directory

Use only one Ollama server process on port `11434`.

When using the Ollama desktop application, also check `Settings > Model location`. The application can use a saved model directory that differs from `OLLAMA_MODELS`.

Use `Browse` to select the existing directory containing the configured model, for example `C:\ollama-models`.

After changing the location, run `Check AI Setup` again and confirm that backend, provider, and model statuses are `READY`.

If Ollama tries to load models from an unexpected user-profile directory, stop the Ollama desktop application and any existing `ollama serve` process before starting it again with the correct model path.

```powershell
$env:OLLAMA_MODELS = "C:\ollama-models"

ollama serve
```

In another PowerShell window, verify the available models:

```powershell
ollama list
```

The expected model is:

```text
qwen2.5-coder:7b
```

Do not run the Ollama desktop server and a separate manual `ollama serve` process at the same time. Both processes use port `11434`, and the desktop application may start Ollama with a different model directory.

### AI Health Reports Provider Failed

If `Check AI Setup` reports backend `READY`, provider `FAILED`, and model `UNKNOWN`, inspect the diagnostic message and any `Recommended Action` shown in the Tool Window.

With `diagnosticCode=PROVIDER_UNREACHABLE`, the plugin suggests these manual checks:

- Make sure Ollama is running on its host machine and verify the Ollama base URL in the backend configuration.
- If Ollama fails to start, inspect its logs for a port conflict.
- If Ollama is already running, inspect backend and Ollama logs for connection or response errors.

`PROVIDER_HTTP_ERROR` means that the server at the configured address returned an HTTP error (4xx/5xx) during a provider version or model-list check. `Message` includes the HTTP status and configured base URL. The plugin recommends checking the status, verifying that the base URL points to the Ollama API, and inspecting backend logs and, if the address is correct, Ollama logs.

`PROVIDER_UNREACHABLE` groups other `RestClientException` failures during those checks, including connection and I/O errors. It does not identify the exact underlying cause.

The backend logs these failures at `WARN` level with the configured Ollama base URL and the full exception stack trace, including nested causes. Search the backend log for `Ollama provider health check failed` to inspect the underlying error.

After restoring access at the configured address, click `Retry` in the existing panel. The backend can detect recovery without being restarted.

### AI Health Reports Model Failed

If the provider is `READY` but the model is `FAILED`, inspect the diagnostic message and any `Recommended Action` shown in the Tool Window.

- For a confirmed missing model, check installed models with `ollama list` on the machine running Ollama.
- Download the exact model shown in `Configured Model`, including its tag. For the default configuration, the command is `ollama pull qwen2.5-coder:7b`.
- If the model is already installed, check that its name and tag match the backend configuration and that the running Ollama instance uses the expected model directory.
- A failed trial generation also produces a `FAILED` model status. In that case, inspect backend and Ollama logs; a download recommendation is shown only for a confirmed missing model.

After installing the model or restoring Ollama, click `Retry` in the existing panel. These recovery actions do not require a backend restart.

Changing the backend's configured model requires restarting the backend.

## Security Model

When built from the current source, the J-Aide backend binds to `127.0.0.1` by default. The IntelliJ plugin connects locally at `http://localhost:8080`.

The local backend API does not require authentication. Do not expose it to your LAN or the public internet through port forwarding, a reverse proxy, or a tunnel.

## Environment Configuration

The project includes an `.env.example` file with example environment variables.

Available variables:

- `OLLAMA_BASE_URL` — Ollama server URL.
- `OLLAMA_MODEL` — local model used for AI explanations.
- `OLLAMA_TEMPERATURE` — Ollama generation temperature. Default: `0.1`.
- `OLLAMA_TIMEOUT_SECONDS` — Timeout for the Ollama chat model and read timeout for direct Ollama HTTP requests, in seconds. Default: `60`. Direct requests use a separate 5-second connect timeout. The full AI setup check makes multiple requests and can take longer.
- `J_AIDE_APP_NAME` — backend application name.
- `J_AIDE_APP_VERSION` — optional backend version override. By default, the version is derived from Maven build metadata.
- `J_AIDE_CODE_MAX_LENGTH` — maximum allowed source code length for code explain and improve requests. Default: `5000`.
- `J_AIDE_ERROR_MAX_LENGTH` — maximum allowed error text length for runtime error explanation requests. Default: `15000`.
- `J_AIDE_STRUCTURAL_CONTEXT_MAX_LENGTH` — maximum allowed structural context length for Generate Tests requests. Default: `10000`.
The IntelliJ plugin limits new connections to the J-Aide backend to 5 seconds. Its deadline for receiving the complete response is 75 seconds for AI actions and 210 seconds for Check AI Setup, which can make multiple calls to Ollama. These limits are separate from `OLLAMA_TIMEOUT_SECONDS`, which controls the backend's calls to Ollama. If Check AI Setup times out, the tool window shows an error and offers Retry.

If these variables are not provided, default values from `application.yaml` are used.


