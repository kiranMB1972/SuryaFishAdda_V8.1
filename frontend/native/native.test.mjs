import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { cleanPhone, phoneOk, keysToday, addKey } from './orderRules.js';
import { webRoute } from './routes.js';

test('Indian mobile numbers are cleaned the same way as on the PC', () => {
  assert.equal(cleanPhone('+91 99861 00110'), '9986100110'); assert.equal(cleanPhone('09986100110'), '9986100110');
  assert.ok(phoneOk('9986100110')); assert.ok(!phoneOk('1234567890'));
});
test('the phone remembers only today\'s orders, newest first, once each', () => {
  const j = addKey(addKey(addKey(null, 'D1', 'a'), 'D1', 'b'), 'D1', 'a');
  assert.deepEqual(keysToday(j, 'D1'), ['a', 'b']); assert.deepEqual(keysToday(j, 'D2'), []); assert.deepEqual(keysToday('{bad', 'D1'), []);
});
test('staff and door-step pages stay React on a phone', () => {
  ['/admin', '/staff', '/kitchen', '/delivery', '/counter', '/where/3f2a9c1b-0000-0000-0000-000000000000'].forEach((r) => assert.ok(webRoute(r), r));
  ['/', '/order'].forEach((r) => assert.ok(!webRoute(r), r));
});
test('the phone screens start in Kannada and use the guarded speech system', () => {
  const app = fs.readFileSync(new URL('./App.jsx', import.meta.url), 'utf8');
  assert.match(app, /'fishadda\.lang'\) \|\| 'kn'/); assert.match(app, /src\/lib\/voice\.js/);
});
