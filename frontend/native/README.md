# native - the phone and tablet screens (React Native, V9.0)
Written with React Native components and built for the browser by react-native-web (`npm run build` makes both the PC and the phone pages).
- `App.jsx` header, notices, footer · `screens/Home.jsx`, `Order.jsx`, `Token.jsx` · `ui.jsx` buttons, cards, fields · `theme.js` colours
- `web.jsx` the parts that are web components (aquarium, map, radio, QR). Shared rules (words in 16 languages, voice, prices, bulk orders, UPI) come from `../src`, so PC and phone never differ.
- **Store app (APK / iPhone), later:** needs native versions of `web.jsx`, of the voice (`expo-speech`), storage, location and hash routes. Not part of V9.0.
