// V9.0 pure: which addresses stay on the React screens even on a phone (staff work, and the door-step link from an SMS).
const WEB = ['/staff', '/admin', '/counter', '/kitchen', '/delivery'];
export const webRoute = (route) => { const r = String(route || '/'); return WEB.some((w) => r === w || r.indexOf(w + '/') === 0) || r.indexOf('/where/') === 0; };
