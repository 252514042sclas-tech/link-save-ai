import { useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, RefreshCw } from 'lucide-react';
import { CyberButton, LoadingSkeleton, PageHeader } from '../components/ui';
import { ScanResultView } from '../components/ScanResultView';
import { savedService, scanService } from '../services/domainServices';
import { extractApiError } from '../services/apiClient';
import { useToast } from '../store/ToastContext';
import type { ScanRecord } from '../types';

export function ScanDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const location = useLocation();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const stateScan = (location.state as { scan?: ScanRecord } | null)?.scan ?? null;
  const [scan, setScan] = useState<ScanRecord | null>(stateScan);
  const [loading, setLoading] = useState(!stateScan);
  const [saving, setSaving] = useState(false);
  const [rescanning, setRescanning] = useState(false);

  useEffect(() => {
    if (!id) return;
    let active = true;
    async function loadScan() {
      try {
        const fresh = await scanService.getScanById(id!);
        if (active) setScan(fresh);
      } catch (err) {
        if (active && !stateScan) {
          showToast(extractApiError(err, 'Could not load scan details.'), 'error');
        }
      } finally {
        if (active) setLoading(false);
      }
    }
    loadScan();
    return () => {
      active = false;
    };
  }, [id]);

  const handleToggleSave = async (target: ScanRecord) => {
    const scanIdNum = Number(target.id);
    if (!scanIdNum) return;
    setSaving(true);
    try {
      const res = await savedService.toggleSave(scanIdNum, target.domain, 'General');
      setScan((prev) => (prev ? { ...prev, isSaved: res.isSaved } : prev));
      showToast(res.isSaved ? 'Saved link bookmarked.' : 'Bookmark removed.', 'success');
    } catch (err) {
      showToast(extractApiError(err, 'Failed to toggle bookmark.'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleRescan = async () => {
    if (!scan) return;
    setRescanning(true);
    try {
      const refreshed = await scanService.scanUrl(scan.url, scan.source || 'Re-Scan');
      setScan(refreshed);
      showToast(`Re-scan complete: ${refreshed.status}`, refreshed.status === 'Safe' ? 'success' : 'info');
    } catch (err) {
      showToast(extractApiError(err, 'Unable to re-scan URL.'), 'error');
    } finally {
      setRescanning(false);
    }
  };

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Forensic Inspection"
        title="Scan Forensic Report"
        actions={
          <>
            <CyberButton variant="secondary" size="sm" onClick={() => navigate(-1)}>
              <ArrowLeft className="h-4 w-4" />
              Back
            </CyberButton>
            {scan && (
              <CyberButton size="sm" loading={rescanning} onClick={handleRescan}>
                <RefreshCw className="h-3.5 w-3.5" />
                Re-Scan URL
              </CyberButton>
            )}
          </>
        }
      />

      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : scan ? (
        <ScanResultView
          scan={scan}
          saving={saving}
          onToggleSave={handleToggleSave}
          onReport={(s) => navigate(`/reports?url=${encodeURIComponent(s.url)}&scanId=${s.id}`)}
        />
      ) : (
        <p className="text-sm text-slate-500">Scan record not found.</p>
      )}
    </div>
  );
}
