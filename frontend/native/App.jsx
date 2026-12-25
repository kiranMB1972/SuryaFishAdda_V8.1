import React, { useEffect, useRef, useState } from 'react';
import { Image, Pressable, Text, View, useWindowDimensions } from 'react-native';
import { t, langInfo, langHint } from '../src/lib/i18n.js';
import { api } from '../src/lib/api.js';
import { speak, noticeVoice, setVoiceTroubleHandler } from '../src/lib/voice.js';
import { warn, error as fail, clear, setSpeaker, setPolicy, info as note, dismiss } from '../src/lib/notify.js';
import { loadPronounce } from '../src/features/pronounce/pronounce.js';
import { applyDeviceClasses } from '../src/features/device-sense/deviceSense.js';
import { phoneTtsHint } from '../src/features/mobile-edge/mobileEdge.js';
import { hw } from '../src/features/header-words/words.js';
import { dateText, timeText } from '../src/features/clock-compass/clockText.js';
import { C, tablet } from './theme.js';
import { Aquarium, EdgeGate, Learn, LocatorChip, Notices, RadioButton, RadioPlayer, RadioSlot, Share, Tools } from './web.jsx';
import Home from './screens/Home.jsx';
import Order from './screens/Order.jsx';
import { webRoute } from './routes.js';

const read = () => (window.location.hash || '#/').slice(1) || '/';
export const go = (r) => { window.location.hash = '#' + r; };

export default function App() {
  const [route, setRoute] = useState(read());
  const [lang, setLangState] = useState(() => { try { return sessionStorage.getItem('fishadda.lang') || 'kn'; } catch (e) { return 'kn'; } });
  const [info, setInfo] = useState(null);
  const [extras, setExtras] = useState(false);                     // aquarium + radio come after the first screen
  const { width } = useWindowDimensions();
  const langRef = useRef(lang); langRef.current = lang;
  const setLang = (l) => { setLangState(l); try { sessionStorage.setItem('fishadda.lang', l); } catch (e) { /* private mode */ } };

  useEffect(() => {
    const on = () => { clear(); setRoute(read()); window.scrollTo(0, 0); };
    window.addEventListener('hashchange', on);
    const load = () => api('/api/info').then(setInfo).catch(() => warn(t(langRef.current, 'E_NETWORK')));
    load(); const id = setInterval(() => { if (!document.hidden) load(); }, 60000);
    api('/api/v21/notice-policy').then(setPolicy).catch(() => {});
    loadPronounce(); applyDeviceClasses(); document.documentElement.classList.add('is-phone');
    const x = setTimeout(() => setExtras(true), 900);
    return () => { window.removeEventListener('hashchange', on); clearInterval(id); clearTimeout(x); };
  }, []);
  // staff screens and the door-step page stay React on every device
  const web = webRoute(route);
  useEffect(() => { if (web) window.location.replace('/?ui=react#' + route); }, [web, route]);

  // every notice is also spoken, in the chosen language
  useEffect(() => {
    setSpeaker((kind, text, l) => { const c = l || langRef.current; noticeVoice(c).then((v) => speak(text, c, { interrupt: true, voice: v || undefined })); });
    const said = {}; let last = null;
    setVoiceTroubleHandler((l) => { if (said[l]) return; said[l] = true; if (last != null) dismiss(last); last = warn(phoneTtsHint(langHint(l), navigator.userAgent), 20000, { lang: 'en', silent: true }); });
    return () => { setSpeaker(null); setVoiceTroubleHandler(null); };
  }, []);
  const down = useRef(false);
  useEffect(() => { const d = !!(info && info.db && info.db.up === false); if (d && !down.current) fail(t(lang, 'E_DB_DOWN')); down.current = d; }, [info && info.db && info.db.up]);

  if (web) return null;
  const L = (k, v) => t(lang, k, v), rtl = langInfo(lang).rtl;
  return (
    <EdgeGate>
      {extras && <Aquarium lang={lang} />}
      <View style={{ minHeight: '100vh', zIndex: 1 }}>
        <Notices side="right" />
        <View style={{ backgroundColor: 'rgba(27,5,48,0.92)', borderBottomWidth: 2, borderBottomColor: C.gold, paddingHorizontal: 12, paddingVertical: 8, gap: 6 }}>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 10 }}>
            <Pressable accessibilityRole="button" accessibilityLabel="Home" onPress={() => go('/')} style={{ width: 44, height: 44, borderRadius: 22, backgroundColor: C.gold, alignItems: 'center', justifyContent: 'center' }}><Text style={{ fontSize: 20 }}>🏠</Text></Pressable>
            <Clock />
            <View style={{ flex: 1 }} />
            <RadioButton lang={lang} />
            <Image source={{ uri: '/brand/webnine-logo.png' }} accessibilityLabel="Powered by WebNine Technology" style={{ width: 34, height: 36 }} resizeMode="contain" />
          </View>
          <Tools><LocatorChip lang={lang} say={note} /><Learn lang={lang} /><Share L={L} lang={lang} /></Tools>
          <RadioSlot />
        </View>
        <View style={{ flex: 1, width: '100%', maxWidth: 1100, alignSelf: 'center', padding: tablet(width) ? 20 : 12, gap: 14, direction: rtl ? 'rtl' : 'ltr' }}>
          {route.indexOf('/order') === 0 ? <Order info={info} lang={lang} setLang={setLang} /> : <Home info={info} lang={lang} setLang={setLang} />}
        </View>
        <Foot version={info && info.version} admin={hw(lang, 'hotelAdmin')} />
      </View>
      {extras && <RadioPlayer lang={lang} />}
    </EdgeGate>
  );
}

function Clock() {
  const [d, setD] = useState(new Date());
  useEffect(() => { const i = setInterval(() => setD(new Date()), 1000); return () => clearInterval(i); }, []);
  return <View><Text style={{ color: C.gold2, fontWeight: '800', fontSize: 16, fontVariant: ['tabular-nums'] }}>{timeText(d)}</Text><Text style={{ color: C.text, fontSize: 12 }}>{dateText(d)}</Text></View>;
}

function Foot({ version, admin }) {
  return (
    <View style={{ backgroundColor: 'rgba(27,5,48,0.92)', padding: 14, gap: 6, borderTopWidth: 1, borderTopColor: C.line }}>
      <View style={{ flexDirection: 'row', alignItems: 'center', gap: 10 }}>
        <Image source={{ uri: '/brand/webnine-logo.png' }} accessibilityLabel="WebNine Technology" style={{ width: 38, height: 40 }} resizeMode="contain" />
        <View style={{ flex: 1 }}>
          <Text style={{ color: C.text, fontSize: 13, fontWeight: '700' }}>Powered by: WebNine Technology</Text>
          <Text style={{ color: C.soft, fontSize: 12 }}>7/248-O, RamaChandra Mission Road, Kollegal - 571440{version ? ' · V' + version : ''}</Text>
        </View>
      </View>
      <View style={{ flexDirection: 'row', justifyContent: 'space-between' }}>
        <Text accessibilityRole="link" href="/?ui=react#/staff" style={{ color: C.soft, fontSize: 13, paddingVertical: 8 }}>{admin}</Text>
        <Text accessibilityRole="link" href="https://claude.ai" style={{ color: C.gold2, fontSize: 11, paddingVertical: 8 }}>claude.ai enhanced</Text>
      </View>
    </View>
  );
}
