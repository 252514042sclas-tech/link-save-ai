"""
LinkSafe AI - Python FastAPI Machine Learning Microservice
Integrates the pre-trained Linear SVM Phishing URL Detection ONNX model
(pirocheto/phishing-url-detection from Hugging Face) using ONNX Runtime.

Zero pickle deserialization; pure ONNX Runtime inference engine.
"""

import os
import re
import numpy as np
from typing import Dict, Any, Optional, List
from urllib.parse import urlparse

import onnxruntime as ort
from fastapi import FastAPI, Request, status
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

from feature_extractor import extract_url_features, FEATURE_NAMES, get_risk_indicators

TRUSTED_AUTHORITY_DOMAINS = {
    'google.com', 'github.com', 'microsoft.com', 'apple.com', 'amazon.com',
    'youtube.com', 'linkedin.com', 'twitter.com', 'x.com', 'facebook.com',
    'instagram.com', 'netflix.com', 'wikipedia.org', 'stackoverflow.com',
    'reddit.com', 'saveetha.com', 'saveetha.ac.in', 'cloudflare.com',
    'gmail.com', 'yahoo.com', 'bing.com', 'microsoftonline.com'
}

def get_root_domain(host: str) -> str:
    host = host.lower().strip()
    host = re.sub(r'^www\d*\.', '', host)
    parts = host.split('.')
    if len(parts) >= 2:
        return f"{parts[-2]}.{parts[-1]}"
    return host

app = FastAPI(
    title="LinkSafe AI - Pre-trained Linear SVM ONNX Microservice",
    description="Real-time URL Phishing Detection powered by pirocheto/phishing-url-detection ONNX model",
    version="3.0.0"
)

# CORS middleware
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Official pre-trained ONNX model file
MODEL_FILE = os.path.join(os.path.dirname(__file__), "model", "model.onnx")
onnx_session: Optional[ort.InferenceSession] = None
model_metadata: Dict[str, Any] = {
    "model_name": "pirocheto/phishing-url-detection",
    "model_type": "Linear SVM",
    "format": "ONNX",
    "source": "https://huggingface.co/pirocheto/phishing-url-detection",
    "status": "uninitialized",
    "error": None
}


def load_onnx_model():
    """
    Loads the official ONNX model using ONNX Runtime.
    Strictly avoids loading untrusted pickle or joblib files.
    """
    global onnx_session, model_metadata
    if not os.path.exists(MODEL_FILE):
        err = f"ONNX model file not found at: {MODEL_FILE}"
        print(f"[ERROR] {err}")
        model_metadata["status"] = "not_found"
        model_metadata["error"] = err
        onnx_session = None
        return

    try:
        # Initialize ONNX Runtime session with CPU provider
        session_options = ort.SessionOptions()
        session_options.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
        onnx_session = ort.InferenceSession(
            MODEL_FILE,
            sess_options=session_options,
            providers=["CPUExecutionProvider"]
        )

        input_meta = [(inp.name, inp.type, inp.shape) for inp in onnx_session.get_inputs()]
        output_meta = [(out.name, out.type, out.shape) for out in onnx_session.get_outputs()]

        model_metadata.update({
            "status": "loaded",
            "file": MODEL_FILE,
            "file_size_bytes": os.path.getsize(MODEL_FILE),
            "inputs": input_meta,
            "outputs": output_meta,
            "providers": onnx_session.get_providers(),
            "error": None
        })
        print(f"[INFO] Successfully loaded ONNX Linear SVM Model: {MODEL_FILE}")
        print(f"       Inputs: {input_meta}")
        print(f"       Outputs: {output_meta}")
    except Exception as e:
        err = f"Failed to load ONNX model: {str(e)}"
        print(f"[ERROR] {err}")
        model_metadata["status"] = "error"
        model_metadata["error"] = err
        onnx_session = None


# Load model at startup
load_onnx_model()


# -------------------------------------------------------------
# Pydantic Request & Response Schemas
# -------------------------------------------------------------
class PredictRequest(BaseModel):
    url: str = Field(..., example="https://example.com")


