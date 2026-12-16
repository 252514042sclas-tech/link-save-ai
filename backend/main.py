"""
LinkSafe AI - Python FastAPI Machine Learning Microservice
Preserves the pre-trained Linear SVM Phishing URL Detection ONNX model
(pirocheto/phishing-url-detection) using ONNX Runtime while adding:
  - Universal URL validation & offline .onion / protocol handling
  - Unusual URL Detection & multi-indicator false-positive protection
  - Explainable AI (XAI) reasons strictly backed by extracted features & model output
"""

import os
import re
import numpy as np
from typing import Dict, Any, Optional, List
from urllib.parse import urlparse

import onnxruntime as ort
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

from feature_extractor import (
    extract_url_features,
    get_risk_indicators,
    inspect_protocol_and_darkweb,
)

TRUSTED_AUTHORITY_DOMAINS = {
    'google.com', 'github.com', 'microsoft.com', 'apple.com', 'amazon.com',
    'youtube.com', 'linkedin.com', 'twitter.com', 'x.com', 'facebook.com',
    'instagram.com', 'netflix.com', 'wikipedia.org', 'stackoverflow.com',
    'reddit.com', 'saveetha.com', 'saveetha.ac.in', 'cloudflare.com',
    'gmail.com', 'yahoo.com', 'bing.com', 'microsoftonline.com',
    'android.com', 'kotlinlang.org', 'python.org', 'paypal.com'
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
    description="Real-time URL Phishing Detection powered by pirocheto/phishing-url-detection ONNX model with Unusual URL Detection & XAI",
    version="3.1.0"
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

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
    """Loads the official ONNX model using ONNX Runtime and verifies tensor schema."""
    global onnx_session, model_metadata
    if not os.path.exists(MODEL_FILE):
        err = f"ONNX model file not found at: {MODEL_FILE}"
        print(f"[ERROR] {err}")
        model_metadata["status"] = "not_found"
        model_metadata["error"] = err
        onnx_session = None
        return

    try:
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


load_onnx_model()


class PredictRequest(BaseModel):
    url: str = Field(..., min_length=1, max_length=2048, example="https://example.com")


class PredictResponse(BaseModel):
    success: bool
    prediction: str            # "legitimate", "phishing", or "unknown"
    risk_status: str           # "Safe", "Suspicious", "Malicious", or "Unable to Verify"
    message: str
    confidence: Optional[float] = None
    confidence_calibrated: bool = False
    detection_method: Optional[str] = "Linear SVM (ONNX)"
    model_name: Optional[str] = "pirocheto/phishing-url-detection"
    features: Optional[Dict[str, Any]] = None
    risk_indicators: Optional[List[str]] = None
    xai_reasons: Optional[List[str]] = None


def normalize_url(raw_url: str) -> str:
    """Normalizes HTTP/HTTPS URL with scheme for uniform ONNX string inference."""
    u = raw_url.strip()
    if not re.match(r'^https?://', u, re.IGNORECASE):
        return f"https://{u}"
    return u


def is_valid_url(url: str) -> bool:
    """Validates basic host syntax without touching network resources."""
    if not url or len(url) < 4 or any(ch.isspace() for ch in url):
        return False
    parsed = urlparse(url if re.match(r'^https?://', url, re.IGNORECASE) else f"https://{url}")
    host = (parsed.netloc or parsed.path.split('/')[0]).split('@')[-1].split(':')[0]
    if not host or len(host) < 3:
        return False
    # Accept valid domains with dot, IPv6 bracketed hosts, or integer/hex IP hosts
    is_numeric_ip = bool(re.fullmatch(r'(?:0x[0-9a-f]+|\d{7,10})', host, re.IGNORECASE))
    if '.' not in host and not host.startswith('[') and not is_numeric_ip:
        return False
    return True


def _count_high_risk_signals(features: Dict[str, Any]) -> int:
    count = 0
    if features.get('lookalike_target'):
        count += 1
    if features.get('brand_in_subdomain') == 1:
        count += 1
    if features.get('has_ip') == 1:
        count += 1
    if features.get('has_at_symbol') == 1:
        count += 1
    if features.get('has_obfuscation') == 1:
        count += 1
    if features.get('tiny_url') == 1:
        count += 1
    if features.get('has_risky_tld'):
        count += 1
    if features.get('is_random_domain') == 1:
        count += 1
    if features.get('keyword_count', 0) >= 2:
        count += 1
    return count


@app.post("/predict", response_model=PredictResponse)
def predict_url(req: PredictRequest):
    """
    Primary ML inference endpoint using the pre-trained Linear SVM ONNX model
    (raw URL string input schema) combined with Unusual URL & XAI analysis.
    """
    raw_url = req.url.strip() if req.url else ""

    if not raw_url:
        msg = "URL cannot be empty."
        return PredictResponse(
            success=False,
            prediction="unknown",
            risk_status="Unable to Verify",
            message=msg,
            confidence=None,
            confidence_calibrated=False,
            detection_method="Validation",
            risk_indicators=[msg],
            xai_reasons=[msg]
        )

    # 1. Offline Protocol & Dark-Web (.onion) Inspection BEFORE any URL normalization/inference
    proto_info = inspect_protocol_and_darkweb(raw_url)
    if proto_info["is_onion"]:
        features = extract_url_features(raw_url)
        indicators = get_risk_indicators(features, raw_url)
        onion_notes = [
            f"Recognized .onion dark-web address ({proto_info['onion_version']})",
            "Offline format analysis only — dark-web networks were NOT accessed or crawled",
            "Unable to Fully Verify: external DNS/TLS reputation checks are unavailable for .onion services"
        ]
        all_indicators = onion_notes + indicators
        return PredictResponse(
            success=True,
            prediction="unknown",
            risk_status="Unable to Verify",
            message=(
                f"Unable to Fully Verify: Detected a .onion hidden-service address ({proto_info['onion_version']}). "
                "Offline structural inspection was performed only; dark-web networks are never accessed."
            ),
            confidence=None,
            confidence_calibrated=False,
            detection_method="Offline .onion Format Analyzer",
            model_name="Offline Format Inspection (No Network Access)",
            features=features,
            risk_indicators=all_indicators,
            xai_reasons=all_indicators
        )

    if proto_info["is_unsupported_protocol"]:
        scheme = proto_info["scheme"] or "unknown"
        reason = f"Unsupported protocol '{scheme}://': only HTTP and HTTPS URLs are supported for web verification."
        return PredictResponse(
            success=True,
            prediction="unknown",
            risk_status="Unable to Verify",
            message=f"Unable to Fully Verify: {reason}",
            confidence=None,
            confidence_calibrated=False,
            detection_method="Protocol Validation (Offline)",
            model_name="Offline Protocol Guard",
            features=None,
            risk_indicators=[reason],
            xai_reasons=[reason]
        )

    # 2. Structural Syntax Check
    if not is_valid_url(raw_url):
        msg = "Malformed or invalid URL syntax. Safety cannot be analyzed."
        return PredictResponse(
            success=False,
            prediction="unknown",
            risk_status="Unable to Verify",
            message=msg,
            confidence=None,
            confidence_calibrated=False,
            detection_method="Validation",
            risk_indicators=["Invalid or malformed URL syntax"],
            xai_reasons=["Invalid or malformed URL syntax"]
        )

    target_url = normalize_url(raw_url)
    features = extract_url_features(target_url)
    indicators = get_risk_indicators(features, target_url)

    # 3. SSRF & Private/Loopback IP Guard
    if features.get('is_private_ip'):
        msg = "Target points to a private, loopback, or internal IP address, blocked for SSRF protection."
        return PredictResponse(
            success=True,
            prediction="phishing",
            risk_status="Suspicious",
            message=msg,
            confidence=None,
            confidence_calibrated=False,
            detection_method="SSRF & Private Network Guard",
            features=features,
            risk_indicators=indicators,
            xai_reasons=indicators
        )

    # 4. Verify ONNX Session Availability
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
                features=features,
                risk_indicators=["ONNX model offline"] + indicators,
                xai_reasons=["ONNX model offline"] + indicators
            )

    try:
        # Preserve exact ONNX input schema: single 1D string tensor [None]
        input_name = onnx_session.get_inputs()[0].name
        input_array = np.array([target_url], dtype=object)

        outputs = onnx_session.run(None, {input_name: input_array})
        pred_label = int(outputs[0][0])
        probabilities = outputs[1][0]
        prob_legit = float(probabilities[0])
        prob_phish = float(probabilities[1])
        high_risk_count = _count_high_risk_signals(features)

        parsed_host = (urlparse(target_url).netloc or "").split('@')[-1].split(':')[0]
        root_domain = get_root_domain(parsed_host)

        # Authoritative domain allowlist mitigation (only when no deceptive signals exist)
        if pred_label == 1 and root_domain in TRUSTED_AUTHORITY_DOMAINS:
            if (
                features.get('has_ip') == 0
                and features.get('has_at_symbol') == 0
                and features.get('has_obfuscation') == 0
                and features.get('lookalike_target') is None
                and features.get('brand_in_subdomain') == 0
                and features.get('prefix_suffix_hyphen') == 0
                and features.get('subdomain_count', 0) <= 2
            ):
                xai = [f"Root domain ({root_domain}) matched verified authoritative domain allowlist with no deceptive structure."]
                return PredictResponse(
                    success=True,
                    prediction="legitimate",
                    risk_status="Safe",
                    message=f"Available evidence and authoritative domain verification for {root_domain} indicate low risk.",
                    confidence=None,
                    confidence_calibrated=False,
                    detection_method="Authoritative Domain Allowlist + Linear SVM (ONNX)",
                    features=features,
                    risk_indicators=indicators,
                    xai_reasons=xai + indicators
                )

        max_prob = max(prob_legit, prob_phish)

        # False-positive guard 1: Borderline ONNX probabilities (< 65%) -> Unable to Verify
        if max_prob < 0.65:
            xai = [
                f"Linear SVM ONNX model confidence ({round(max_prob * 100, 1)}%) is inconclusive (<65% threshold)."
            ] + indicators
            return PredictResponse(
                success=True,
                prediction="unknown",
                risk_status="Unable to Verify",
                message=(
                    f"Linear SVM ONNX model produced inconclusive confidence ({round(max_prob * 100, 1)}%). "
                    "Safety cannot be confirmed."
                ),
                confidence=round(max_prob, 4),
                confidence_calibrated=True,
                detection_method="Linear SVM (ONNX) - pirocheto/phishing-url-detection",
                features=features,
                risk_indicators=indicators,
                xai_reasons=xai
            )

        # False-positive guard 2: Unusual legitimate URLs with moderate ONNX phishing score (65%-80%)
        # and ZERO high-risk phishing indicators should not automatically be marked Suspicious.
        if pred_label == 1 and prob_phish < 0.80 and high_risk_count == 0:
            xai = [
                f"URL has unusual characteristics ({features.get('unusual_signal_count', 0)} minor signal(s)) and moderate model score ({round(prob_phish * 100, 1)}%), "
                "but no high-risk phishing indicators (no lookalike, IP host, obfuscation, or risky TLD)."
            ] + indicators
            return PredictResponse(
                success=True,
                prediction="unknown",
                risk_status="Unable to Verify",
                message=(
                    "Unusual URL structure detected without strong phishing indicators or decisive model certainty. "
                    "Review carefully before trusting."
                ),
                confidence=round(prob_phish, 4),
                confidence_calibrated=True,
                detection_method="Linear SVM (ONNX) + Multi-Indicator Guard",
                features=features,
                risk_indicators=indicators,
                xai_reasons=xai
            )

        # Escalation check: If ONNX predicts legitimate but severe phishing anomalies exist
        if pred_label == 0 and (
            features.get('lookalike_target') is not None
            or features.get('has_ip') == 1
            or high_risk_count >= 2
        ):
            xai = [
                f"Suspicious structural anomalies detected despite Linear SVM legitimate score ({round(prob_legit * 100, 1)}%):"
            ] + indicators
            return PredictResponse(
                success=True,
                prediction="phishing",
                risk_status="Suspicious",
                message=(
                    f"Unusual and high-risk URL indicators detected ({'; '.join(indicators[:2]) or 'multiple phishing traits'}). "
                    "Treat as Suspicious despite neutral lexical score."
                ),
                confidence=None,
                confidence_calibrated=False,
                detection_method="Linear SVM (ONNX) + Unusual URL Structural Guard",
                features=features,
                risk_indicators=indicators,
                xai_reasons=xai
            )

        if pred_label == 0:
            prediction_str = "legitimate"
            risk_status = "Safe"
            confidence = prob_legit
            xai = [
                f"Linear SVM ONNX classified URL as low risk ({round(confidence * 100, 1)}% probability) with no high-risk phishing indicators."
            ] + indicators
            message = (
                f"Available evidence and Linear SVM ONNX model ({round(confidence * 100, 1)}% confidence) indicate low risk. "
                "Always verify domain spelling before entering credentials."
            )
        else:
            prediction_str = "phishing"
            risk_status = "Suspicious"
            confidence = prob_phish
            xai = [
                f"Linear SVM ONNX flagged suspicious phishing pattern ({round(confidence * 100, 1)}% probability)."
            ] + indicators
            message = (
                f"Suspicious URL patterns detected by Linear SVM ONNX model ({round(confidence * 100, 1)}% confidence)."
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
            risk_indicators=indicators,
            xai_reasons=xai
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
            features=features,
            risk_indicators=["ONNX runtime execution error"],
            xai_reasons=["ONNX runtime execution error"]
        )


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
        "risk_indicators": res.risk_indicators,
        "xai_reasons": res.xai_reasons
    }


@app.get("/")
@app.get("/health")
def health_check():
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
