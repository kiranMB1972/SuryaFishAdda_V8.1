import React, { useEffect, useMemo, useRef, useState } from 'react';
import { ActivityIndicator, Pressable, Text, View, useWindowDimensions } from 'react-native';
import { LANGS, t, errorText } from '../../src/lib/i18n.js';
import { api, money } from '../../src/lib/api.js';
import { speak, listen, hasListening, stopSpeaking, cancelListening } from '../../src/lib/voice.js';
import { info as note, warn, error as fail, clear } from '../../src/lib/notify.js';
import { sharedLocator } from '../../src/features/locator/locator.js';
import { useUpi } from '../../src/features/bulk-pay/useUpi.js';
import { needsBulkBox, parseBulk, splitVoiceLines } from '../../src/features/bulk-order/bulk.js';
import { keyboardMicHint, chromeIntent, offerChrome } from '../../src/features/phone-voice/phoneVoice.js';
import { narrator } from '../../src/features/narration/index.js';
import { C, tablet } from '../theme.js';
import { Button, Card, Field, LinkButton, Muted, Row, s } from '../ui.jsx';
import { DoorMap, askYesNo, store } from '../web.jsx';
import { cleanPhone, phoneOk, keysToday, addKey } from '../orderRules.js';
import Token from './Token.jsx';

const KEYS = 'fishadda.myKeys';                 // the same key as the PC screens: one browser, one list of orders
const loadKeys = () => keysToday(store.get(KEYS), new Date().toDateString());

