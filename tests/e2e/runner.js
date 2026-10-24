#!/usr/bin/env node

/**
 * tests/e2e/runner.js
 * Opaque-box E2E Test Runner for Interactive Azan Web Application
 * Pure Node.js - Zero external runtime dependencies.
 */

import { pathToFileURL, fileURLToPath } from 'url';
import path from 'path';
import fs from 'fs';

// ANSI Colors for high-fidelity CLI reporting
const colors = {
  reset: '\x1b[0m',
  bold: '\x1b[1m',
  dim: '\x1b[2m',
  green: '\x1b[32m',
  red: '\x1b[31m',
  yellow: '\x1b[33m',
  blue: '\x1b[34m',
  cyan: '\x1b[36m',
  magenta: '\x1b[35m',
  gray: '\x1b[90m',
  bgRed: '\x1b[41m',
  bgGreen: '\x1b[42m',
  black: '\x1b[30m',
};

// Global Test Registry and State
class TestRunner {
  constructor() {
    this.suites = [];
    this.currentSuite = null;
    this.stats = {
      totalSuites: 0,
      passedSuites: 0,
      failedSuites: 0,
      totalTests: 0,
      passedTests: 0,
      failedTests: 0,
      skippedTests: 0,
      startTime: 0,
      endTime: 0,
    };
    this.options = {
      bail: false,
      verbose: true,
      filter: null,
      tier: null,
      json: false,
    };
  }

  parseArgs(args) {
    for (const arg of args) {
      if (arg === '--bail') this.options.bail = true;
      if (arg === '--quiet') this.options.verbose = false;
      if (arg === '--json') this.options.json = true;
      if (arg.startsWith('--tier=')) {
        this.options.tier = parseInt(arg.split('=')[1], 10);
      }
      if (arg.startsWith('--filter=')) {
        this.options.filter = new RegExp(arg.split('=')[1], 'i');
      }
    }
  }

  describe(name, fn) {
    const parentSuite = this.currentSuite;
    const suite = {
      name: parentSuite ? `${parentSuite.name} > ${name}` : name,
      fn,
      tests: [],
      beforeAll: [],
      afterAll: [],
      beforeEach: [],
      afterEach: [],
      parent: parentSuite,
    };

    if (parentSuite) {
      parentSuite.tests.push(suite);
    } else {
      this.suites.push(suite);
    }

    this.currentSuite = suite;
    try {
      fn();
    } finally {
      this.currentSuite = parentSuite;
    }
  }

  it(name, fn) {
    if (!this.currentSuite) {
      throw new Error(`Test "${name}" must be declared inside a describe block.`);
    }
    this.currentSuite.tests.push({
      name,
      fn,
      suite: this.currentSuite,
      status: 'pending',
      error: null,
      durationMs: 0,
    });
  }

  beforeAll(fn) {
    if (this.currentSuite) this.currentSuite.beforeAll.push(fn);
  }

  afterAll(fn) {
    if (this.currentSuite) this.currentSuite.afterAll.push(fn);
  }

  beforeEach(fn) {
    if (this.currentSuite) this.currentSuite.beforeEach.push(fn);
  }

  afterEach(fn) {
    if (this.currentSuite) this.currentSuite.afterEach.push(fn);
  }

