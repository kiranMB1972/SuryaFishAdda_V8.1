// V9.0: colours and sizes of the React Native screens (the same purple and gold as the PC screens).
export const C = { bg: '#2c0a4d', deep: '#1b0530', card: 'rgba(38,10,70,0.97)', line: 'rgba(255,215,106,0.45)', gold: '#f0c445', gold2: '#ffd76a', ink: '#3a2600', text: '#fffdf5', soft: '#dccdf0', red: '#d6453b', green: '#2f9a55', wa: '#128c4a' };
/** One tile colour per language, as on the PC. */
export const TILE = { kn: '#d4a017', ta: '#c02468', te: '#d07a12', ml: '#1f8f5f', hi: '#c23a3a', ur: '#2a6fb5', ar: '#13805f', fa: '#6a45b8', sa: '#b03a72', tcy: '#1f7f93', kok: '#5f8f1f', en: '#cf5a1b' };
export const WIDE = 760;                       // from here on: tablet layout, two columns
export const tablet = (width) => width >= WIDE;