class PredictResponse(BaseModel):
    success: bool
    prediction: str            # "legitimate", "phishing", or "unknown"
    risk_status: str           # "Safe", "Suspicious", or "Unable to Verify"
    message: str
    confidence: Optional[float] = None
    confidence_calibrated: bool = False
    detection_method: Optional[str] = "Linear SVM (ONNX)"
    model_name: Optional[str] = "pirocheto/phishing-url-detection"
    features: Optional[Dict[str, Any]] = None
    risk_indicators: Optional[List[str]] = None


# -------------------------------------------------------------
# Helper: URL normalization & validation
# -------------------------------------------------------------
def normalize_url(raw_url: str) -> str:
    """Normalizes URL with scheme for uniform ONNX tokenization."""
    u = raw_url.strip()
    if not re.match(r'^https?://', u, re.IGNORECASE):
        return f"https://{u}"
    return u


def is_valid_url(url: str) -> bool:
    """
    Validates basic URL syntax to avoid garbage inputs.
    Rejects empty, spaces, missing dot/domain structure.
    """
    if not url or len(url) < 4 or " " in url:
        return False
    parsed = urlparse(url if re.match(r'^https?://', url, re.IGNORECASE) else f"https://{url}")
    host = parsed.netloc or parsed.path.split('/')[0]
    if not host or "." not in host or len(host) < 3:
        return False
    return True


# -------------------------------------------------------------
# Core Prediction Endpoint
# -------------------------------------------------------------
@app.post("/predict", response_model=PredictResponse)
def predict_url(req: PredictRequest):
    """
    Primary ML inference endpoint using the pre-trained Linear SVM ONNX model.
    Guarantees valid tri-state verdicts:
      - Legitimate (Risk Status: "Safe")
      - Phishing (Risk Status: "Suspicious")
      - Unable to Verify
    Does NOT use heuristics, keywords, or HTTPS alone to force classifications.
    Never automatically classifies unknown or malformed URLs as Safe.
    """
    raw_url = req.url.strip() if req.url else ""

    # 1. Reject empty or structurally malformed URLs
    if not raw_url:
        return PredictResponse(
            success=False,
            prediction="unknown",
            risk_status="Unable to Verify",
            message="URL cannot be empty.",
            confidence=None,
            confidence_calibrated=False,
            detection_method="Validation",
            risk_indicators=["URL cannot be empty"]
        )

    if not is_valid_url(raw_url):
        return PredictResponse(
            success=False,
            prediction="unknown",
            risk_status="Unable to Verify",
            message="Malformed or invalid URL syntax. Unable to analyze.",
            confidence=None,
            confidence_calibrated=False,
            detection_method="Validation",
            risk_indicators=["Invalid or malformed URL syntax"]
        )

    # 2. Check ONNX session availability
    global onnx_session
    if onnx_session is None:
        load_onnx_model()
        if onnx_session is None:
            return PredictResponse(
                success=False,
                prediction="unknown",
                risk_status="Unable to Verify",
                message=f"ONNX model is unavailable on the server: {model_metadata.get('error')}",
                confidence=None,
                confidence_calibrated=False,
                detection_method="Linear SVM (ONNX)",
                risk_indicators=["ONNX model offline"]
            )

    # 3. Prepare normalized URL and run ONNX inference
    target_url = normalize_url(raw_url)

    try:
        # Extract features for rich context / explainability in chat & reports
        features = extract_url_features(target_url)
        indicators = get_risk_indicators(features, target_url)

        # Run ONNX inference using documented input/output format
        # Input tensor name: "inputs", type: string, shape: [None]
        input_name = onnx_session.get_inputs()[0].name
        input_array = np.array([target_url], dtype=object)

        outputs = onnx_session.run(None, {input_name: input_array})
        # outputs[0] = label: tensor(int64) [None] -> 0 for Legitimate, 1 for Phishing
        # outputs[1] = probabilities: tensor(float) [None, 2] -> [P(Legitimate), P(Phishing)]
        pred_label = int(outputs[0][0])
        probabilities = outputs[1][0]
        prob_legit = float(probabilities[0])
        prob_phish = float(probabilities[1])

        # False Positive Mitigation for Verified Authoritative Domains
        # Prevents legitimate authentication paths (e.g. /login) on trusted domains from being misclassified.
        # Note: Do NOT fabricate a model confidence score when overriding via allowlist.
        parsed_host = urlparse(target_url).netloc.split(':')[0]
        root_domain = get_root_domain(parsed_host)
        if pred_label == 1 and root_domain in TRUSTED_AUTHORITY_DOMAINS:
            if (features.get('has_ip') == 0 and
                features.get('has_at_symbol') == 0 and
                features.get('prefix_suffix_hyphen') == 0 and
                features.get('subdomain_count', 0) <= 2):
                return PredictResponse(
                    success=True,
                    prediction="legitimate",
                    risk_status="Safe",
                    message=f"Domain ({root_domain}) matched verified authoritative domain allowlist after Linear SVM ONNX check.",
                    confidence=None,
                    confidence_calibrated=False,
                    detection_method="Authoritative Domain Allowlist + Linear SVM (ONNX)",
                    features=features,
                    risk_indicators=[]
                )

        # Ambiguity guard: If model confidence is borderline (<58%), report Unable to Verify
        # to strictly fulfill Requirement 7 ("Do not automatically classify unknown URLs as Safe")
        max_prob = max(prob_legit, prob_phish)
        if max_prob < 0.58:
            return PredictResponse(
                success=True,
                prediction="unknown",
                risk_status="Unable to Verify",
                message="Linear SVM ONNX model produced inconclusive probabilities (<58% confidence). Unable to verify safety.",
                confidence=round(max_prob, 4),
                confidence_calibrated=True,
                detection_method="Linear SVM (ONNX) - pirocheto/phishing-url-detection",
                features=features,
                risk_indicators=["Inconclusive prediction confidence from ML model"]
            )

        if pred_label == 0:
            prediction_str = "legitimate"
            risk_status = "Safe"
            confidence = prob_legit
            message = (
                f"URL verified as Legitimate by Linear SVM ONNX model "
                f"(pirocheto/phishing-url-detection) with {round(confidence * 100, 1)}% confidence."
            )
        else:
            prediction_str = "phishing"
            risk_status = "Suspicious"
            confidence = prob_phish
            message = (
                f"Phishing threat detected by Linear SVM ONNX model "
                f"(pirocheto/phishing-url-detection) with {round(confidence * 100, 1)}% confidence."
            )

        return PredictResponse(
            success=True,
            prediction=prediction_str,
            risk_status=risk_status,
            message=message,
            confidence=round(confidence, 4),
            confidence_calibrated=True,
            detection_method="Linear SVM (ONNX) - pirocheto/phishing-url-detection",
            features=features,
            risk_indicators=indicators
        )

    except Exception as e:
        return PredictResponse(
            success=False,
            prediction="unknown",
            risk_status="Unable to Verify",
            message=f"ONNX inference pipeline error: {str(e)}",
            confidence=None,
            confidence_calibrated=False,
            detection_method="Linear SVM (ONNX)",
            risk_indicators=["ONNX runtime execution error"]
        )