  // Assertion Engine
  expect(actual) {
    let isNot = false;

    const createAssertion = (name, testFn, messageFn) => {
      return (...expectedArgs) => {
        const pass = testFn(actual, ...expectedArgs);
        const finalPass = isNot ? !pass : pass;
        if (!finalPass) {
          const defaultMsg = messageFn
            ? messageFn(isNot, actual, ...expectedArgs)
            : `Assertion failed: expected ${JSON.stringify(actual)} ${isNot ? 'not ' : ''}${name} ${expectedArgs.map(a => JSON.stringify(a)).join(', ')}`;
          const err = new Error(defaultMsg);
          err.actual = actual;
          err.expected = expectedArgs[0];
          err.isNot = isNot;
          throw err;
        }
      };
    };

    const assertions = {
      toBe: createAssertion('toBe', (a, b) => Object.is(a, b), (not, a, b) =>
        `Expected ${JSON.stringify(a)} ${not ? 'not ' : ''}to strictly be ${JSON.stringify(b)}`
      ),
      toEqual: createAssertion('toEqual', (a, b) => deepEqual(a, b), (not, a, b) =>
        `Expected ${JSON.stringify(a)} ${not ? 'not ' : ''}to deeply equal ${JSON.stringify(b)}`
      ),
      toBeCloseTo: createAssertion('toBeCloseTo', (a, b, precision = 2) => {
        if (typeof a !== 'number' || typeof b !== 'number') return false;
        const diff = Math.abs(a - b);
        const threshold = Math.pow(10, -precision) / 2;
        return diff < threshold;
      }, (not, a, b, precision = 2) =>
        `Expected ${a} ${not ? 'not ' : ''}to be close to ${b} (within ±${Math.pow(10, -precision) / 2})`
      ),
      toBeDefined: createAssertion('toBeDefined', (a) => a !== undefined, (not, a) =>
        `Expected value ${not ? 'not ' : ''}to be defined, but received undefined`
      ),
      toBeNull: createAssertion('toBeNull', (a) => a === null, (not, a) =>
        `Expected ${JSON.stringify(a)} ${not ? 'not ' : ''}to be null`
      ),
      toBeTruthy: createAssertion('toBeTruthy', (a) => Boolean(a), (not, a) =>
        `Expected ${JSON.stringify(a)} ${not ? 'not ' : ''}to be truthy`
      ),
      toBeFalsy: createAssertion('toBeFalsy', (a) => !a, (not, a) =>
        `Expected ${JSON.stringify(a)} ${not ? 'not ' : ''}to be falsy`
      ),
      toBeGreaterThan: createAssertion('toBeGreaterThan', (a, b) => a > b, (not, a, b) =>
        `Expected ${a} ${not ? 'not ' : ''}to be greater than ${b}`
      ),
      toBeGreaterThanOrEqual: createAssertion('toBeGreaterThanOrEqual', (a, b) => a >= b, (not, a, b) =>
        `Expected ${a} ${not ? 'not ' : ''}to be greater than or equal to ${b}`
      ),
      toBeLessThan: createAssertion('toBeLessThan', (a, b) => a < b, (not, a, b) =>
        `Expected ${a} ${not ? 'not ' : ''}to be less than ${b}`
      ),
      toBeLessThanOrEqual: createAssertion('toBeLessThanOrEqual', (a, b) => a <= b, (not, a, b) =>
        `Expected ${a} ${not ? 'not ' : ''}to be less than or equal to ${b}`
      ),
      toContain: createAssertion('toContain', (a, item) => {
        if (typeof a === 'string' || Array.isArray(a)) {
          return a.includes(item);
        }
        if (a && typeof a === 'object') {
          return item in a;
        }
        return false;
      }, (not, a, item) =>
        `Expected ${JSON.stringify(a)} ${not ? 'not ' : ''}to contain ${JSON.stringify(item)}`
      ),
      toMatch: createAssertion('toMatch', (a, regex) => {
        const re = typeof regex === 'string' ? new RegExp(regex) : regex;
        return re.test(String(a));
      }, (not, a, regex) =>
        `Expected "${a}" ${not ? 'not ' : ''}to match pattern ${regex}`
      ),
      toThrow: (expectedError) => {
        if (typeof actual !== 'function') {
          throw new Error(`expect(received).toThrow() requires a function, received ${typeof actual}`);
        }
        let threw = false;
        let caughtError = null;
        try {
          actual();
        } catch (err) {
          threw = true;
          caughtError = err;
        }

        const pass = threw && (!expectedError || checkErrorMatch(caughtError, expectedError));
        const finalPass = isNot ? !pass : pass;
        if (!finalPass) {
          throw new Error(
            `Expected function ${isNot ? 'not ' : ''}to throw ${expectedError ? JSON.stringify(expectedError) : 'an error'}, but ${threw ? `it threw "${caughtError.message}"` : 'it did not throw'}`
          );
        }
      },
    };

    Object.defineProperty(assertions, 'not', {
      get: () => {
        isNot = true;
        return assertions;
      },
    });

    return assertions;
  }

