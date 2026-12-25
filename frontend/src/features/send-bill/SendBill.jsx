import React, { useEffect, useState } from 'react';
import { api } from '../../lib/api.js';
import { info as note } from '../../lib/notify.js';
import { billWords, emailOk } from './sendBill.js';

/** V9.0: under the token - e-mail box and WhatsApp button. Each shows only when the hotel has set it up. */
export default function SendBill({ booking, lang, onError }) {
  const [c, setC] = useState(null), [mail, setMail] = useState(''), [busy, setBusy] = useState(false);
  const w = billWords(lang), key = booking.customerKey;
  useEffect(() => { let live = true; api('/api/v9/contact/' + key).then((r) => { if (live) { setC(r); setMail(r.email || ''); } }).catch(() => {}); return () => { live = false; }; }, [key]);
  if (!c || (!c.emailReady && !c.whatsapp)) return null;
  const send = async () => {
    setBusy(true);
    try { await api('/api/v9/contact/' + key, { method: 'POST', body: { email: mail.trim() } }); note(w.sent + ' ✓', null, { silent: true }); } catch (e) { onError(e); } finally { setBusy(false); }
  };
  return (
    <div className="card">
      <h2>{w.title}</h2>
      {c.whatsapp && <><a className="cta small" style={{ background: '#128c4a', color: '#fff' }} href={c.whatsapp} target="_blank" rel="noreferrer">{w.wa}</a><p className="muted">{w.hint}</p></>}
      {c.emailReady && <label className="field"><span>{w.mail}</span><input type="email" inputMode="email" autoComplete="email" value={mail} onChange={(e) => setMail(e.target.value)} dir="ltr" /></label>}
      {c.emailReady && <button className="ghost" type="button" disabled={busy || !emailOk(mail)} onClick={send}>{w.send}</button>}
    </div>
  );
}
