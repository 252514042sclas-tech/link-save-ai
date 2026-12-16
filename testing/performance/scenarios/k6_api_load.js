import http from 'k6/http';
import { check, sleep } from 'k6';

// Controlled k6 staged load test for LinkSafe AI localhost stack.
// Usage: k6 run -e API_BASE=http://127.0.0.1/linksafe_api -e ML_BASE=http://127.0.0.1:8000 k6_api_load.js
export const options = {
  stages: [
    { duration: '10s', target: 3 },  // Warmup ramp
    { duration: '15s', target: 5 },  // Moderate local concurrency
    { duration: '10s', target: 10 }, // Controlled spike
    { duration: '5s', target: 0 },   // Recovery cooldown
  ],
  thresholds: {
    http_req_failed: ['rate<0.02'],
    http_req_duration: ['p(95)<2000'],
  },
};

const API_BASE = __ENV.API_BASE || 'http://127.0.0.1/linksafe_api';
const ML_BASE = __ENV.ML_BASE || 'http://127.0.0.1:8000';
const AUTH_TOKEN = __ENV.QA_TOKEN || '';

export default function () {
  // 1. Public knowledge read
  const faqs = http.get(`${API_BASE}/api/faqs`);
  check(faqs, { 'faqs status 200': (r) => r.status === 200 });

  // 2. Direct Linear SVM ONNX prediction
  const predict = http.post(
    `${ML_BASE}/predict`,
    JSON.stringify({ url: 'https://github.com' }),
    { headers: { 'Content-Type': 'application/json' } }
  );
  check(predict, { 'onnx predict 200': (r) => r.status === 200 });

  // 3. Authenticated endpoints when QA_TOKEN is provided
  if (AUTH_TOKEN) {
    const hdr = { headers: { Authorization: `Bearer ${AUTH_TOKEN}`, 'Content-Type': 'application/json' } };
    const dash = http.get(`${API_BASE}/api/dashboard`, hdr);
    check(dash, { 'dashboard 200': (r) => r.status === 200 });
  }

  sleep(0.25);
}
