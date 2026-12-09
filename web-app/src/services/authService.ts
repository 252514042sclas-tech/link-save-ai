import { apiClient } from './apiClient';
import type { ApiResponse, AuthResponseData, User } from '../types';

export const authService = {
  async login(email: string, password: string): Promise<AuthResponseData> {
    const res = await apiClient.post<ApiResponse<AuthResponseData>>('/api/auth/login', { email, password });
    return res.data.data;
  },

  async register(name: string, email: string, password: string): Promise<AuthResponseData> {
    const res = await apiClient.post<ApiResponse<AuthResponseData>>('/api/auth/register', { name, email, password });
    return res.data.data;
  },

  async logout(): Promise<void> {
    await apiClient.post('/api/auth/logout');
  },

  async getMe(): Promise<User> {
    const res = await apiClient.get<ApiResponse<User>>('/api/auth/me');
    return res.data.data;
  },

  async forgotPassword(email: string): Promise<{ email: string; status: string; message?: string }> {
    const res = await apiClient.post<ApiResponse<{ email: string; status: string; message?: string }>>(
      '/api/auth/forgot-password',
      { email }
    );
    return res.data.data;
  },

  async resetPassword(token: string, newPassword: string): Promise<{ email: string; updated: boolean }> {
    const res = await apiClient.post<ApiResponse<{ email: string; updated: boolean }>>(
      '/api/auth/reset-password',
      { token, new_password: newPassword }
    );
    return res.data.data;
  },
};
