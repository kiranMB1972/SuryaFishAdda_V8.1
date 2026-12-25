import React, { useEffect, useRef, useState } from 'react';
import { Text, View } from 'react-native';
import { t } from '../../src/lib/i18n.js';
import { api, money } from '../../src/lib/api.js';
import { info as note, warn } from '../../src/lib/notify.js';
import { allVerified, mergePayees, phaseOf, upiLink } from '../../src/features/bulk-pay/logic.js';
import { isBulkBooking } from '../../src/features/bulk-order/bulk.js';
import useRetest from '../../src/features/retest/useRetest.js';
import { eligible, net as netOf, text as rt } from '../../src/features/retest/retest.js';
import { billWords, emailOk } from '../../src/features/send-bill/sendBill.js';
import { needsPrompt, words as door, DONE } from '../../src/features/doorstep/doorstep.js';
import { loadCheckout } from '../../src/features/bulk-pay/checkout.js';
import { C } from '../theme.js';
import { Button, Card, Field, LinkButton, Muted, Row, s } from '../ui.jsx';
import { Qr } from '../web.jsx';

/** Token, live status, payment (UPI, Rs 1 test, bulk = pay first, Razorpay when the hotel has it), bill, e-mail / WhatsApp, door-step. */
export default function Token({ booking: b, lang, info, upi, onError, onChanged, onAgain }) {
  const L = (k, v) => t(lang, k, v);
  const bulk = isBulkBooking(b, upi.limits), phase = phaseOf({ bulk, paid: b.paid, claimed: b.paymentClaimed, verified: allVerified(upi.upi) });
  const was = useRef(null);
  useEffect(() => { const w = was.current; if (w && w.key === b.customerKey) { if (!w.paid && b.paid) note(L('paidOk') + ' ✓'); else if (w.claimed && !b.paymentClaimed && !b.paid) warn(L('payNotReceived')); } was.current = { key: b.customerKey, paid: b.paid, claimed: b.paymentClaimed }; }, [b]);
  return (
    <View style={{ gap: 14 }}>
      <Card style={{ borderColor: C.gold, borderWidth: 2 }}>
        <View style={s.between}>
          <View><Text style={s.text}>{L('tokenIs')}</Text><Text style={{ color: C.gold2, fontSize: 68, lineHeight: 76, fontWeight: '900' }}>{b.tokenNo}</Text></View>
          <Text accessibilityLiveRegion="polite" style={{ backgroundColor: b.status === 'CANCELLED' ? C.red : C.green, color: '#fff', fontWeight: '800', borderRadius: 999, paddingHorizontal: 14, paddingVertical: 8 }}>{L(b.status)}</Text>
        </View>
        <Muted>{b.bookedAt}</Muted>
        {b.items.map((i) => <Row key={i.code} left={i.qty + ' × ' + i.nameEn} right={money(i.lineTotal)} />)}
        {Number(b.deliveryCharge) > 0 && <Row left={L('deliveryCharge')} right={money(b.deliveryCharge)} />}
        <Row strong left={L('grandTotal')} right={money(b.grandTotal)} />
        {b.paid && <LinkButton kind="plain" newTab title="Download bill (PDF)" href={'/api/v4/bill/' + b.customerKey} />}
      </Card>
      {b.status !== 'CANCELLED' && <Pay b={b} phase={phase} lang={lang} L={L} info={info} payees={mergePayees(info && info.upiPayees, upi.upi)} onError={onError} onChanged={onChanged} />}
      <Door b={b} lang={lang} />
      <Send b={b} lang={lang} onError={onError} />
      <Button kind="plain" title={L('bookAgain')} onPress={onAgain} />
    </View>
  );
}

