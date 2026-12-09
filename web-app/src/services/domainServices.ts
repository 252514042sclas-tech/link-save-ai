import { apiClient } from './apiClient';
import type {
  ApiResponse,
  DashboardData,
  FaqItem,
  IncomingLinkItem,
  IncomingLinksResponseData,
  IntelStatusData,
  LearningArticle,
  LearningResponseData,
  MessageScanResponse,
  MyReportsData,
  NotificationsData,
  ProfileData,
  ScanRecord,
  SecurityReportItem,
  SecurityTip,
  User,
  UserSettings,
} from '../types';

export const dashboardService = {
  async getDashboard(): Promise<DashboardData> {
    const res = await apiClient.get<ApiResponse<DashboardData>>('/api/dashboard');
    return res.data.data;
  },
};

export const scanService = {
  async scanUrl(url: string, source = 'Web Scanner'): Promise<ScanRecord> {
    const res = await apiClient.post<ApiResponse<ScanRecord>>('/api/scans', { url, source }, { timeout: 30000 });
    return res.data.data;
  },

  async scanMessage(message: string, saveUrlScans = true): Promise<MessageScanResponse> {
    const res = await apiClient.post<ApiResponse<MessageScanResponse>>(
      '/api/scans/message',
      {
        message,
        save_url_scans: saveUrlScans,
      },
      { timeout: 45000 }
    );
    return res.data.data;
  },

  async getScans(filter?: string, search?: string, limit = 200): Promise<ScanRecord[]> {
    const params: Record<string, string | number> = { limit };
    if (filter && filter !== 'All') params.filter = filter;
    if (search && search.trim()) params.search = search.trim();
    const res = await apiClient.get<ApiResponse<ScanRecord[]>>('/api/scans', { params });
    return res.data.data;
  },

  async getScanById(id: string): Promise<ScanRecord> {
    const res = await apiClient.get<ApiResponse<ScanRecord>>(`/api/scans/${id}`);
    return res.data.data;
  },

  async deleteScan(id: string): Promise<void> {
    await apiClient.delete(`/api/scans/${id}`);
  },

  async clearHistory(): Promise<void> {
    await apiClient.delete('/api/scans');
  },
};

export const savedService = {
  async getSavedLinks(): Promise<ScanRecord[]> {
    const res = await apiClient.get<ApiResponse<ScanRecord[]>>('/api/saved');
    return res.data.data;
  },

  async toggleSave(scanId: number, customTitle?: string, category = 'General'): Promise<{ scan_id: string; isSaved: boolean }> {
    const res = await apiClient.post<ApiResponse<{ scan_id: string; isSaved: boolean }>>('/api/saved', {
      scan_id: scanId,
      custom_title: customTitle,
      category,
    });
    return res.data.data;
  },

  async removeSaved(id: string | number): Promise<void> {
    await apiClient.delete(`/api/saved/${id}`);
  },
};

export const notificationsService = {
  async getNotifications(): Promise<NotificationsData> {
    const res = await apiClient.get<ApiResponse<NotificationsData>>('/api/notifications');
    return res.data.data;
  },

  async markAsRead(id: number): Promise<void> {
    await apiClient.put(`/api/notifications/${id}/read`);
  },

  async markAllAsRead(): Promise<void> {
    await apiClient.put('/api/notifications/read-all');
  },

  async clearAll(): Promise<void> {
    await apiClient.delete('/api/notifications');
  },
};

export const incomingLinksService = {
  async getAll(status = 'All', search = '', limit = 150): Promise<IncomingLinksResponseData> {
    const params: Record<string, string | number> = { limit };
    if (status && status !== 'All') params.status = status;
    if (search && search.trim()) params.search = search.trim();
    const res = await apiClient.get<ApiResponse<IncomingLinksResponseData>>('/api/incoming-links', { params });
    return res.data.data;
  },

  async create(url: string, source_app: string, package_name?: string): Promise<{ duplicate: boolean; item: IncomingLinkItem }> {
    const res = await apiClient.post<ApiResponse<{ duplicate: boolean; item: IncomingLinkItem }>>('/api/incoming-links', {
      url,
      source_app,
      package_name,
    });
    return res.data.data;
  },

  async scan(id: number): Promise<{ item: IncomingLinkItem; scan: ScanRecord }> {
    const res = await apiClient.post<ApiResponse<{ item: IncomingLinkItem; scan: ScanRecord }>>(`/api/incoming-links/${id}/scan`);
    return res.data.data;
  },

  async toggleSave(id: number, custom_title?: string, category = 'Incoming Link'): Promise<{ id: number; scan_id: number; isSaved: boolean; item: IncomingLinkItem | null }> {
    const res = await apiClient.post<ApiResponse<{ id: number; scan_id: number; isSaved: boolean; item: IncomingLinkItem | null }>>(
      `/api/incoming-links/${id}/save`,
      { custom_title, category }
    );
    return res.data.data;
  },

  async deleteItem(id: number): Promise<void> {
    await apiClient.delete(`/api/incoming-links/${id}`);
  },

  async clearAll(): Promise<void> {
    await apiClient.delete('/api/incoming-links');
  },
};

export const reportsService = {
  async getMyReports(): Promise<SecurityReportItem[]> {
    const res = await apiClient.get<ApiResponse<MyReportsData>>('/api/reports');
    return res.data.data.reports;
  },

  async submitReport(payload: {
    url: string;
    report_type: string;
    description: string;
    scan_id?: number | null;
  }): Promise<{ report_id: number; status: string }> {
    const res = await apiClient.post<ApiResponse<{ report_id: number; status: string }>>('/api/reports', payload);
    return res.data.data;
  },
};

export const profileService = {
  async getProfile(): Promise<ProfileData> {
    const res = await apiClient.get<ApiResponse<ProfileData>>('/api/profile');
    return res.data.data;
  },

  async updateProfile(name: string, email: string): Promise<User> {
    const res = await apiClient.put<ApiResponse<User>>('/api/profile', { name, email });
    return res.data.data;
  },

  async getSettings(): Promise<UserSettings> {
    const res = await apiClient.get<ApiResponse<UserSettings>>('/api/settings');
    return res.data.data;
  },

  async updateSettings(payload: Partial<UserSettings>): Promise<UserSettings> {
    const res = await apiClient.put<ApiResponse<UserSettings>>('/api/settings', payload);
    return res.data.data;
  },
};

export const knowledgeService = {
  async getTips(): Promise<SecurityTip[]> {
    const res = await apiClient.get<ApiResponse<{ total: number; tips: SecurityTip[] }>>('/api/tips');
    return res.data.data.tips;
  },

  async getTipById(id: number): Promise<SecurityTip> {
    const res = await apiClient.get<ApiResponse<SecurityTip>>(`/api/tips/${id}`);
    return res.data.data;
  },

  async getLearningArticles(category?: string): Promise<LearningResponseData> {
    const res = await apiClient.get<ApiResponse<LearningResponseData>>('/api/learning', {
      params: category && category !== 'All' ? { category } : undefined,
    });
    return res.data.data;
  },

  async getArticleById(id: number): Promise<LearningArticle> {
    const res = await apiClient.get<ApiResponse<LearningArticle>>(`/api/learning/${id}`);
    return res.data.data;
  },

  async getFaqs(): Promise<FaqItem[]> {
    const res = await apiClient.get<ApiResponse<{ total: number; faqs: FaqItem[] }>>('/api/faqs');
    return res.data.data.faqs;
  },

  async getIntelStatus(): Promise<IntelStatusData> {
    const res = await apiClient.get<ApiResponse<IntelStatusData>>('/api/intel/status');
    return res.data.data;
  },
};
