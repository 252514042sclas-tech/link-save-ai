<?php
/**
 * External Threat Intelligence & API Connectors Configuration
 * LinkSafe AI Backend
 * 
 * You can set environment variables or insert your developer API keys below.
 * When API keys are left empty or services are disabled, LinkSafe AI automatically
 * falls back to its robust heuristic engine and Python AI model.
 */

return [
    // Google Safe Browsing API v4
    // Get a free key at: https://console.cloud.google.com/apis/library/safebrowsing.googleapis.com
    'google_safe_browsing' => [
        'enabled'   => (bool)getenv('GSB_ENABLED') ?: true,
        'api_key'   => getenv('GSB_API_KEY') ?: '', // Insert Google Safe Browsing API key here
        'endpoint'  => 'https://safebrowsing.googleapis.com/v4/threatMatches:find',
        'timeout'   => 2.0 // seconds
    ],

    // VirusTotal API v3
    // Get a free community API key at: https://www.virustotal.com/gui/user/username/apikey
    'virustotal' => [
        'enabled'   => (bool)getenv('VT_ENABLED') ?: true,
        'api_key'   => getenv('VT_API_KEY') ?: '', // Insert VirusTotal API key here
        'endpoint'  => 'https://www.virustotal.com/api/v3/urls',
        'timeout'   => 2.5 // seconds
    ],

    // Local/Remote Python AI ML Microservice (FastAPI / scikit-learn Decision Tree)
    'python_ml' => [
        'enabled'   => true,
        'endpoint'  => getenv('ML_ENDPOINT') ?: 'http://127.0.0.1:8000/predict',
        'timeout'   => 2.0 // seconds
    ],

    // DNS & Domain Reputation Inspector
    'dns_reputation' => [
        'enabled'   => true,
        'timeout'   => 1.5
    ]
];

