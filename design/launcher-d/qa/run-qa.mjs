// Executable Automated QA Suite for L02-R2 (Node.js v22, $0 cost)
// Tests: Bounded Arithmetic Parser (positive & negative cases including "1 2" rejection)
//        + Prototype source safety (no eval/Function/innerHTML)

import assert from 'node:assert/strict';
import fs from 'node:fs';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { evaluateBoundedMath } = require('../prototype/bounded-math.js');

const results = [];
function test(name, fn) {
  try {
    fn();
    results.push({ name, status: 'PASS' });
  } catch (err) {
    results.push({ name, status: 'FAIL', error: err.message });
    process.exitCode = 1;
  }
}

// Positive parser cases
test('basic_addition', () => assert.equal(evaluateBoundedMath('2+3'), 5));
test('precedence_mul_over_add', () => assert.equal(evaluateBoundedMath('2 + 3 * 4'), 14));
test('parentheses_override', () => assert.equal(evaluateBoundedMath('12*(4+2)'), 72));
test('decimals', () => assert.equal(evaluateBoundedMath('1.5 * 4'), 6));
test('unary_minus', () => assert.equal(evaluateBoundedMath('-5 + 3'), -2));

// Negative parser cases (D05 / R2-03)
test('reject_whitespace_separated_numbers_1_2', () => assert.equal(evaluateBoundedMath('1 2'), null));
test('reject_division_by_zero', () => assert.equal(evaluateBoundedMath('10 / 0'), null));
test('reject_over_max_length_32', () => assert.equal(evaluateBoundedMath('1+1+1+1+1+1+1+1+1+1+1+1+1+1+1+1+1+1'), null));
test('reject_over_max_ops_10', () => assert.equal(evaluateBoundedMath('1+1+1+1+1+1+1+1+1+1+1+1'), null));
test('reject_over_max_depth_8', () => assert.equal(evaluateBoundedMath('(((((((((1)))))))))'), null));
test('reject_over_magnitude_1e9', () => assert.equal(evaluateBoundedMath('1000000 * 10000'), null));
test('reject_injection_text', () => assert.equal(evaluateBoundedMath('alert(1)'), null));
test('reject_unbalanced_parens', () => assert.equal(evaluateBoundedMath('(2+3'), null));

// Prototype static safety checks
const html = fs.readFileSync(new URL('../prototype/index.html', import.meta.url), 'utf8');
test('no_eval_or_Function_in_prototype', () => assert.equal(/eval\(|new Function|Function\(/.test(html), false));
test('no_innerHTML_in_prototype', () => assert.equal(/\.innerHTML/.test(html), false));
test('has_embed_mode_and_pointercancel', () => {
  assert.equal(html.includes('embed-mode'), true);
  assert.equal(html.includes('pointercancel'), true);
});

const passed = results.filter(r => r.status === 'PASS').length;
console.log(JSON.stringify({ total: results.length, passed, failed: results.length - passed, results }, null, 2));
