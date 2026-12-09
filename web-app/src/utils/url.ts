import type { ScanRecord, VerdictStatus } from '../types';

export function normalizeUniversalInput(raw: string): string {
  const trimmed = raw.trim();
  if (!trimmed) return '';
  if (/^[a-zA-Z][a-zA-Z0-9+.-]*:\/\//.test(trimmed)) return trimmed;
  if (/^[a-zA-Z0-9-]+\.[a-zA-Z]{2,}/.test(trimmed) || /\.onion\b/i.test(trimmed)) {
    return `http://${trimmed}`;
  }
  return trimmed;
}

export function isValidUniversalUrlInput(raw: string): boolean {
  const trimmed = raw.trim();
  if (trimmed.length < 3) return false;
  return (
    /^[a-zA-Z][a-zA-Z0-9+.-]*:\/\/\S+$/.test(trimmed) ||
    /^(?:[a-zA-Z0-9-]+\.)+(?:onion|[a-zA-Z]{2,})(?::\d{1,5})?(?:\/\S*)?$/i.test(trimmed) ||
    /^\d{1,3}(?:\.\d{1,3}){3}(?::\d{1,5})?(?:\/\S*)?$/.test(trimmed)
  );
}

export function extractUrlsFromText(text: string): string[] {
  const matches = text.match(/https?:\/\/[^\s<>"')\]\n\r]+/gi) ?? [];
  const cleaned = matches
    .map((u) => u.replace(/[.,!?;:)>\]"']+$/, ''))
    .filter((u) => {
      try {
        const parsed = new URL(u);
        return Boolean(parsed.hostname && parsed.hostname.includes('.'));
      } catch {
        return false;
      }
    });
  return Array.from(new Set(cleaned));
}

export type DetectedInputType =
  | { kind: 'empty'; detectedUrls: [] }
  | { kind: 'url'; detectedUrls: [string] }
  | { kind: 'message'; detectedUrls: string[] };

export function detectScannerInput(rawInput: string): DetectedInputType {
  const trimmed = rawInput.trim();
  if (!trimmed) {
    return { kind: 'empty', detectedUrls: [] };
  }
  const hasWhitespace = /\s/.test(trimmed);
  if (!hasWhitespace && isValidUniversalUrlInput(trimmed)) {
    return { kind: 'url', detectedUrls: [trimmed] };
  }
  return { kind: 'message', detectedUrls: extractUrlsFromText(trimmed) };
}

export function getVerdictCategory(status?: VerdictStatus, prediction?: string): 'safe' | 'suspicious' | 'malicious' | 'unverified' {
  const s = (status || '').toLowerCase();
  const p = (prediction || '').toLowerCase();
  if (s === 'malicious' || p === 'malicious') return 'malicious';
  if (s === 'suspicious' || s === 'phishing' || p === 'phishing') return 'suspicious';
  if (s === 'safe' || s === 'legitimate' || s === 'low risk' || s === 'low' || p === 'legitimate') return 'safe';
  return 'unverified';
}

export function isThreatScan(scan: Pick<ScanRecord, 'status' | 'prediction'>): boolean {
  const cat = getVerdictCategory(scan.status, scan.prediction);
  return cat === 'suspicious' || cat === 'malicious';
}

export function isCalibratedSvmConfidence(scan: ScanRecord): boolean {
  if (scan.confidence === null || scan.confidence === undefined || scan.confidence <= 0.05) {
    return false;
  }
  if (typeof scan.confidence_calibrated === 'boolean') {
    return scan.confidence_calibrated;
  }
  const method = (scan.detection_method || '').toLowerCase();
  return method.includes('svm') && !method.includes('allowlist');
}

export function formatConfidencePercent(confidence: number | null | undefined): string {
  if (confidence === null || confidence === undefined) return 'N/A';
  const pct = confidence <= 1 ? confidence * 100 : confidence;
  return `${Math.round(pct)}%`;
}

export function computeSecurityScore(scans: ScanRecord[], fallbackTotal = 0, fallbackSafe = 0, fallbackThreats = 0): number {
  const total = scans.length > 0 ? scans.length : fallbackTotal;
  if (total === 0) return 100;
  const safe = scans.length > 0 ? scans.filter((s) => getVerdictCategory(s.status, s.prediction) === 'safe').length : fallbackSafe;
  const threats = scans.length > 0 ? scans.filter((s) => isThreatScan(s)).length : fallbackThreats;
  const penalty = (threats / total) * 75;
  const unverifiedPenalty = (Math.max(0, total - safe - threats) / total) * 20;
  return Math.max(5, Math.min(100, Math.round(100 - penalty - unverifiedPenalty)));
}
