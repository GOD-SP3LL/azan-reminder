## 2026-10-23T20:48:42Z
You are E2E Test Writer for the Azan interactive Web Application project.
Your working directory is: c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\teamwork_preview_test_writer_e2e_1
You MUST read the original user request at: c:\Users\hashi\OneDrive\Documents\azan reminder\.agents\teamwork\ORIGINAL_REQUEST.md
You MUST read PROJECT.md at: c:\Users\hashi\OneDrive\Documents\azan reminder\PROJECT.md

File Ownership: You have EXCLUSIVE write ownership of:
- c:\Users\hashi\OneDrive\Documents\azan reminder\TEST_INFRA.md
- c:\Users\hashi\OneDrive\Documents\azan reminder\TEST_READY.md
- c:\Users\hashi\OneDrive\Documents\azan reminder\tests\e2e\ (all files within)
DO NOT edit or create files in src/ or tests/unit/.

Task:
1. Author TEST_INFRA.md at project root following the E2E Test Infra template from PROJECT.md and the Project Pattern.
2. Implement an opaque-box E2E test runner (tests/e2e/runner.js) runnable via standard Node.js (node tests/e2e/runner.js). It must run all test suites, record passes/fails with clear diagnostic messages, and exit with code 0 on all pass.
3. Design and implement the 4-tier test suite based on user requirements in ORIGINAL_REQUEST.md and the 27 features in PROJECT.md:
   - Tier 1 - Feature Coverage: Minimum 5 test cases per feature (covering representative inputs for all calculation authorities, Asr juristic methods, High-lat rules, manual offsets, Qibla calculation, 4 screens, widget simulator, themes, animations reduced-motion, audio, persistence).
   - Tier 2 - Boundary & Corner Cases: Limit inputs, boundary offsets (-60 min, +60 min, 0 min, extreme coordinates, leap year, midnight crossover, extreme latitudes).
   - Tier 3 - Cross-Feature Combinations: Pairwise interactions (e.g. Hanafi Asr + manual -15m offset + dark mode; Umm al-Qura + Ramadan 120m Isha + London location; etc.).
   - Tier 4 - Real-World Application Scenarios: Complete end-to-end user journeys (e.g., user in New York setting Fajr +5 min for local mosque, switching between Times and Widget simulator; user traveling to Makkah changing authority; user in London during summer testing twilight angle rules).
4. Once all tests and the runner are in place, publish TEST_READY.md at project root summarizing the test suite, test commands, tier counts, and feature checklist.
5. Run the runner to verify syntax and test infrastructure structure.
6. Document everything in handoff.md in your working directory and notify the orchestrator via send_message.
