import { execFileSync } from 'node:child_process';

import { STARTED_MONGO_FLAG, TEST_COMPOSE_FILE } from './globalSetup';

// Stops the test MongoDB only if globalSetup started it.
export default function globalTeardown(): void {
  if (Reflect.get(globalThis, STARTED_MONGO_FLAG) === true) {
    execFileSync('docker', ['compose', '-f', TEST_COMPOSE_FILE, 'down'], { stdio: 'ignore' });
  }
}
