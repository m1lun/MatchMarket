import { execFileSync } from 'node:child_process';
import net from 'node:net';
import path from 'node:path';

export const TEST_COMPOSE_FILE = path.join(__dirname, '..', '..', 'docker-compose.test.yml');
export const STARTED_MONGO_FLAG = '__startedTestMongo';

const TEST_MONGO_HOST = '127.0.0.1';
const TEST_MONGO_PORT = 27018;
const PORT_CHECK_TIMEOUT_MS = 1000;

function testMongoIsListening(): Promise<boolean> {
  return new Promise((resolve) => {
    const socket = net.connect({ host: TEST_MONGO_HOST, port: TEST_MONGO_PORT });
    const finish = (listening: boolean): void => {
      socket.destroy();
      resolve(listening);
    };
    socket.setTimeout(PORT_CHECK_TIMEOUT_MS, () => {
      finish(false);
    });
    socket.once('connect', () => {
      finish(true);
    });
    socket.once('error', () => {
      finish(false);
    });
  });
}

// Starts the throwaway MongoDB the no-mock tests use, unless TEST_MONGODB_URI
// points elsewhere or one is already running.
export default async function globalSetup(): Promise<void> {
  if (process.env.TEST_MONGODB_URI !== undefined || (await testMongoIsListening())) {
    return;
  }
  try {
    execFileSync('docker', ['compose', '-f', TEST_COMPOSE_FILE, 'up', '-d', '--wait'], { stdio: 'inherit' });
    Reflect.set(globalThis, STARTED_MONGO_FLAG, true);
  } catch {
    console.warn('Could not start the test MongoDB with Docker; tests that need it will fail.');
  }
}
