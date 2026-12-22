import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.barberpro.app',
  appName: 'Barber Pro',
  webDir: 'dist',
  backgroundColor: '#F4F6FA',
  android: {
    allowMixedContent: false,
  },
  plugins: {
    CapacitorHttp: { enabled: false },
  },
};

export default config;
