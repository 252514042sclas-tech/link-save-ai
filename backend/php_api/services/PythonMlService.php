<?php
/**
 * Python AI / Machine Learning Microservice Connector
 * LinkSafe AI Backend
 * 
 * Communicates with the FastAPI Linear SVM ONNX service running on port 8000.
 */

class PythonMlService {
    private string $endpoint;
    private float $timeout;
    private bool $enabled;

    public function __construct(?array $config = null) {
        if ($config === null) {
            $configFile = __DIR__ . '/../config/threat_intel.php';
            $allConfig = file_exists($configFile) ? require $configFile : [];
            $config = $allConfig['python_ml'] ?? [];
        }
        $this->endpoint = $config['endpoint'] ?? 'http://127.0.0.1:8000/predict';
        $this->timeout  = (float)($config['timeout'] ?? 3.0);
        $this->enabled  = (bool)($config['enabled'] ?? true);
    }

    public function isAvailable(): bool {
        return $this->enabled && !empty($this->endpoint);
    }

    /**
     * Sends URL to Python FastAPI Linear SVM ONNX service for classification.
     * Returns structured result array or null if service is unreachable.
     */
    public function predict(string $url): ?array {
        if (!$this->isAvailable()) {
            return null;
        }

        $ch = curl_init($this->endpoint);
        if ($ch === false) {
            return null;
        }

        $payload = json_encode(['url' => $url]);

        curl_setopt_array($ch, [
            CURLOPT_POST              => true,
            CURLOPT_POSTFIELDS        => $payload,
            CURLOPT_RETURNTRANSFER    => true,
            CURLOPT_FOLLOWLOCATION    => false,
            CURLOPT_HTTPHEADER        => [
                'Content-Type: application/json',
                'Accept: application/json'
            ],
            CURLOPT_TIMEOUT_MS        => (int)($this->timeout * 1000),
            CURLOPT_CONNECTTIMEOUT_MS => 1000
        ]);

        $response = curl_exec($ch);
        $httpCode = curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);

        if ($httpCode === 200 && !empty($response)) {
            $data = json_decode($response, true);
            if (is_array($data)) {
                $riskStatus = $data['risk_status'] ?? $data['status'] ?? 'Unable to Verify';
                $prediction = $data['prediction'] ?? (
                    $riskStatus === 'Malicious' ? 'malicious' : (
                        $riskStatus === 'Suspicious' ? 'phishing' : ($riskStatus === 'Safe' ? 'legitimate' : 'unknown')
                    )
                );
                $confidenceCalibrated = !empty($data['confidence_calibrated']);
                $confidence = (isset($data['confidence']) && is_numeric($data['confidence']) && (float)$data['confidence'] > 0)
                    ? (float)$data['confidence']
                    : null;

                $isMalicious = ($riskStatus === 'Malicious' || $prediction === 'malicious');
                $isSuspicious = ($riskStatus === 'Suspicious' || $prediction === 'phishing');
                $isSafe = ($riskStatus === 'Safe' || $prediction === 'legitimate');

                $riskScore = null;
                if ($confidence !== null) {
                    if ($isMalicious || $isSuspicious) {
                        $riskScore = round($confidence, 2);
                    } elseif ($isSafe) {
                        $riskScore = round(1.0 - $confidence, 2);
                    }
                }

                $explanation = $data['message'] ?? $data['explanation'] ?? (
                    ($isMalicious || $isSuspicious)
                        ? "Flagged by Linear SVM ONNX model."
                        : ($isSafe ? "Available evidence indicates low risk via Linear SVM ONNX model." : "Safety verification inconclusive.")
                );

                return [
                    'flagged'               => ($isMalicious || $isSuspicious),
                    'status'                => $riskStatus,
                    'prediction'            => $prediction,
                    'confidence'            => $confidence,
                    'confidence_calibrated' => $confidenceCalibrated,
                    'risk_score'            => $riskScore,
                    'detection_method'      => $data['detection_method'] ?? 'Linear SVM (ONNX)',
                    'model_name'            => $data['model_name'] ?? 'pirocheto/phishing-url-detection',
                    'explanation'           => $explanation,
                    'features'              => $data['features'] ?? null,
                    'risk_indicators'       => $data['risk_indicators'] ?? null,
                    'xai_reasons'           => $data['xai_reasons'] ?? ($data['risk_indicators'] ?? null)
                ];
            }
        }

        return null;
    }
}