  // Suite Execution Engine
  async runSuite(suite) {
    if (this.options.bail && this.stats.failedTests > 0) return;

    if (this.options.verbose) {
      console.log(`\n${colors.cyan}${colors.bold}▶ Suite: ${suite.name}${colors.reset}`);
    }

    let suiteFailed = false;

    // Run beforeAll hooks
    for (const hook of suite.beforeAll) {
      await hook();
    }

    for (const item of suite.tests) {
      if (item.tests) {
        // Nested describe
        await this.runSuite(item);
        continue;
      }

      const test = item;
      if (this.options.filter && !this.options.filter.test(test.name) && !this.options.filter.test(suite.name)) {
        this.stats.skippedTests++;
        continue;
      }

      this.stats.totalTests++;

      // Run beforeEach hooks from all ancestor suites
      const beforeHooks = getAncestorHooks(suite, 'beforeEach');
      for (const hook of beforeHooks) {
        await hook();
      }

      const testStart = Date.now();
      try {
        await test.fn();
        test.durationMs = Date.now() - testStart;
        test.status = 'passed';
        this.stats.passedTests++;
        if (this.options.verbose) {
          console.log(`  ${colors.green}✓${colors.reset} ${colors.dim}${test.name}${colors.reset} ${colors.gray}(${test.durationMs}ms)${colors.reset}`);
        }
      } catch (err) {
        test.durationMs = Date.now() - testStart;
        test.status = 'failed';
        test.error = err;
        this.stats.failedTests++;
        suiteFailed = true;

        console.log(`  ${colors.red}✗ ${colors.bold}${test.name}${colors.reset} ${colors.gray}(${test.durationMs}ms)${colors.reset}`);
        console.log(`    ${colors.red}${err.message}${colors.reset}`);
        if (err.stack && !err.message.includes('Assertion failed')) {
          const cleanStack = err.stack.split('\n').slice(1, 4).join('\n');
          console.log(`    ${colors.gray}${cleanStack}${colors.reset}`);
        }

        if (this.options.bail) break;
      } finally {
        // Run afterEach hooks
        const afterHooks = getAncestorHooks(suite, 'afterEach');
        for (const hook of afterHooks) {
          await hook();
        }
      }
    }

    // Run afterAll hooks
    for (const hook of suite.afterAll) {
      await hook();
    }

    if (suiteFailed) {
      this.stats.failedSuites++;
    } else {
      this.stats.passedSuites++;
    }
  }

  async run() {
    this.stats.startTime = Date.now();
    console.log(`${colors.bold}${colors.magenta}========================================================================${colors.reset}`);
    console.log(`${colors.bold}${colors.cyan}  AZAN INTERACTIVE WEB APP - OPAQUE-BOX E2E TEST RUNNER${colors.reset}`);
    console.log(`${colors.gray}  Pure Node.js Runner | Audited Astronomical Verification & E2E Suites${colors.reset}`);
    console.log(`${colors.bold}${colors.magenta}========================================================================${colors.reset}`);

    for (const suite of this.suites) {
      await this.runSuite(suite);
      if (this.options.bail && this.stats.failedTests > 0) break;
    }

    this.stats.endTime = Date.now();
    this.printSummary();

    return this.stats.failedTests === 0 ? 0 : 1;
  }

