import React from 'react';
import { ActivityIndicator, Linking, Pressable, StyleSheet, Text, TextInput, View } from 'react-native';
import { C } from './theme.js';

export const s = StyleSheet.create({
  card: { backgroundColor: C.card, borderWidth: 1, borderColor: C.line, borderRadius: 18, padding: 14, gap: 10 },
  h2: { color: C.gold2, fontSize: 19, fontWeight: '800' },
  text: { color: C.text, fontSize: 16, lineHeight: 23 },
  muted: { color: C.soft, fontSize: 14, lineHeight: 20 },
  row: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  between: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 10 },
  btn: { minHeight: 50, borderRadius: 999, paddingHorizontal: 20, paddingVertical: 10, alignItems: 'center', justifyContent: 'center', borderBottomWidth: 3 },
  btnText: { fontSize: 17, fontWeight: '800', textAlign: 'center' },
  input: { minHeight: 48, borderRadius: 12, borderWidth: 1, borderColor: C.gold, backgroundColor: C.text, color: '#241433', paddingHorizontal: 12, paddingVertical: 10, fontSize: 17, width: '100%' },
});
const KIND = { gold: [C.gold, '#7a5803', C.ink], plain: ['#4d2a80', '#b08a2a', C.text], green: [C.green, '#17552d', '#fff'], red: [C.red, '#7a1f19', '#fff'], wa: [C.wa, '#0a5a2f', '#fff'] };

export function Button({ title, onPress, kind = 'gold', disabled, busy, style, label }) {
  const [bg, edge, ink] = KIND[kind];
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={label || title} disabled={disabled || busy} onPress={onPress}
      style={({ pressed }) => [s.btn, { backgroundColor: bg, borderBottomColor: edge, opacity: disabled ? 0.45 : pressed ? 0.8 : 1 }, style]}>
      {busy ? <ActivityIndicator color={ink} /> : <Text style={[s.btnText, { color: ink }]}>{title}</Text>}
    </Pressable>
  );
}
export const Card = ({ title, children, style }) => <View style={[s.card, style]}>{title ? <Text accessibilityRole="header" style={s.h2}>{title}</Text> : null}{children}</View>;
export const Muted = ({ children }) => <Text style={s.muted}>{children}</Text>;
export const Row = ({ left, right, strong }) => <View style={s.between}><Text style={[s.text, { flexShrink: 1 }, strong && { fontWeight: '800', color: C.gold2 }]}>{left}</Text><Text style={[s.text, strong && { fontWeight: '800', color: C.gold2 }]}>{right}</Text></View>;
export const Field = React.forwardRef(function Field({ label, multiline, ...p }, ref) {
  return <View style={{ gap: 4 }}><Text style={s.muted}>{label}</Text><TextInput ref={ref} accessibilityLabel={label} style={[s.input, multiline && { minHeight: 84 }]} multiline={multiline} placeholderTextColor="#8a7a99" {...p} /></View>;
});
export const open = (url) => Linking.openURL(url);
/** A link must be a real link on the web (a UPI or WhatsApp app opens only from a tap on one). */
export const LinkButton = ({ title, href, kind = 'gold', newTab }) => {
  const [bg, edge, ink] = KIND[kind];
  return <Text accessibilityRole="link" href={href} hrefAttrs={newTab ? { target: '_blank', rel: 'noreferrer' } : undefined} style={[s.btn, s.btnText, { display: 'flex', textDecorationLine: 'none', backgroundColor: bg, borderBottomColor: edge, color: ink }]}>{title}</Text>;
};
