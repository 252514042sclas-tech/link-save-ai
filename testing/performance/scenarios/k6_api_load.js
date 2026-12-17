import http from 'k6/http';
import { check, sleep } from 'k6';

// Controlled k6 staged load test for LinkSafe AI (API + Dashboard + Auth Burst + Web SPA + FastAPI ONNX).
// Usage: k6 run -e API_BASE=http://127.0.0.1/linksafe_api -e ML_BASE=http://127.0.0.1:8000 -e WEB_BASE=http://127.0.0.1:5173 k6_api_load.js
export const options = {
  stages: [
    { duration: '8s', target: 3 },  // Warmup ramp
    { duration: '12s', target: 6 }, // Controlled multi-VU concurrency
    { duration: '8s', target: 8 },  // Controlled auth + dashboard peak
    { duration: '4s', target: 0 },  // Recovery cooldown
  ],
  thresholds: {
    http_req_failed: ['rate<0.02'],
    http_req_duration: ['p(95)<2000'],
  },
};

const API_BASE = (__ENV.API_BASE || 'http://127.0.0.1/linksafe_api').replace(/\/$/, '');
const ML_BASE = (__ENV.ML_BASE || 'http://127.0.0.1:8000').replace(/\/$/, '');
const WEB_BASE = (__ENV.WEB_BASE || '').replace(/\/$/, '');

export function setup() {
  const email = `k6_perf_${Date.now()}@example.org`;
  const password = `K6Perf#${Date.now()}9Z`;
  const res = http.post(
    `${API_BASE}/api/auth/register`,
    JSON.stringify({ name: 'k6 Perf QA', email, password }),
    { headers: { 'Content-Type': 'application/json', Accept: 'application/json' } }
  );
  let token = '';
  if (res.status === 201) {
    try {
      token = JSON.parse(res.body).data.token || '';
    } catch (_) {}
  }
  return { email, password, token };
}

export default function (data) {
  // 1. Public knowledge endpoint benchmark
  const faqs = http.get(`${API_BASE}/api/faqs`);
  check(faqs, { 'faqs status 200': (r) => r.status === 200 });

  // 2. Direct Linear SVM ONNX prediction benchmark
  const predict = http.post(
    `${ML_BASE}/predict`,
    JSON.stringify({ url: 'https://github.com' }),
    { headers: { 'Content-Type': 'application/json' } }
  );
  check(predict, { 'onnx predict 200': (r) => r.status === 200 });

  // 3. Authenticated Dashboard + Scans API load
  if (data && data.token) {
    const authHdr = { headers: { Authorization: `Bearer ${data.token}`, 'Content-Type': 'application/json' } };
    const dash = http.get(`${API_BASE}/api/dashboard`, authHdr);
    check(dash, { 'dashboard 200': (r) => r.status === 200 });

    const hist = http.get(`${API_BASE}/api/scans`, authHdr);
    check(hist, { 'scans history 200': (r) => r.status === 200 });
  }

  // 4. Authentication burst check (periodic login every 5th iteration)
  if (__ITER % 5 === 0 && data && data.email) {
    const login = http.post(
      `${API_BASE}/api/auth/login`,
      JSON.stringify({ email: data.email, password: data.password }),
      { headers: { 'Content-Type': 'application/json' } }
    );
    check(login, { 'auth login 200': (r) => r.status === 200 });
  }

  // 5. Web SPA / proxy performance check when WEB_BASE is supplied
  if (WEB_BASE) {
    const spa = http.get(`${WEB_BASE}/`);
    check(spa, { 'web spa root 200': (r) => r.status === 200 });
  }

  sleep(0.2);
}

export function teardown(data) {
  if (data && data.token) {
    const hdr = { headers: { Authorization: `Bearer ${data.token}` } };
    http.del(`${API_BASE}/api/scans`, null, hdr);
    http.post(`${API_BASE}/api/auth/logout`, null, hdr);
  }
}
