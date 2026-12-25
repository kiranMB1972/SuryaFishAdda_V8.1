import React, { useEffect, useRef, useState } from 'react';
import { Pressable, Text, View, useWindowDimensions } from 'react-native';
import { LANGS, t, WELCOME_LINES, langHint } from '../../src/lib/i18n.js';
import { api } from '../../src/lib/api.js';
import { speak, welcomeVoice, hasSpeech, stopSpeaking, phoneVoiceOk } from '../../src/lib/voice.js';
import { isMuted, sharedMute } from '../../src/features/narration-mute/state.js';
import { comeBackKey } from '../../src/features/clock-compass/clockText.js';
import { warn } from '../../src/lib/notify.js';
import { C, TILE, tablet } from '../theme.js';
import { Button, Card, s } from '../ui.jsx';
import { useLangLaunch } from '../web.jsx';
import { go } from '../App.jsx';

/** First screen: language, spoken welcome (the first tap starts it - phones allow sound only after a tap), order now. */
export default function Home({ info, lang, setLang }) {
  const { width } = useWindowDimensions();
  const [lines, setLines] = useState(null);
  const [shown, setShown] = useState(0);
  const mute = sharedMute();
  const [muted, setMuted] = useState(mute.isMuted());
  const [intl, setIntl] = useState(false);
  const run = useRef(0), want = useRef(false);
  const launch = useLangLaunch();
  useEffect(() => mute.subscribe(setMuted), []);

  const play = async (ls) => {
    const mine = ++run.current; stopSpeaking(); setShown(0);
    const v = hasSpeech() ? await welcomeVoice(lang) : null, can = v || phoneVoiceOk(lang);
    if (hasSpeech() && !can) warn('No ' + langHint(lang) + ' voice on this phone. The welcome is shown as text.', null, { lang: 'en', silent: true });
    for (let i = 0; i < ls.length && mine === run.current; i++) {
      setShown(i + 1);
      const said = can && !isMuted() ? await speak(ls[i], lang, { voice: v || undefined }) : false;
      if (said === false && mine === run.current) await new Promise((r) => setTimeout(r, 900));
    }
  };
  const stop = () => { run.current++; stopSpeaking(); if (lines) setShown(lines.length); };
  useEffect(() => {
    let live = true; run.current++; stopSpeaking(); setShown(0); setLines(null);
    const done = (ls) => { if (!live) return; setLines(ls); if (want.current) play(ls); };
    api('/api/welcome?lang=' + lang).then((w) => done(w && w.lines && w.lines.length ? w.lines : WELCOME_LINES)).catch(() => done(WELCOME_LINES));
    return () => { live = false; };
  }, [lang]);
  useEffect(() => () => { run.current++; stopSpeaking(); }, []);

  const start = () => { want.current = true; if (muted) mute.set(false, 'tap-to-start'); if (lines) play(lines); };
  const pick = (e, l) => { want.current = true; launch.fire(e.currentTarget, l.label); setIntl(false); if (l.code === lang) { if (lines) play(lines); } else setLang(l.code); };

  const open = info ? info.openNow : true, wide = tablet(width);
  const tile = (l) => (
    <Pressable key={l.code} accessibilityRole="button" accessibilityLabel={l.label + ' - ' + langHint(l.code)} accessibilityState={{ selected: l.code === lang }} onPress={(e) => pick(e, l)}
      style={({ pressed }) => ({ width: '48.5%', minHeight: 52, borderRadius: 14, alignItems: 'center', justifyContent: 'center', backgroundColor: TILE[l.code] || '#5a3a9a', borderWidth: l.code === lang ? 3 : 1, borderColor: l.code === lang ? '#fff' : 'rgba(255,255,255,0.35)', opacity: pressed ? 0.8 : 1 })}>
      <Text style={{ color: '#fff', fontSize: 19, fontWeight: '800', textShadowColor: 'rgba(0,0,0,0.45)', textShadowRadius: 3 }}>{(l.code === lang ? '✓ ' : '') + l.label}</Text>
    </Pressable>
  );
  return (
    <View style={{ flexDirection: wide ? 'row' : 'column', gap: 14, alignItems: 'stretch' }}>
      <View style={{ flex: wide ? 1 : undefined, gap: 10 }}>
        <Card>
          <Text accessibilityRole="header" style={{ color: C.gold2, fontSize: wide ? 48 : 36, lineHeight: wide ? 56 : 42, fontWeight: '900', textShadowColor: '#7a5803', textShadowOffset: { width: 0, height: 2 }, textShadowRadius: 1 }}>Surya Fish Adda</Text>
          <Text style={[s.text, { color: C.gold }]}>{info ? info.address : 'Kollegala, Chamarajanagara District, Karnataka'}</Text>
          <Text style={{ alignSelf: 'flex-start', backgroundColor: open ? '#cfeed8' : '#ffd9d3', color: open ? '#0f4a24' : '#7a1f19', fontWeight: '800', borderRadius: 999, paddingHorizontal: 14, paddingVertical: 6 }}>{open ? 'Open now, 6 AM to 10 PM' : t(lang, 'closed')}</Text>
          {shown > 0 && lines && <View accessibilityLiveRegion="polite" style={{ gap: 6 }}>{lines.slice(0, shown).map((x, i) => <Text key={i} style={[s.text, i === 0 && { fontWeight: '800', color: C.gold2 }]}>{x}</Text>)}</View>}
          <View style={s.row}>
            <Button title={'🐟  ' + t(lang, 'tapToStart')} onPress={start} style={{ flex: 1 }} />
            <Button kind={muted ? 'red' : 'plain'} title={muted ? '🔇' : '🔊'} label={muted ? t(lang, 'unmute') : t(lang, 'mute')} onPress={() => { if (muted) { mute.set(false, 'welcome-button'); if (lines) play(lines); } else { mute.set(true, 'welcome-button'); stop(); } }} style={{ width: 62, paddingHorizontal: 0 }} />
          </View>
        </Card>
        {open ? <Button title={t(lang, 'orderNow')} onPress={() => { stop(); go('/order'); }} style={{ minHeight: 60 }} />
          : <Card><Text style={[s.text, { color: C.gold2, fontWeight: '800' }]}>{t(lang, comeBackKey(new Date().getHours()))}</Text></Card>}
      </View>
      <Card title={t(lang, 'chooseLanguage')} style={{ flex: wide ? 1 : undefined }}>
        <View style={{ flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between', rowGap: 10, direction: 'ltr' }}>
          {LANGS.filter((l) => !l.intl).map(tile)}
        </View>
        <Button kind="plain" title={'🌐  ' + t(lang, 'international') + (intl ? '  ▲' : '  ▼')} onPress={() => setIntl(!intl)} />
        {intl && <View style={{ flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between', rowGap: 10, direction: 'ltr' }}>{LANGS.filter((l) => l.intl).map(tile)}</View>}
      </Card>
      {launch.node}
    </View>
  );
}
