import React, { lazy, Suspense } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { AppLayout } from '../layouts/AppLayout';
import { useAuth } from '../store/AuthContext';
import { LoadingSkeleton } from '../components/ui';

const LoginPage = lazy(() => import('../pages/LoginPage').then((m) => ({ default: m.LoginPage })));
const RegisterPage = lazy(() => import('../pages/RegisterPage').then((m) => ({ default: m.RegisterPage })));
const ForgotPasswordPage = lazy(() =>
  import('../pages/ForgotPasswordPage').then((m) => ({ default: m.ForgotPasswordPage }))
);
const VerifyOtpPage = lazy(() =>
  import('../pages/VerifyOtpPage').then((m) => ({ default: m.VerifyOtpPage }))
);
const ResetPasswordPage = lazy(() =>
  import('../pages/ResetPasswordPage').then((m) => ({ default: m.ResetPasswordPage }))
);
const DashboardPage = lazy(() => import('../pages/DashboardPage').then((m) => ({ default: m.DashboardPage })));
const IncomingLinksPage = lazy(() => import('../pages/IncomingLinksPage').then((m) => ({ default: m.IncomingLinksPage })));
const ScannerPage = lazy(() => import('../pages/ScannerPage').then((m) => ({ default: m.ScannerPage })));
const ScanDetailsPage = lazy(() => import('../pages/ScanDetailsPage').then((m) => ({ default: m.ScanDetailsPage })));
const HistoryPage = lazy(() => import('../pages/HistoryPage').then((m) => ({ default: m.HistoryPage })));
const AlertsPage = lazy(() => import('../pages/AlertsPage').then((m) => ({ default: m.AlertsPage })));
const RadarPage = lazy(() => import('../pages/RadarPage').then((m) => ({ default: m.RadarPage })));
const SavedLinksPage = lazy(() => import('../pages/SavedLinksPage').then((m) => ({ default: m.SavedLinksPage })));
const ReportsPage = lazy(() => import('../pages/ReportsPage').then((m) => ({ default: m.ReportsPage })));
const TipsPage = lazy(() => import('../pages/TipsPage').then((m) => ({ default: m.TipsPage })));
const LearningPage = lazy(() => import('../pages/LearningPage').then((m) => ({ default: m.LearningPage })));
const FaqsPage = lazy(() => import('../pages/FaqsPage').then((m) => ({ default: m.FaqsPage })));
const WeeklyReportPage = lazy(() => import('../pages/WeeklyReportPage').then((m) => ({ default: m.WeeklyReportPage })));
const SettingsPage = lazy(() => import('../pages/SettingsPage').then((m) => ({ default: m.SettingsPage })));

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, isBootstrapping } = useAuth();
  if (isBootstrapping) {
    return (
      <div className="min-h-screen p-8 cyber-bg-light dark:cyber-bg-dark">
        <LoadingSkeleton rows={4} />
      </div>
    );
  }
  return isAuthenticated ? <>{children}</> : <Navigate to="/login" replace />;
}

function GuestOnlyRoute({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, isBootstrapping } = useAuth();
  if (isBootstrapping) return null;
  return isAuthenticated ? <Navigate to="/dashboard" replace /> : <>{children}</>;
}

export function AppRoutes() {
  return (
    <Suspense
      fallback={
        <div className="p-6">
          <LoadingSkeleton rows={4} />
        </div>
      }
    >
      <Routes>
        <Route path="/login" element={<GuestOnlyRoute><LoginPage /></GuestOnlyRoute>} />
        <Route path="/register" element={<GuestOnlyRoute><RegisterPage /></GuestOnlyRoute>} />
        <Route path="/forgot-password" element={<GuestOnlyRoute><ForgotPasswordPage /></GuestOnlyRoute>} />
        <Route path="/verify-otp" element={<GuestOnlyRoute><VerifyOtpPage /></GuestOnlyRoute>} />
        <Route path="/reset-password" element={<GuestOnlyRoute><ResetPasswordPage /></GuestOnlyRoute>} />

        <Route
          path="/"
          element={
            <ProtectedRoute>
              <AppLayout />
            </ProtectedRoute>
          }
        >
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard" element={<DashboardPage />} />
          <Route path="incoming" element={<IncomingLinksPage />} />
          <Route path="scanner" element={<ScannerPage />} />
          <Route path="scans/:id" element={<ScanDetailsPage />} />
          <Route path="history" element={<HistoryPage />} />
          <Route path="alerts" element={<AlertsPage />} />
          <Route path="radar" element={<RadarPage />} />
          <Route path="saved" element={<SavedLinksPage />} />
          <Route path="reports" element={<ReportsPage />} />
          <Route path="tips" element={<TipsPage />} />
          <Route path="learning" element={<LearningPage />} />
          <Route path="faqs" element={<FaqsPage />} />
          <Route path="weekly-report" element={<WeeklyReportPage />} />
          <Route path="settings" element={<SettingsPage />} />
        </Route>

        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
    </Suspense>
  );
}
