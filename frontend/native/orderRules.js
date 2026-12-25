// V9.0 pure rules of the phone order screen (tested with node).
export function cleanPhone(raw) {
  let d = String(raw || '').replace(/[^0-9]/g, '');
  if (d.length === 12 && d.indexOf('91') === 0) d = d.slice(2); else if (d.length === 11 && d[0] === '0') d = d.slice(1);
  return d;
}
export const phoneOk = (d) => /^[6-9][0-9]{9}$/.test(d);
/** Orders this phone made today (random keys; no login). */
export function keysToday(json, day) { try { const k = JSON.parse(json || '{}'); return k && k.day === day ? k.list || [] : []; } catch (e) { return []; } }
export const addKey = (json, day, key) => JSON.stringify({ day, list: [key].concat(keysToday(json, day).filter((x) => x !== key)).slice(0, 20) });
