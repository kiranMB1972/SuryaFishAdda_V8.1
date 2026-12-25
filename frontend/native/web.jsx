// V9.0: the few parts that stay ordinary web components (canvas, map, radio, sound). A store app gets its own versions of this one file later.
import React, { Suspense, lazy, useMemo } from 'react';
import qrcode from 'qrcode-generator';
import { upiLink } from '../src/features/bulk-pay/logic.js';
export { default as Notices } from '../src/features/confetti-notices/ConfettiPanels.jsx';
export { default as EdgeGate } from '../src/features/mobile-edge/MobileEdgeGate.jsx';
export { default as RadioButton } from '../src/features/devotional-radio/RadioButton.jsx';
export { default as RadioSlot } from '../src/features/radio-bar/RadioSlot.jsx';
export { default as LocatorChip } from '../src/features/locator/LocatorChip.jsx';
export { default as Learn } from '../src/features/learn-lang/LearnLang.jsx';
export { default as Share } from '../src/components/SharePanel.jsx';
export { useLangLaunch } from '../src/features/lang-launch/LangLaunch.jsx';
const Tank = lazy(() => import('../src/features/aquarium/Aquarium.jsx'));
const Radio = lazy(() => import('../src/features/devotional-radio/DevotionalRadio.jsx'));
const PinMap = lazy(() => import('../src/features/locator/PinMap.jsx'));

/** Loaded after the first screen is up, so a slow phone shows the buttons first. */
export const Aquarium = ({ lang }) => <Suspense fallback={null}><Tank variant="screen" lang={lang} label="Aquarium" /></Suspense>;
export const RadioPlayer = ({ lang }) => <Suspense fallback={null}><Radio lang={lang} staff={false} /></Suspense>;
export const DoorMap = (p) => <div className="rn-map"><Suspense fallback={null}><PinMap {...p} /></Suspense></div>;
export function Qr({ payee, amount, tn }) {
  const svg = useMemo(() => {
    const link = upiLink(payee.vpa, 'Surya Fish Adda (' + payee.name + ')', amount, tn);
    if (!link) return null;
    const q = qrcode(0, 'M'); q.addData(link); q.make();
    return q.createSvgTag({ cellSize: 4, margin: 2, scalable: true });
  }, [payee.vpa, payee.name, amount, tn]);
  return svg ? <div className="rn-qr" dangerouslySetInnerHTML={{ __html: svg }} /> : null;
}
export const Tools = ({ children }) => <div className="rn-tools">{children}</div>;
export const askYesNo = (q) => window.confirm(q);
export const store = {
  get(k) { try { return localStorage.getItem(k); } catch (e) { return null; } },
  set(k, v) { try { if (v == null) localStorage.removeItem(k); else localStorage.setItem(k, v); } catch (e) { /* private mode */ } },
};