function Pay({ b, phase, lang, L, info, payees, onError, onChanged }) {
  const [ref, setRef] = useState(''), [busy, setBusy] = useState(false), [testing, setTesting] = useState(false), [sent, setSent] = useState(false);
  const rs = useRetest(b.customerKey, !b.paid && !b.paymentClaimed);
  if (phase === 'PAID') return <Card><Text style={[s.text, { color: '#9df0b8', fontWeight: '800' }]}>{(b.paymentMethod === 'RAZORPAY' ? L('paidOnline') : L('paidOk')) + ' ✓'}</Text></Card>;
  if (phase === 'CLAIMED') return <Card><Text style={s.text}>{L('paymentSent')}</Text></Card>;
  const first = phase === 'TEST', small = first || (testing && rs.state !== 'CONFIRMED');
  const amount = small ? '1.00' : netOf(b.grandTotal, rs.state), tn = 'Surya Fish Adda ' + (first ? 'test ' : '') + 'token ' + b.tokenNo;
  const run = async (f) => { setBusy(true); try { await f(); } catch (e) { onError(e); } finally { setBusy(false); } };
  const claim = () => run(async () => { onChanged(await api('/api/customer/bookings/' + b.customerKey + '/upi-paid', { method: 'POST', body: { upiRef: ref || null, payee: null } })); note(L('paymentSent')); });
  const claimTest = () => run(async () => { await api('/api/v21/upi/test-claim', { method: 'POST', body: { mobile: payees[0] ? payees[0].mobile : null, ref: ref || null } }); setSent(true); note(L('bulkWait')); });
  const startTest = () => { setTesting(true); rs.claim('').catch(() => {}); };
  const online = () => run(async () => {
    if (!(await loadCheckout())) throw Object.assign(new Error('Razorpay could not load - check the internet'), { code: 'NETWORK' });
    const o = await api('/api/customer/bookings/' + b.customerKey + '/razorpay/order', { method: 'POST' });
    const rz = new window.Razorpay({ key: o.keyId, order_id: o.orderId, amount: o.amount, currency: o.currency, name: o.name, description: o.description, prefill: { contact: o.contact || '' }, theme: { color: '#4a1677' },
      handler: (r) => { api('/api/customer/bookings/' + b.customerKey + '/razorpay/verify', { method: 'POST', body: r }).then((x) => { onChanged(x); note(L('paidOnline')); }).catch(onError); } });
    rz.on('payment.failed', (r) => { api('/api/v21/pay/' + b.customerKey + '/failed', { method: 'POST' }).catch(() => {}); onError({ code: 'PAY_FAILED', message: (r && r.error && r.error.description) || 'Payment failed' }); });
    rz.open();
  });
  return (
    <Card title={(first ? L('bulkTestTitle') : L('payUpi')) + '   ₹' + (small ? '1' : Number(amount).toFixed(0))}>
      {first && <Muted>{L('bulkTestHelp')}</Muted>}
      {!first && rs.state === 'CONFIRMED' && <><Row left={rt(lang, 'bill')} right={money(b.grandTotal)} /><Row left={rt(lang, 'less')} right="- ₹1" /><Row strong left={rt(lang, 'netL')} right={'₹' + Number(amount).toFixed(0)} /></>}
      {!first && testing && rs.state !== 'CONFIRMED' && <><Muted>{rt(lang, 'how')}</Muted><Button kind="plain" title="×" label="Close" onPress={() => setTesting(false)} /></>}
      {!first && !testing && rs.state === 'NONE' && eligible(b.grandTotal) && <Button kind="plain" title={rt(lang, 'test')} onPress={startTest} />}
      {!first && !testing && rs.state === 'CLAIMED' && <Muted>{rt(lang, 'wait')}</Muted>}
      {!small && info && info.razorpayEnabled && <><Button title={L('payOnline')} busy={busy} onPress={online} /><Muted>{L('orPayUpi')}</Muted></>}
      {!(info && info.razorpayEnabled) && <Muted>{L('payToMobile')}</Muted>}
      {payees.map((p) => {
        const d = String(p.mobile).replace(/^\+91/, ''), link = upiLink(p.vpa, 'Surya Fish Adda (' + p.name + ')', amount, tn);
        return (
          <View key={p.mobile} style={{ gap: 8, borderTopWidth: 1, borderTopColor: C.line, paddingTop: 10 }}>
            <View style={s.between}><View><Text style={s.text}>{p.name}</Text><Text selectable style={{ color: C.gold2, fontSize: 21, fontWeight: '800' }}>{d.slice(0, 5) + ' ' + d.slice(5)}</Text></View>
              <Button kind="plain" title={L('copy')} onPress={() => { try { navigator.clipboard.writeText(d); } catch (e) { /* old browser */ } note(d, null, { silent: true }); }} /></View>
            {link && <LinkButton title={L('openUpiApp')} href={link} />}
            {link && <Qr payee={p} amount={amount} tn={tn} />}
          </View>
        );
      })}
      <Field label={L('upiRef')} value={ref} onChangeText={setRef} keyboardType="number-pad" />
      {first ? <Button kind="green" title={sent ? L('bulkWait') : L('bulkTestDone')} disabled={sent} busy={busy} onPress={claimTest} /> : <Button kind="green" title={L('iHavePaid')} busy={busy} onPress={claim} />}
    </Card>
  );
}

function Door({ b, lang }) {
  const w = door(lang), [state, setState] = useState('NONE');
  useEffect(() => { let live = true; if (b.paid && b.mode === 'ONLINE') api('/api/v42/doorstep/' + b.customerKey).then((v) => { if (live) setState(v.state); }).catch(() => {}); return () => { live = false; }; }, [b.customerKey, b.paid]);
  if (b.paid && DONE.indexOf(state) >= 0) return <Card><Text style={s.text}>{'📍 ' + w.ok}</Text></Card>;
  return needsPrompt(b, state) ? <LinkButton title={'📍 ' + w.btn} href={'/?ui=react#/where/' + b.customerKey} /> : null;
}

function Send({ b, lang, onError }) {
  const w = billWords(lang), [c, setC] = useState(null), [mail, setMail] = useState(''), [busy, setBusy] = useState(false);
  useEffect(() => { let live = true; api('/api/v9/contact/' + b.customerKey).then((r) => { if (live) { setC(r); setMail(r.email || ''); } }).catch(() => {}); return () => { live = false; }; }, [b.customerKey]);
  if (!c || (!c.emailReady && !c.whatsapp)) return null;
  const send = async () => { setBusy(true); try { await api('/api/v9/contact/' + b.customerKey, { method: 'POST', body: { email: mail.trim() } }); note(w.sent + ' ✓', null, { silent: true }); } catch (e) { onError(e); } finally { setBusy(false); } };
  return (
    <Card title={w.title}>
      {!!c.whatsapp && <><LinkButton kind="wa" newTab title={w.wa} href={c.whatsapp} /><Muted>{w.hint}</Muted></>}
      {c.emailReady && <><Field label={w.mail} value={mail} onChangeText={setMail} keyboardType="email-address" autoCapitalize="none" autoComplete="email" /><Button kind="plain" title={w.send} busy={busy} disabled={!emailOk(mail)} onPress={send} /></>}
    </Card>
  );
}
