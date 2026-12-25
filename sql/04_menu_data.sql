-- =====================================================================================
--  Surya Fish Adda V9.0 - 04 FIRST MENU  (the same 10 dishes the app adds to an empty database)
--  INSERT IGNORE: a dish that is already there keeps the owner's own price and names.
--  Prices and costs are starting values - set the real ones on the Admin screen.
--  The admin login is NOT here: the app creates it on first start with an encrypted password.
-- =====================================================================================
USE suryafishadda;
SET NAMES utf8mb4;

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('FISH_FRY', 1, 120.00, 60.00, b'1',
  'ಮೀನು ಫ್ರೈ|ಮೀನಿನ ಫ್ರೈ|ಫಿಶ್ ಫ್ರೈ',
  'மீன் வறுவல்|மீன் ஃப்ரை|ஃபிஷ் ஃப்ரை|மீன் பொரியல்',
  'చేప వేపుడు|చేపల వేపుడు|చేపల ఫ్రై|ఫిష్ ఫ్రై',
  'മീൻ വറുത്തത്|മീൻ ഫ്രൈ|ഫിഷ് ഫ്രൈ|മീൻ പൊരിച്ചത്',
  'मछली फ्राई|फिश फ्राई|तली हुई मछली',
  'مچھلی فرائی|فش فرائی|تلی ہوئی مچھلی',
  'سمك مقلي|فش فراي',
  'ماهی سرخ کرده|ماهی سرخ‌شده|فیش فرای',
  'Fish Fry|fish fried',
  'Pescado frito|pescado frita',
  'Poisson frit|poissons frits');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('FISH_CURRY', 2, 140.00, 70.00, b'1',
  'ಮೀನು ಸಾರು|ಮೀನಿನ ಸಾರು|ಮೀನು ಕರಿ|ಫಿಶ್ ಕರಿ',
  'மீன் குழம்பு|மீன் கறி|ஃபிஷ் கறி',
  'చేపల పులుసు|చేప కూర|చేపల కూర|ఫిష్ కర్రీ',
  'മീൻ കറി|ഫിഷ് കറി',
  'मछली करी|फिश करी|मछली का सालन',
  'مچھلی کا سالن|مچھلی کری|فش کری',
  'كاري السمك|مرق السمك|فش كاري',
  'خورش ماهی|کاری ماهی|فیش کاری',
  'Fish Curry',
  'Curry de pescado',
  'Curry de poisson');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('FISH_BIRYANI', 3, 180.00, 90.00, b'1',
  'ಮೀನು ಬಿರಿಯಾನಿ|ಫಿಶ್ ಬಿರಿಯಾನಿ',
  'மீன் பிரியாணி|ஃபிஷ் பிரியாணி',
  'చేప బిర్యానీ|చేపల బిర్యానీ|ఫిష్ బిర్యానీ',
  'മീൻ ബിരിയാണി|ഫിഷ് ബിരിയാണി',
  'फिश बिरयानी|मछली बिरयानी',
  'مچھلی بریانی|فش بریانی',
  'برياني السمك|برياني سمك',
  'بریانی ماهی|فیش بریانی',
  'Fish Biryani|fish biriyani',
  'Biryani de pescado|biriyani de pescado',
  'Biryani de poisson');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('FISH_MEALS', 4, 150.00, 75.00, b'1',
  'ಮೀನು ಊಟ|ಫಿಶ್ ಮೀಲ್ಸ್',
  'மீன் சாப்பாடு|ஃபிஷ் மீல்ஸ்',
  'చేపల భోజనం|ఫిష్ మీల్స్',
  'മീൻ ഊണ്|മീൻ ഊൺ|ഫിഷ് മീൽസ്',
  'फिश मील्स|मछली थाली|फिश थाली',
  'مچھلی تھالی|فش میلز',
  'وجبة السمك|ثالي السمك',
  'غذای ماهی|سینی ماهی',
  'Fish Meals|fish meal|fish thali',
  'Menú de pescado|thali de pescado|comida de pescado',
  'Repas de poisson|thali de poisson');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('PRAWN_FRY', 5, 200.00, 110.00, b'1',
  'ಸೀಗಡಿ ಫ್ರೈ|ಪ್ರಾನ್ ಫ್ರೈ',
  'இறால் வறுவல்|இறால் ஃப்ரை|பிரான் ஃப்ரை',
  'రొయ్యల వేపుడు|రొయ్యల ఫ్రై|ప్రాన్ ఫ్రై',
  'ചെമ്മീൻ വറുത്തത്|ചെമ്മീൻ ഫ്രൈ|പ്രോൺ ഫ്രൈ',
  'झींगा फ्राई|प्रॉन फ्राई|प्रोन फ्राई',
  'جھینگا فرائی|پران فرائی',
  'روبيان مقلي|جمبري مقلي',
  'میگو سرخ کرده|میگو سوخاری',
  'Prawn Fry|prawns fry|prawn fried',
  'Gambas fritas|camarones fritos|gamba frita',
  'Crevettes frites|crevette frite');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('PRAWN_CURRY', 6, 220.00, 120.00, b'1',
  'ಸೀಗಡಿ ಸಾರು|ಸೀಗಡಿ ಕರಿ|ಪ್ರಾನ್ ಕರಿ',
  'இறால் குழம்பு|இறால் கறி|பிரான் கறி',
  'రొయ్యల కూర|రొయ్యల పులుసు|ప్రాన్ కర్రీ',
  'ചെമ്മീൻ കറി|പ്രോൺ കറി',
  'झींगा करी|प्रॉन करी',
  'جھینگا سالن|جھینگا کری|پران کری',
  'كاري الروبيان|كاري الجمبري',
  'خورش میگو|کاری میگو',
  'Prawn Curry|prawns curry',
  'Curry de gambas|curry de camarones',
  'Curry de crevettes');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('CRAB_MASALA', 7, 250.00, 140.00, b'1',
  'ಏಡಿ ಮಸಾಲ|ಕ್ರ್ಯಾಬ್ ಮಸಾಲ|ಏಡಿ',
  'நண்டு மசாலா|நண்டு',
  'పీత మసాలా|పీతల కూర|క్రాబ్ మసాలా|పీత',
  'ഞണ്ട് മസാല|ഞണ്ട് കറി|ഞണ്ട്',
  'केकड़ा मसाला|क्रैब मसाला|केकड़ा',
  'کیکڑا مصالحہ|کریب مسالہ|کیکڑا',
  'سلطعون بالبهارات|كابوريا ماسالا|سلطعون|كابوريا',
  'خرچنگ ماسالا|خرچنگ',
  'Crab Masala|crab',
  'Cangrejo masala|cangrejo',
  'Crabe masala|crabe');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('FISH_65', 8, 160.00, 80.00, b'1',
  'ಫಿಶ್ 65|ಮೀನು 65',
  'ஃபிஷ் 65|மீன் 65',
  'ఫిష్ 65|చేప 65',
  'ഫിഷ് 65|മീൻ 65',
  'फिश 65|फिश सिक्सटी फाइव',
  'فش 65|مچھلی 65',
  'سمك 65|فش 65',
  'ماهی 65|فیش 65',
  'Fish 65|fish sixty five',
  'Pescado 65',
  'Poisson 65');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('SEER_TAWA_FRY', 9, 260.00, 150.00, b'1',
  'ಅಂಜಲ್ ತವಾ ಫ್ರೈ|ಅಂಜಲ್ ಫ್ರೈ|ಅಂಜಲ್',
  'வஞ்சிரம் தவா ஃப்ரை|வஞ்சிரம் வறுவல்|வஞ்சிரம்',
  'వంజరం తవా ఫ్రై|వంజరం వేపుడు|వంజరం',
  'നെയ്മീൻ തവ ഫ്രൈ|നെയ്മീൻ വറുത്തത്|നെയ്മീൻ',
  'सुरमई तवा फ्राई|सुरमई फ्राई|सीर फिश तवा फ्राई',
  'سرمئی توا فرائی|سرمئی',
  'سمك الكنعد المقلي|كنعد',
  'ماهی شیر سرخ کرده|ماهی شیر|شیر ماهی',
  'Seer Fish Tawa Fry|seer fish|anjal|surmai|tawa fry',
  'Carite a la plancha|carite',
  'Thazard à la plancha|thazard');

INSERT IGNORE INTO menu_item (code, sort_order, price, cost, available,
  name_kn, name_ta, name_te, name_ml, name_hi, name_ur, name_ar, name_fa, name_en, name_es, name_fr)
VALUES ('MACKEREL_FRY', 10, 110.00, 55.00, b'1',
  'ಬಂಗುಡೆ ಫ್ರೈ|ಬಂಗುಡೆ',
  'அயிலை மீன் வறுவல்|கானாங்கெளுத்தி வறுவல்|அயிலை|கானாங்கெளுத்தி',
  'కనగర్తల వేపుడు|కనగర్త',
  'അയല വറുത്തത്|അയല ഫ്രൈ|അയല',
  'बांगड़ा फ्राई|बांगड़ा|मैकरल फ्राई',
  'بانگڑا فرائی|بانگڑا',
  'سمك الماكريل المقلي|ماكريل',
  'ماکرل سرخ کرده|ماکرل',
  'Mackerel Fry|bangude|bangda|mackerel',
  'Caballa frita|caballa',
  'Maquereau frit|maquereau');