  printSummary() {
    const durationSec = ((this.stats.endTime - this.stats.startTime) / 1000).toFixed(2);
    console.log(`\n${colors.bold}${colors.magenta}------------------------------------------------------------------------${colors.reset}`);
    console.log(`${colors.bold}E2E TEST EXECUTION SUMMARY:${colors.reset}`);
    console.log(`  Total Suites:   ${this.suites.length}`);
    console.log(`  Total Tests:    ${this.stats.totalTests}`);
    console.log(`  Passed:         ${colors.green}${colors.bold}${this.stats.passedTests}${colors.reset}`);
    if (this.stats.failedTests > 0) {
      console.log(`  Failed:         ${colors.red}${colors.bold}${this.stats.failedTests}${colors.reset}`);
    } else {
      console.log(`  Failed:         ${colors.gray}0${colors.reset}`);
    }
    if (this.stats.skippedTests > 0) {
      console.log(`  Skipped:        ${colors.yellow}${this.stats.skippedTests}${colors.reset}`);
    }
    console.log(`  Total Duration: ${durationSec}s`);
    console.log(`${colors.bold}${colors.magenta}------------------------------------------------------------------------${colors.reset}`);

    if (this.stats.failedTests === 0) {
      console.log(`${colors.bgGreen}${colors.black}${colors.bold} PASS ${colors.reset} ${colors.green}All E2E test suites passed successfully! Ready for verification.${colors.reset}\n`);
    } else {
      console.log(`${colors.bgRed}${colors.black}${colors.bold} FAIL ${colors.reset} ${colors.red}${this.stats.failedTests} test(s) failed.${colors.reset}\n`);
    }
  }
}

// Utility Helpers
function deepEqual(a, b) {
  if (Object.is(a, b)) return true;
  if (typeof a !== 'object' || a === null || typeof b !== 'object' || b === null) return false;
  if (a instanceof Date && b instanceof Date) return a.getTime() === b.getTime();
  if (a instanceof RegExp && b instanceof RegExp) return a.toString() === b.toString();
  if (Array.isArray(a) !== Array.isArray(b)) return false;

  const keysA = Object.keys(a);
  const keysB = Object.keys(b);
  if (keysA.length !== keysB.length) return false;

  for (const key of keysA) {
    if (!Object.prototype.hasOwnProperty.call(b, key)) return false;
    if (!deepEqual(a[key], b[key])) return false;
  }
  return true;
}

function checkErrorMatch(err, expected) {
  if (typeof expected === 'string') return err.message.includes(expected);
  if (expected instanceof RegExp) return expected.test(err.message);
  if (typeof expected === 'function') return err instanceof expected;
  return true;
}

function getAncestorHooks(suite, hookName) {
  const hooks = [];
  let curr = suite;
  while (curr) {
    if (curr[hookName]) {
      hooks.unshift(...curr[hookName]);
    }
    curr = curr.parent;
  }
  return hooks;
}

// Instantiate Global Runner
const runner = new TestRunner();

// Export standard BDD globals
export const describe = runner.describe.bind(runner);
export const it = runner.it.bind(runner);
export const test = runner.it.bind(runner);
export const expect = runner.expect.bind(runner);
export const beforeAll = runner.beforeAll.bind(runner);
export const afterAll = runner.afterAll.bind(runner);
export const beforeEach = runner.beforeEach.bind(runner);
export const afterEach = runner.afterEach.bind(runner);
export default runner;

// If executed directly from CLI:
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const args = process.argv.slice(2);
  runner.parseArgs(args);

  const testDir = path.dirname(fileURLToPath(import.meta.url));

  // Define the 4 tier test files
  const suiteFiles = [
    { tier: 1, file: 'tier1_features.test.js' },
    { tier: 2, file: 'tier2_boundaries.test.js' },
    { tier: 3, file: 'tier3_pairwise.test.js' },
    { tier: 4, file: 'tier4_realworld.test.js' },
  ];

  const filesToLoad = runner.options.tier
    ? suiteFiles.filter(s => s.tier === runner.options.tier)
    : suiteFiles;

  (async () => {
    try {
      for (const item of filesToLoad) {
        const filePath = path.join(testDir, item.file);
        if (fs.existsSync(filePath)) {
          const fileUrl = pathToFileURL(filePath).href;
          await import(fileUrl);
        } else {
          console.warn(`${colors.yellow}Warning: Test file ${item.file} not found.${colors.reset}`);
        }
      }

      const exitCode = await runner.run();
      process.exit(exitCode);
    } catch (err) {
      console.error(`${colors.red}Fatal runner error:${colors.reset}`, err);
      process.exit(1);
    }
  })();
}
