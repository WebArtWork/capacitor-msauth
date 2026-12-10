import { registerPlugin } from '@capacitor/core';

import type { MsAuthPlugin as MsAuthPluginDefinition } from './definitions';

const MsAuthPlugin = registerPlugin<MsAuthPluginDefinition>('MsAuthPlugin', {
  web: () => import('./web').then(m => new m.MsAuthWeb()),
});

export * from './definitions';
export { MsAuthPlugin };
