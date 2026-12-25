import React, { useEffect, useRef, useState } from 'react';
import { api, loadSession } from '../../lib/api.js';

/** V9.0 Hotel admin: WhatsApp. One-tap chat links (free, the hotel presses Send) + a picture to a customer who wrote in the last 24 hours. */
export default function WhatsAppAdmin() {
  const [s, setS] = useState(null), [msg, setMsg] = useState(''), [phone, setPhone] = useState(''), [cap, setCap] = useState('');
  const file = useRef(null);
  const load = () => api('/api/staff/v9/whatsapp').then(setS).catch(() => {});
  useEffect(() => { load(); const t = setInterval(() => { if (!document.hidden) load(); }, 20000); return () => clearInterval(t); }, []);
  if (!s) return null;
  const send = async () => {
    const f = file.current && file.current.files[0]; if (!f || !phone) { setMsg('Choose a picture and type the number.'); return; }
    const d = new FormData(); d.append('phone', phone); d.append('caption', cap); d.append('file', f);
    try {
      const r = await fetch('/api/staff/v9/whatsapp/picture', { method: 'POST', body: d, headers: { 'X-Auth-Token': (loadSession() || {}).token || '' } });
      const j = await r.json(); setMsg(r.ok ? 'Picture is on its way.' : j.message || 'Not sent.');
    } catch (e) { setMsg('Not sent: no connection.'); }
  };
  return (
    <div className="card">
      <h3>WhatsApp</h3>
      <p className="muted">{s.cloud ? 'Automatic replies: on' + (s.webhook ? '' : ' (webhook not set yet)') + '. Free messages left this month: ' + s.left + ' of ' + s.limit : 'Automatic replies: off (Setup_Keys.bat, choice 5). The buttons below work without any setup: WhatsApp opens with the text, you press Send.'}</p>
      {s.orders.length === 0 && <p className="muted">No orders with a mobile number today.</p>}
      <p>{s.orders.map((o) => <a key={o.token} className="cta small" style={{ background: '#128c4a', color: '#fff', margin: '0 8px 8px 0', display: 'inline-block' }} href={o.link} target="_blank" rel="noreferrer">Token {o.token}</a>)}</p>
      {s.cloud && <details><summary>Send a picture</summary>
        <label className="field"><span>Customer's mobile</span><input value={phone} onChange={(e) => setPhone(e.target.value)} inputMode="tel" /></label>
        <label className="field"><span>Text under the picture</span><input value={cap} onChange={(e) => setCap(e.target.value)} /></label>
        <input type="file" accept="image/png,image/jpeg" ref={file} /> <button className="small" onClick={send}>Send picture</button></details>}
      {msg && <p>{msg}</p>}
    </div>
  );
}
