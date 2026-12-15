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

  async forgotPassword(
    email: string
  ): Promise<{
    email: string;
    status: string;
    resend_cooldown_seconds?: number;
    otp_expires_in_minutes?: number;
    message?: string;
  }> {
    const res = await apiClient.post<
      ApiResponse<{
        email: string;
        status: string;
        resend_cooldown_seconds?: number;
        otp_expires_in_minutes?: number;
        message?: string;
      }>
    >('/api/auth/forgot-password', { email });
    return res.data.data;
  },

  async verifyOtp(
    email: string,
    otp: string
  ): Promise<{
    email: string;
    verified: boolean;
    reset_grant: string;
    grant_expires_in_minutes?: number;
    message?: string;
  }> {
    const res = await apiClient.post<
      ApiResponse<{
        email: string;
        verified: boolean;
        reset_grant: string;
        grant_expires_in_minutes?: number;
        message?: string;
      }>
    >('/api/auth/verify-otp', { email, otp });
    return res.data.data;
  },

  async resetPassword(
    email: string,
    resetGrant: string,
    newPassword: string
  ): Promise<{ email: string; updated: boolean; message?: string }> {
    const res = await apiClient.post<ApiResponse<{ email: string; updated: boolean; message?: string }>>(
      '/api/auth/reset-password',
      { email, reset_grant: resetGrant, new_password: newPassword }
    );
    return res.data.data;
  },
};
