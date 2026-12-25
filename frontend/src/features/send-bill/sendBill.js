// Feature: send-bill (V9.0) - "send my order": to the customer's e-mail, or through the hotel's WhatsApp chat (free: the customer writes first). Words only.
const W = {
  en: { title: 'Get your order on your phone', mail: 'E-mail address', send: 'Send', sent: 'Sent to your e-mail', wa: 'Get it on WhatsApp', hint: 'WhatsApp opens with your order number. Press Send there.' },
  kn: { title: 'ನಿಮ್ಮ ಆರ್ಡರ್ ವಿವರ ಪಡೆಯಿರಿ', mail: 'ಇಮೇಲ್ ವಿಳಾಸ', send: 'ಕಳುಹಿಸಿ', sent: 'ನಿಮ್ಮ ಇಮೇಲ್‌ಗೆ ಕಳುಹಿಸಲಾಗಿದೆ', wa: 'WhatsApp ನಲ್ಲಿ ಪಡೆಯಿರಿ', hint: 'ನಿಮ್ಮ ಆರ್ಡರ್ ಸಂಖ್ಯೆಯೊಂದಿಗೆ WhatsApp ತೆರೆಯುತ್ತದೆ. ಅಲ್ಲಿ Send ಒತ್ತಿ.' },
};
export const billWords = (lang) => W[lang === 'tcy' || lang === 'kok' ? 'kn' : lang] || W.en;
export const emailOk = (e) => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(String(e || '').trim());
