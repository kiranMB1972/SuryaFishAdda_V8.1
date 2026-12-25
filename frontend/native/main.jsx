import { AppRegistry } from 'react-native';
import App from './App.jsx';
import { startRunLog } from '../src/features/run-log/index.js';
import '../src/styles.css';
import '../src/features/theme-3d/theme3d.css';
import '../src/features/gold-tools/gold-tools.css';
import './native.css';

startRunLog();
AppRegistry.registerComponent('SuryaFishAdda', () => App);
AppRegistry.runApplication('SuryaFishAdda', { rootTag: document.getElementById('root') });