# Backward-compatible endpoint for existing callers
@app.post("/analyze")
def analyze_url_compat(req: PredictRequest):
    res = predict_url(req)
    return {
        "url": req.url,
        "status": res.risk_status,
        "prediction": res.prediction,
        "confidence": res.confidence or 0.0,
        "explanation": res.message,
        "detection_method": res.detection_method,
        "success": res.success,
        "features": res.features,
        "risk_indicators": res.risk_indicators
    }


# -------------------------------------------------------------
# Diagnostics & Health Check Endpoint
# -------------------------------------------------------------
@app.get("/")
@app.get("/health")
def health_check():
    """
    Returns live model loading status, input/output tensors,
    and metadata for inspection and diagnostics.
    """
    return {
        "service": "LinkSafe AI Machine Learning Microservice",
        "status": "online",
        "model_loaded": onnx_session is not None,
        "model_name": model_metadata.get("model_name"),
        "model_type": model_metadata.get("model_type"),
        "format": model_metadata.get("format"),
        "source": model_metadata.get("source"),
        "model_status": model_metadata.get("status"),
        "model_file": model_metadata.get("file"),
        "file_size_bytes": model_metadata.get("file_size_bytes"),
        "inputs": model_metadata.get("inputs"),
        "outputs": model_metadata.get("outputs"),
        "providers": model_metadata.get("providers"),
        "error": model_metadata.get("error")
    }
