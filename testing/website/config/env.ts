import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';

export const QA_ENV = {
  webBaseUrl: (process.env.LINKSAFE_WEB_BASE_URL || 'http://127.0.0.1:5173').replace(/\/$/, ''),
  apiBaseUrl: (process.env.LINKSAFE_API_BASE_URL || 'http://127.0.0.1/linksafe_api').replace(/\/$/, ''),
  mlBaseUrl: (process.env.LINKSAFE_ML_BASE_URL || 'http://127.0.0.1:8000').replace(/\/$/, ''),
};

export interface EphemeralAccount {
  email: string;
  password: string;
  name: string;
  token: string;
}

export async function createEphemeralQaAccount(prefix = 'qa_web'): Promise<EphemeralAccount> {
  const suffix = `${Date.now()}_${crypto.randomBytes(3).toString('hex')}`;
  const email = `${prefix}_${suffix}@example.org`;
  const password = `QaWeb#${crypto.randomBytes(4).toString('hex')}9Z`;
  const name = `QA User ${suffix}`;

  const res = await fetch(`${QA_ENV.apiBaseUrl}/api/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
    body: JSON.stringify({ name, email, password }),
  });

  const body = (await res.json()) as { success: boolean; data?: { token: string }; message?: string };
  if (!res.ok || !body.data?.token) {
    throw new Error(`Failed to provision ephemeral QA account (${res.status}): ${body.message || 'Unknown'}`);
  }
  return { email, password, name, token: body.data.token };
}

export async function cleanupEphemeralQaAccount(token: string): Promise<void> {
  if (!token) return;
  const headers = { Authorization: `Bearer ${token}`, Accept: 'application/json' };
  try {
    await fetch(`${QA_ENV.apiBaseUrl}/api/scans`, { method: 'DELETE', headers });
    await fetch(`${QA_ENV.apiBaseUrl}/api/notifications`, { method: 'DELETE', headers });
    const inc = await fetch(`${QA_ENV.apiBaseUrl}/api/incoming-links`, { headers });
    if (inc.ok) {
      const json = (await inc.json()) as { data?: { items?: Array<{ id: number }> } };
      for (const item of json.data?.items || []) {
        await fetch(`${QA_ENV.apiBaseUrl}/api/incoming-links/${item.id}`, { method: 'DELETE', headers });
      }
    }
    await fetch(`${QA_ENV.apiBaseUrl}/api/auth/logout`, { method: 'POST', headers });
  } catch {
    // Ignore cleanup errors on already-terminated backends
  }
}

export function loadJsonFixture<T = unknown>(relativeFromTestData: string): T {
  const full = path.resolve(__dirname, '..', '..', 'test-data', relativeFromTestData);
  return JSON.parse(fs.readFileSync(full, 'utf-8')) as T;
}