/** Menu -> mobile number -> place order -> (away from the hotel) confirm the door -> token and payment. Same server, same rules as the PC screens. */
export default function Order({ info, lang, setLang }) {
  const L = (k, v) => t(lang, k, v);
  const langRef = useRef(lang); langRef.current = lang;
  const T = (k, v) => t(langRef.current, k, v);
  const { width } = useWindowDimensions(), wide = tablet(width);
  const [step, setStep] = useState('menu');
  const upi = useUpi(step === 'token'), limits = upi.limits;
  const [menu, setMenu] = useState([]);
  const [cart, setCart] = useState(() => { try { return JSON.parse(store.get('fishadda.cart') || '{}') || {}; } catch (e) { return {}; } });
  const [phone, setPhone] = useState(store.get('fishadda.phone') || ''), [name, setName] = useState('');
  const [address, setAddress] = useState(''), [landmark, setLandmark] = useState(''), [manual, setManual] = useState(false);
  const [bulk, setBulk] = useState(null), [suggest, setSuggest] = useState([]);
  const [pending, setPending] = useState(null), [left, setLeft] = useState(0), [editing, setEditing] = useState(false);
  const [booking, setBooking] = useState(null), [mine, setMine] = useState([]);
  const [busy, setBusy] = useState(false), [listening, setListening] = useState(false), [chrome, setChrome] = useState(false);
  const endAt = useRef(0), editRef = useRef(false), addrRef = useRef(null), lastHold = useRef(0), stopped = useRef(false), cartBox = useRef(null);
  editRef.current = editing;

  const showError = (e) => { fail(errorText(langRef.current, e && e.code, e && e.message)); if (e && e.code === 'AUTO_CANCELLED') setStep('cancelled'); };
  useEffect(() => { let live = true; api('/api/menu?lang=' + lang).then((m) => { if (live) setMenu(m || []); }).catch(showError); return () => { live = false; }; }, [lang]);
  useEffect(() => { store.set('fishadda.cart', JSON.stringify(cart)); }, [cart]);
  const lines = Object.keys(cart).filter((c) => cart[c] > 0).map((c) => ({ code: c, qty: cart[c] }));
  const by = useMemo(() => { const m = {}; menu.forEach((x) => { m[x.code] = x; }); return m; }, [menu]);
  const total = lines.reduce((a, l) => a + (by[l.code] ? by[l.code].price * l.qty : 0), 0);
  const closed = !!info && !info.openNow;

  const refresh = () => { const k = loadKeys(); if (k.length) api('/api/customer/track?keys=' + k.join(',')).then(setMine).catch(() => {}); };
  useEffect(() => { refresh(); const i = setInterval(() => { if (!document.hidden) refresh(); }, 8000); return () => clearInterval(i); }, []);
  useEffect(() => {
    const off = () => warn(T('offline'), 0), on = () => { clear('warn'); note(T('backOnline')); };
    window.addEventListener('offline', off); window.addEventListener('online', on);
    return () => { window.removeEventListener('offline', off); window.removeEventListener('online', on); };
  }, []);
  // the voice reads the menu once per language; it stops as soon as the customer does something
  const hasMenu = menu.length > 0;
  useEffect(() => { if (step !== 'menu' || !hasMenu) return undefined; const i = setTimeout(() => narrator.start(lang), 900); return () => { clearTimeout(i); narrator.stop(); }; }, [lang, step, hasMenu]);
  useEffect(() => () => { cancelListening(); stopSpeaking(); }, []);

  // ---- cart ----
  const openBulk = (code, qty, queue) => { setBulk({ code, text: String(qty || limits.bulkFrom), queue: queue || [] }); note(T('bulkNoticed', { dish: by[code] ? by[code].name : code })); };
  const nextBulk = () => { const q = (bulk && bulk.queue) || []; if (q.length) openBulk(q[0].code, q[0].qty, q.slice(1)); else setBulk(null); };
  const bump = (code, d) => { narrator.stop(); if (needsBulkBox(cart[code] || 0, d, limits)) { if (!bulk) openBulk(code, limits.bulkFrom); return; } setCart((c) => ({ ...c, [code]: Math.max(0, Math.min(limits.maxQty, (c[code] || 0) + d)) })); };
  const okBulk = () => {
    const r = parseBulk(bulk.text, limits);
    if (!r.ok) { warn(L(r.reason === 'BIG' ? 'bulkTooBig' : 'bulkTooSmall', { n: r.reason === 'BIG' ? limits.maxQty : limits.bulkFrom })); return; }
    setCart((c) => ({ ...c, [bulk.code]: r.value })); note(L('bulkSet', { n: r.value, dish: by[bulk.code] ? by[bulk.code].name : bulk.code })); nextBulk();
  };

  // ---- speak the order ----
  const voice = async () => {
    if (listening) { stopped.current = true; cancelListening(); setListening(false); return; }
    narrator.stop();
    if (!hasListening()) { warn(L('voiceUnavailable') + ' ' + keyboardMicHint(lang), 12000, { lang: 'en', silent: true }); if (offerChrome(navigator.userAgent, false)) setChrome(true); return; }
    stopped.current = false; setListening(true);
    try {
      const heard = await listen(lang);
      if (stopped.current || lang !== langRef.current) return;
      if (!heard) { warn(T('notHeard')); return; }
      const found = await api('/api/voice/parse', { method: 'POST', body: { text: heard, lang } });
      if (!found.length) {
        const sug = await api('/api/voice/suggest', { method: 'POST', body: { text: heard, lang } }).catch(() => []);
        setSuggest(sug || []);
        const say = sug && sug.length ? T('didYouMean') + ' ' + sug.map((x) => x.name).join(', ') : T('notHeard');
        warn(T('heard') + ': “' + heard + '”. ' + say, null, { say }); return;
      }
      setSuggest([]);
      const { plain, big } = splitVoiceLines(found, limits);
      if (plain.length) { setCart((c) => { const n = { ...c }; plain.forEach((f) => { n[f.code] = Math.min(limits.maxQty, (n[f.code] || 0) + f.qty); }); return n; }); note(T('heard') + ': ' + plain.map((f) => f.qty + ' ' + f.name).join(', ')); }
      if (big.length) openBulk(big[0].code, big[0].qty, big.slice(1).map((f) => ({ code: f.code, qty: f.qty })));
    } catch (e) { if (e && e.code) showError(e); else warn(T('voiceUnavailable')); } finally { setListening(false); }
  };

  // ---- place the order ----
  const position = () => new Promise((ok) => {
    const k = sharedLocator().marker();
    if (k && k.acc <= 100) { ok({ lat: k.lat, lng: k.lng, acc: k.acc }); return; }
    if (!navigator.geolocation) { ok(null); return; }
    navigator.geolocation.getCurrentPosition((p) => ok({ lat: p.coords.latitude, lng: p.coords.longitude, acc: p.coords.accuracy }), () => ok(null), { enableHighAccuracy: true, timeout: 12000, maximumAge: 60000 });
  });
  const gotToken = (b) => {
    clear('warn'); store.set('fishadda.cart', null); store.set(KEYS, addKey(store.get(KEYS), new Date().toDateString(), b.customerKey));
    setBooking(b); setStep('token'); setCart({}); setPending(null); refresh();
    speak(T('tokenIs') + ' ' + b.tokenNo, langRef.current, { interrupt: true });
  };
  const place = async (repeat) => {
    if (!lines.length) { warn(L('emptyCart')); return; }
    const d = cleanPhone(phone);
    if (phone && !phoneOk(d)) { warn(L('hintPhone')); return; }
    setPhone(d); store.set('fishadda.phone', d); setBusy(true);
    try {
      let pos = null;
      if (!manual) { setStep('locating'); pos = await position(); }
      if (!pos && !address.trim()) { setManual(true); setStep('menu'); warn(errorText(langRef.current, 'ADDRESS_NEEDED')); return; }
      const r = await api('/api/customer/orders', { method: 'POST', body: { items: lines, lang: langRef.current, phone: d || null, confirmRepeat: repeat === true, lat: pos ? pos.lat : null, lng: pos ? pos.lng : null, accuracyMetres: pos ? pos.acc : null, addressText: address || null, landmark: landmark || null, customerName: name || null } });
      if (r.kind === 'BOOKED') { gotToken(r.booking); note(T('atHotel'), null, { silent: true }); return; }
      endAt.current = Date.now() + r.pending.secondsLeft * 1000; setLeft(r.pending.secondsLeft); setPending(r.pending); setEditing(false); setStep('address');
      if (!address && r.pending.addressText) setAddress(r.pending.addressText);
    } catch (e) {
      setStep('menu');
      if (e && e.code === 'REPEAT_ORDER') { const q = T('repeatOrder', { t: e.message }); speak(q, langRef.current, { interrupt: true }); if (askYesNo(q)) setTimeout(() => place(true), 0); return; }
      showError(e);
    } finally { setBusy(false); }
  };

  // ---- the door: countdown, question repeated by voice, no answer = cancelled ----
  useEffect(() => {
    if (step !== 'address' || !pending) return undefined;
    const ask = () => { if (!editRef.current) warn(T('confirmAddressQ'), null, { say: T('confirmAddressQ') }); };
    ask(); let n = 0;
    const i = setInterval(() => {
      const sec = Math.max(0, Math.round((endAt.current - Date.now()) / 1000)); setLeft(sec); n++;
      if (n % 12 === 0 && sec > 0) ask();
      if (n % 5 === 0) api('/api/customer/orders/' + pending.id).then((p) => { if (p.state === 'CANCELLED_NO_RESPONSE') setStep('cancelled'); }).catch(() => {});
      if (sec === 0) setStep('cancelled');
    }, 1000);
    return () => { clearInterval(i); clear('warn'); };
  }, [step, pending && pending.id]);
  useEffect(() => { if (step === 'cancelled') { stopSpeaking(); fail(T('autoCancelled')); } window.scrollTo(0, 0); }, [step]);
  const confirm = async () => { setBusy(true); try { gotToken(await api('/api/customer/orders/' + pending.id + '/confirm', { method: 'POST', body: { addressText: address || null, landmark: landmark || null } })); } catch (e) { showError(e); } finally { setBusy(false); } };
  const hold = async () => { lastHold.current = Date.now(); try { const r = await api('/api/customer/orders/' + pending.id + '/editing', { method: 'POST' }); endAt.current = Date.now() + r.secondsLeft * 1000; setLeft(r.secondsLeft); } catch (e) { /* the countdown carries on */ } };
  const change = () => { setEditing(true); clear('warn'); stopSpeaking(); hold(); if (addrRef.current) addrRef.current.focus(); };
  const typed = (v) => { setAddress(v); if (editRef.current && Date.now() - lastHold.current > 30000) hold(); };
  const movePin = async (lat, lng) => {
    const before = pending.addressText || '';
    try { const r = await api('/api/customer/orders/' + pending.id + '/pin', { method: 'POST', body: { lat, lng, accuracyMetres: null } }); setPending((p) => ({ ...p, ...r })); if (r.addressText && (!address || address === before)) setAddress(r.addressText); } catch (e) { showError(e); }
  };
  const fresh = () => { setCart({}); setPending(null); setBooking(null); setAddress(''); setLandmark(''); setManual(false); setStep('menu'); };

  // ---- screens ----
  if (step === 'locating') return <Card style={{ alignItems: 'center', paddingVertical: 40 }}><ActivityIndicator size="large" color={C.gold} /><Text style={s.text}>{L('findingLocation')}</Text></Card>;
  if (step === 'cancelled') return <Card><Text style={[s.text, { fontSize: 19 }]}>{L('autoCancelled')}</Text><Button title={L('bookAgain')} onPress={fresh} /></Card>;
  if (step === 'token' && booking) return <><Token booking={mine.find((b) => b.customerKey === booking.customerKey) || booking} lang={lang} info={info} upi={upi} onError={showError} onChanged={(b) => { setBooking(b); refresh(); }} onAgain={fresh} /><Mine mine={mine} L={L} onOpen={setBooking} /></>;
  if (step === 'address' && pending) {
    return (
      <View style={{ gap: 14 }}>
        <Card style={{ borderColor: C.gold, borderWidth: 2 }}>
          <Text accessibilityLiveRegion="assertive" style={[s.text, { fontSize: 19, fontWeight: '800', color: C.gold2 }]}>{L('confirmAddressQ')}</Text>
          <Text style={s.text}>{editing ? '⏸ ✎' : left + ' ' + L('secondsLeft')}</Text>
          <View style={s.row}><Button kind="green" title={L('yes')} busy={busy} onPress={confirm} style={{ flex: 1 }} /><Button kind="plain" title={L('no')} disabled={busy} onPress={change} style={{ flex: 1 }} /></View>
        </Card>
        <View style={{ flexDirection: wide ? 'row' : 'column', gap: 14 }}>
          {pending.lat != null && <View style={{ flex: wide ? 1 : undefined }}><DoorMap lat={pending.lat} lng={pending.lng} hint="Drag the pin to your door, or tap the map." failText="The map needs the internet - please check the address text." onMove={movePin} /></View>}
          <Card style={{ flex: wide ? 1 : undefined }}>
            <Field ref={addrRef} label={L('typeAddress')} multiline value={address} onChangeText={typed} />
            <Field label={L('landmark')} value={landmark} onChangeText={setLandmark} />
            <Row left={L('itemsTotal')} right={money(pending.itemsTotal)} /><Row left={L('deliveryCharge')} right={money(pending.deliveryCharge)} /><Row strong left={L('grandTotal')} right={money(pending.grandTotal)} />
            <Muted>{L('cashOnDelivery')}</Muted>
          </Card>
        </View>
      </View>
    );
  }
  return (
    <View style={{ gap: 14, paddingBottom: lines.length && !wide ? 84 : 0 }}>
      <LangRow lang={lang} setLang={setLang} />
      {!closed && <Button kind={listening ? 'red' : 'gold'} title={listening ? '🎤  ' + L('listening') : '🎤  ' + L('speakOrder')} onPress={voice} />}
      {chrome && <LinkButton title="Open in Chrome (voice ordering)" href={chromeIntent(window.location.href)} kind="plain" />}
      {suggest.length > 0 && <Card title={L('didYouMean')}>{suggest.map((x) => <Button key={x.code} kind="plain" title={'+ ' + x.name} onPress={() => { bump(x.code, 1); setSuggest([]); }} />)}</Card>}
      <View style={{ flexDirection: wide ? 'row' : 'column', gap: 14, alignItems: 'flex-start' }}>
        <View style={{ flex: wide ? 3 : undefined, width: wide ? undefined : '100%', gap: 10 }}>
          {menu.map((m) => (
            <View key={m.code} style={[s.card, { gap: 8 }, cart[m.code] ? { borderColor: C.gold, borderWidth: 2 } : null]}>
              <View style={s.between}>
                <View style={{ flex: 1 }}><Text style={{ color: C.text, fontSize: 18, fontWeight: '800' }}>{m.name}</Text>{lang !== 'en' && <Text style={s.muted}>{m.nameEn}</Text>}<Text style={{ color: C.gold2, fontSize: 18, fontWeight: '800' }}>{money(m.price)}</Text></View>
                {!(bulk && bulk.code === m.code) && <View style={[s.row, { direction: 'ltr' }]}><Step sign="−" onPress={() => bump(m.code, -1)} disabled={!cart[m.code]} /><Text style={{ color: C.text, fontSize: 20, fontWeight: '800', minWidth: 26, textAlign: 'center' }}>{cart[m.code] || 0}</Text><Step sign="+" onPress={() => bump(m.code, 1)} disabled={closed || !!bulk} /></View>}
              </View>
              {bulk && bulk.code === m.code && <><Field label={L('bulkLabel')} keyboardType="number-pad" autoFocus value={bulk.text} onChangeText={(v) => setBulk({ ...bulk, text: v })} onSubmitEditing={okBulk} /><View style={s.row}><Button title={L('bulkOk')} onPress={okBulk} style={{ flex: 1 }} /><Button kind="plain" title={L('bulkCancel')} onPress={nextBulk} style={{ flex: 1 }} /></View></>}
            </View>
          ))}
        </View>
        <View ref={cartBox} style={{ flex: wide ? 2 : undefined, width: wide ? undefined : '100%' }}>
          <Card title={L('cart')}>
            {!lines.length && <Muted>{L('emptyCart')}</Muted>}
            {lines.map((l) => <View key={l.code} style={s.between}><Text style={[s.text, { flex: 1 }]}>{(by[l.code] ? by[l.code].name : l.code) + '  × ' + l.qty}</Text><Text style={[s.text, { fontWeight: '800' }]}>{money(by[l.code] ? by[l.code].price * l.qty : 0)}</Text><Pressable accessibilityRole="button" accessibilityLabel={L('remove')} onPress={() => setCart((c) => ({ ...c, [l.code]: 0 }))} style={{ width: 44, height: 44, alignItems: 'center', justifyContent: 'center' }}><Text style={{ fontSize: 18 }}>🗑</Text></Pressable></View>)}
            <Row strong left={L('itemsTotal')} right={money(total)} />
            <Field label={L('mobileDelivery')} value={phone} onChangeText={setPhone} keyboardType="phone-pad" autoComplete="tel" placeholder="98xxxxxxxx" />
            <Field label={L('name')} value={name} onChangeText={setName} maxLength={80} autoComplete="name" />
            {manual && <><Field label={L('typeAddress')} multiline value={address} onChangeText={setAddress} /><Field label={L('landmark')} value={landmark} onChangeText={setLandmark} /></>}
            <Button title={L('placeOrder')} busy={busy} disabled={closed || !lines.length} onPress={() => place(false)} style={{ minHeight: 58 }} />
            {closed && <Muted>{L('closed')}</Muted>}
          </Card>
        </View>
      </View>
      <Mine mine={mine} L={L} onOpen={(b) => { setBooking(b); setStep('token'); }} />
      {lines.length > 0 && !wide && (
        <View style={{ position: 'fixed', left: 0, right: 0, bottom: 0, padding: 10, backgroundColor: 'rgba(27,5,48,0.96)', borderTopWidth: 2, borderTopColor: C.gold, zIndex: 50 }}>
          <Button title={L('cart') + '  ·  ' + money(total) + '  ↓'} onPress={() => { narrator.stop(); if (cartBox.current && cartBox.current.scrollIntoView) cartBox.current.scrollIntoView({ behavior: 'smooth' }); }} />
        </View>
      )}
    </View>
  );
}

