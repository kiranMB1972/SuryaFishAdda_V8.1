// Feature: voice-pick, V6.1 "voice host" - pure rules (tested with node). Like the 8089 app: the app SPEAKS what you can say,
// LISTENS, and answers out loud + with a confetti flash of what it heard. V9.0: the voice is Kannada (Sapna) on the Kannada screens, else Indian English (Neerja).
import { matchLang, norm, cleanHeard } from './words.js';

const has = (alts, words) => (alts || []).slice(0, 2).some((a) => { const t = ' ' + norm(a) + ' '; return words.some((w) => t.indexOf(' ' + norm(w) + ' ') >= 0); });
export const INTL_WORDS = ['international', 'foreign', 'other languages', 'videsh'];
export const ORDER_WORDS = ['order', 'order now', 'menu', 'show menu', 'i want to order', 'food'];
export const GAMES_WORDS2 = ['games', 'game', 'show games', 'play games', 'play game', 'play'];
export const HELP_WORDS = ['help', 'what can i say', 'what to say', 'repeat', 'say again', 'hello', 'hi'];
export const QUIET_WORDS = ['stop', 'quiet', 'silence', 'be quiet', 'stop talking'];

/** What was heard on the Home screen -> one command (or null). A language name wins over everything else. */
export function homeCommand(alts) {
  const code = matchLang(alts);
  if (code) return { type: 'lang', code };
  if (has(alts, QUIET_WORDS)) return { type: 'quiet' };
  if (has(alts, GAMES_WORDS2)) return { type: 'games' };
  if (has(alts, INTL_WORDS)) return { type: 'intl' };
  if (has(alts, ORDER_WORDS)) return { type: 'order' };
  if (has(alts, HELP_WORDS)) return { type: 'help' };
  return null;
}

/** The spoken guide, English words (Kannada: hostWords below). Short sentences = clear on a hotel PC speaker. */
export const GUIDE_HOME = [
  'Welcome to Surya Fish Adda.',
  'Just say your language. Kannada, English, Tamil, Hindi, or any language on the screen.',
  'Say International, for Spanish or French.',
  'Say Games, to play. Say Order, to order now.',
];
export const GUIDE_GAMES = ['Say a game name, like Kollegala Grand Prix, or Kaveri Superbike. Say Exit, to come back.'];
export const SAY_INTL = 'International. Say Spanish, French, Italian or Portuguese.';
export const SAY_GAMES = 'Opening games.';
export const SAY_ORDER = 'Opening the order screen.';
export const sayGame = (name) => 'Starting ' + name + '.';
export const sayExit = 'Back to Surya Fish Adda.';
export const sayNotUnderstood = 'Sorry. Please say a language name, like Kannada, or Tamil.';

// V9.0 (owner, Dec 24 2026: "Kannada is selected but the voice is Malayalam"): the guide was always English read by Sobhana, the Malayalam voice.
// Now: Kannada screens hear Kannada; every other screen, and a PC without a Kannada voice, hears English (Neerja, Indian English).
const KN = new Map([
  [GUIDE_HOME, ['ಸೂರ್ಯ ಫಿಶ್ ಅಡ್ಡಾಗೆ ಸ್ವಾಗತ.', 'ನಿಮ್ಮ ಭಾಷೆಯ ಹೆಸರು ಹೇಳಿ. ಕನ್ನಡ, ಇಂಗ್ಲಿಷ್, ತಮಿಳು, ಹಿಂದಿ, ಅಥವಾ ಪರದೆಯ ಮೇಲಿರುವ ಯಾವುದೇ ಭಾಷೆ.', 'ಆರ್ಡರ್ ಮಾಡಲು, ಆರ್ಡರ್ ಎಂದು ಹೇಳಿ.', 'ಆಟಗಳಿಗೆ, ಗೇಮ್ಸ್ ಎಂದು ಹೇಳಿ.']],
  [SAY_INTL, 'ಅಂತರರಾಷ್ಟ್ರೀಯ ಭಾಷೆಗಳು. ಸ್ಪ್ಯಾನಿಷ್, ಫ್ರೆಂಚ್, ಇಟಾಲಿಯನ್ ಅಥವಾ ಪೋರ್ಚುಗೀಸ್ ಎಂದು ಹೇಳಿ.'],
  [SAY_GAMES, 'ಆಟಗಳನ್ನು ತೆರೆಯುತ್ತಿದ್ದೇನೆ.'],
  [SAY_ORDER, 'ಆರ್ಡರ್ ಪರದೆ ತೆರೆಯುತ್ತಿದ್ದೇನೆ.'],
  [sayNotUnderstood, 'ಕ್ಷಮಿಸಿ. ದಯವಿಟ್ಟು ಭಾಷೆಯ ಹೆಸರು ಹೇಳಿ. ಉದಾಹರಣೆಗೆ, ಕನ್ನಡ.'],
]);
const KANNADA_SCREENS = ['kn', 'tcy', 'kok'];
/** What the host says and in which language: { text, lang }. hasKannada = this PC can speak Kannada. */
export function hostWords(lines, screenLang, hasKannada) {
  const kn = hasKannada && KANNADA_SCREENS.indexOf(screenLang) >= 0 ? KN.get(lines) : null;
  const w = kn || lines;
  return { text: Array.isArray(w) ? w.join(' ') : w, lang: kn ? 'kn' : 'en' };
}

/** The confetti flash text: what was heard, shown big for 2 seconds (no notice panel). */
export function flashText(cmd, said, langName) {
  if (!cmd) return '“' + cleanHeard(String(said || '').trim()).slice(0, 28) + '” ?';
  if (cmd.type === 'lang') return langName || cmd.code;
  return { games: 'Games', intl: 'International', order: 'Order now', help: 'Help', quiet: 'Quiet' }[cmd.type] || '';
}

/** The guide is spoken on arriving at Home, at most once every few minutes (a hotel PC sits on Home all day). */
export function guideDue(lastAt, now, gapMs = 180000) { return !lastAt || now - lastAt >= gapMs; }

/** A short, unclear phrase gets "Sorry, say a language" - but at most once every 30 s, and never for long chatter in the room. */
export function shouldSaySorry(said, lastSorryAt, now) {
  const words = norm(said).split(' ').filter(Boolean).length;
  return words > 0 && words <= 4 && (!lastSorryAt || now - lastSorryAt > 30000);
}
