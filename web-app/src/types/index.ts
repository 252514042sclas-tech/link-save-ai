export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  error: string | null;
  timestamp: string;
}

export interface User {
  id: number;
  name: string;
  email: string;
  created_at?: string | null;
}

export interface AuthResponseData {
  user: User;
  token: string;
}

export type VerdictStatus = 'Safe' | 'Suspicious' | 'Malicious' | 'Unable to Verify' | string;

export interface UrlFeatures {
  url_length?: number;
  domain_length?: number;
  path_length?: number;
  dot_count?: number;
  slash_count?: number;
  hyphen_count?: number;
  special_char_count?: number;
  has_https?: number | boolean;
  has_ip?: number | boolean;
  has_at_symbol?: number | boolean;
  subdomain_count?: number;
  prefix_suffix_hyphen?: number | boolean;
  tiny_url?: number | boolean;
  has_redirect_param?: number | boolean;
  redirect_target?: string | null;
  keyword_count?: number;
  tld?: string | null;
  registered_domain?: string | null;
  domain_entropy?: number;
  is_random_domain?: number | boolean;
  has_obfuscation?: number | boolean;
  lookalike_target?: string | null;
  unusual_port?: number | null;
  unusual_signal_count?: number;
  matched_keywords?: string[];
}

export interface ScanRecord {
  id: string;
  saved_id?: number;
  url: string;
  normalized_url?: string;
  domain: string;
  status: VerdictStatus;
  prediction?: string;
  ml_prediction_label?: string;
  verification_status?: string;
  is_demonstration_domain?: boolean;
  threat_intel_checked?: boolean;
  risk_score: number | null;
  confidence: number | null;
  confidence_calibrated?: boolean;
  detection_method: string | null;
  model_name?: string | null;
  isHttps: boolean;
  timestamp: string;
  created_at?: string;
  isSaved: boolean;
  details: string;
  source?: string | null;
  features?: UrlFeatures | null;
  risk_indicators?: string[];
  xai_reasons?: string[];
  custom_title?: string | null;
  category?: string | null;
}

export interface MessageWarning {
  category: string;
  severity: string;
  indicator: string;
  detail: string;
}

export interface MessageScanResponse {
  extracted_urls_count: number;
  url_results: ScanRecord[];
  message_risk_level: string;
  message_warnings: MessageWarning[];
  overall_status: VerdictStatus;
  assessment_reason?: string;
  recommendations: string[];
  privacy_notice?: string;
}

export interface SecurityReportItem {
  id: number;
  scan_id?: number | null;
  url: string;
  domain: string;
  report_type: string;
  description: string;
  status: string;
  formatted_time: string;
}

export interface DashboardData {
  total_scans: number;
  safe_scans: number;
  suspicious_scans: number;
  unverified_scans: number;
  today_scans: number;
  week_scans: number;
  https_percentage: number;
  saved_links_count: number;
  reports_count: number;
  active_reports_count: number;
  confirmed_reports_count: number;
  has_suspicious: boolean;
  protection_title: string;
  protection_subtitle: string;
  user: User | null;
  recent_scans: ScanRecord[];
  recent_reports: SecurityReportItem[];
}

export interface ProfileData {
  id: number;
  name: string;
  email: string;
  member_since: string | null;
  total_scans: number;
  safe_scans: number;
  threat_scans: number;
  recent_history: ScanRecord[];
}

export interface UserSettings {
  notifications_enabled: boolean;
  auto_scan_clipboard: boolean;
  dark_mode_enabled: boolean;
}

export interface IncomingLinkItem {
  id: number;
  scan_id: number | null;
  url: string;
  normalized_url: string;
  domain: string;
  source_app: string;
  package_name?: string | null;
  status: 'Pending' | VerdictStatus;
  prediction?: string | null;
  risk_score: number | null;
  confidence: number | null;
  confidence_calibrated?: boolean;
  detection_method?: string | null;
  isHttps: boolean;
  explanation?: string | null;
  features?: UrlFeatures | null;
  xai_reasons?: string[];
  isSaved: boolean;
  received_at: string;
  received_at_iso?: string;
  scanned_at?: string | null;
}

export interface IncomingLinksResponseData {
  total: number;
  pending_count: number;
  items: IncomingLinkItem[];
}

export interface NotificationItem {
  id: number;
  user_id: number | null;
  title: string;
  message: string;
  type: 'ALERT' | 'INFO' | 'TIP' | string;
  is_unread: number;
  created_at?: string;
  formatted_time: string | null;
}

export interface NotificationsData {
  total: number;
  notifications: NotificationItem[];
}

export interface MyReportsData {
  total: number;
  reports: SecurityReportItem[];
}

export interface SecurityTip {
  id: number;
  title: string;
  description: string;
  icon_name: string;
  overview: string | null;
  indicators: string | null;
  best_practices: string | null;
}

export interface LearningArticle {
  id: number;
  title: string;
  category: string;
  summary: string;
  content: string;
  formatted_date: string | null;
}

export interface LearningResponseData {
  total: number;
  categories: string[];
  articles: LearningArticle[];
}

export interface FaqItem {
  id: number;
  question: string;
  answer: string;
  order_num: number;
}

export interface EngineStatusItem {
  configured: boolean;
  engine: string;
}

export interface IntelStatusData {
  engines: Record<string, EngineStatusItem>;
}