const Step = ({ sign, onPress, disabled }) => <Pressable accessibilityRole="button" accessibilityLabel={sign} disabled={disabled} onPress={onPress} style={({ pressed }) => ({ width: 48, height: 48, borderRadius: 24, backgroundColor: C.gold, alignItems: 'center', justifyContent: 'center', opacity: disabled ? 0.4 : pressed ? 0.75 : 1 })}><Text style={{ fontSize: 26, lineHeight: 30, fontWeight: '800', color: C.ink }}>{sign}</Text></Pressable>;

function LangRow({ lang, setLang }) {
  const [all, setAll] = useState(false), cur = LANGS.find((l) => l.code === lang) || LANGS[0];
  return (
    <View style={{ gap: 8 }}>
      <Button kind="plain" title={'🌐  ' + cur.label + (all ? '  ▲' : '  ▼')} label={'Language: ' + cur.english} onPress={() => setAll(!all)} />
      {all && <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 8 }}>{LANGS.map((l) => <Button key={l.code} kind={l.code === lang ? 'gold' : 'plain'} title={l.label} label={l.english} onPress={() => { setAll(false); cancelListening(); stopSpeaking(); clear(); setLang(l.code); }} />)}</View>}
    </View>
  );
}
function Mine({ mine, L, onOpen }) {
  if (!mine || !mine.length) return null;
  return <Card title={L('myOrders')}>{mine.map((b) => <Pressable key={b.customerKey} accessibilityRole="button" onPress={() => { onOpen(b); window.scrollTo(0, 0); }} style={[s.between, { minHeight: 46 }]}><Text style={{ color: C.gold2, fontSize: 22, fontWeight: '900' }}>{b.tokenNo}</Text><Text style={[s.text, { flex: 1 }]}>{L(b.status)}</Text><Text style={s.text}>{money(b.grandTotal) + (b.paid ? ' ✓' : '')}</Text></Pressable>)}</Card>;
}
