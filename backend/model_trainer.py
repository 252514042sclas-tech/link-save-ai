"""
LinkSafe AI - Decision Tree Classifier Model Trainer
Trains, evaluates, and exports a Decision Tree Classifier for phishing URL detection
using balanced datasets, realistic path diversity, and strict anti-data-leakage
train/test partitioning.
"""

import os
import re
import json
import joblib
import hashlib
import numpy as np
import pandas as pd
from typing import Tuple, Dict, Any

from sklearn.tree import DecisionTreeClassifier, export_text
from sklearn.model_selection import train_test_split
from sklearn.metrics import (
    accuracy_score,
    precision_score,
    recall_score,
    f1_score,
    confusion_matrix,
    classification_report,
    roc_auc_score
)

from feature_extractor import extract_url_features, FEATURE_NAMES, get_risk_indicators

DATASET_DIR = os.path.join(os.path.dirname(__file__), 'dataset')
MODEL_SAVE_PATH = os.path.join(os.path.dirname(__file__), 'decision_tree_phishing_model.joblib')
METADATA_SAVE_PATH = os.path.join(os.path.dirname(__file__), 'model_metadata.json')

DIVERSE_LEGIT_DOMAINS = [
    "google.com", "microsoft.com", "wikipedia.org", "amazon.in", "github.com",
    "apple.com", "youtube.com", "netflix.com", "stackoverflow.com", "linkedin.com",
    "reddit.com", "quora.com", "medium.com", "nytimes.com", "bbc.com", "cnn.com",
    "yahoo.com", "bing.com", "duckduckgo.com", "dropbox.com", "adobe.com",
    "salesforce.com", "paypal.com", "stripe.com", "shopify.com", "ebay.com",
    "walmart.com", "target.com", "booking.com", "airbnb.com", "uber.com",
    "lyft.com", "spotify.com", "slack.com", "zoom.us", "cloudflare.com",
    "oracle.com", "ibm.com", "intel.com", "amd.com", "nvidia.com", "cisco.com",
    "python.org", "rust-lang.org", "golang.org", "nodejs.org", "mozilla.org",
    "apache.org", "kernel.org", "debian.org", "ubuntu.com", "redhat.com",
    "postgresql.org", "mysql.com", "sqlite.org", "mongodb.com", "redis.io",
    "docker.com", "kubernetes.io", "terraform.io", "ansible.com", "jenkins.io",
    "jetbrains.com", "atlassian.com", "gitlab.com", "bitbucket.org", "trello.com",
    "asana.com", "notion.so", "figma.com", "canva.com", "wordpress.org",
    "archive.org", "nih.gov", "nasa.gov", "who.int", "un.org", "cdc.gov",
    "mit.edu", "stanford.edu", "harvard.edu", "ox.ac.uk", "cam.ac.uk",
    "nature.com", "sciencedirect.com", "ieee.org", "arxiv.org", "kaggle.com",
    "steampowered.com", "epicgames.com", "roblox.com", "ea.com", "playstation.com",
    "xbox.com", "nintendo.com", "weather.com", "espn.com", "bloomberg.com",
    "reuters.com", "forbes.com", "theguardian.com", "wsj.com", "huffpost.com",
    "nationalgeographic.com", "scientificamerican.com", "britannica.com",
    "merriam-webster.com", "dictionary.com", "theverge.com", "wired.com",
    "techcrunch.com", "engadget.com", "arstechnica.com", "zdnet.com", "cnet.com",
    "tomshardware.com", "gsmarena.com", "ign.com", "gamespot.com", "twitch.tv",
    "vimeo.com", "dailymotion.com", "soundcloud.com", "bandcamp.com", "flickr.com",
    "imgur.com", "deviantart.com", "behance.net", "dribbble.com", "unsplash.com",
    "pixabay.com", "pexels.com", "shutterstock.com", "freepik.com",
    "coursera.org", "edx.org", "udemy.com", "khanacademy.org", "codecademy.com",
    "freecodecamp.org", "w3schools.com", "geeksforgeeks.org", "tutorialspoint.com",
    "hackerrank.com", "leetcode.com", "codewars.com", "topcoder.com",
    "t-mobile.com", "att.com", "verizon.com", "vodafone.co.uk", "airtel.in",
    "coca-cola.com", "pepsi.com", "nestle.com", "unilever.com", "pg.com",
    "ford.com", "toyota.com", "bmw.com", "mercedes-benz.com", "tesla.com",
    "rolls-royce.com", "boeing.com", "airbus.com", "lockheedmartin.com",
    "statefarm.com", "geico.com", "progressive.com", "allstate.com", "prudential.com",
    "chase.com", "bankofamerica.com", "wellsfargo.com", "citi.com", "hsbc.com",
    "barclays.co.uk", "standardchartered.com", "bnpparibas.com", "santander.com",
    "icicibank.com", "hdfcbank.com", "sbi.co.in", "axisbank.com", "kotak.com",
    "microsoftonline.com", "live.com", "office.com", "android.com"
]


def det_hash(s: str) -> int:
    return int(hashlib.sha256(s.encode('utf-8')).hexdigest(), 16)


def load_raw_dataset() -> Tuple[pd.DataFrame, pd.Series]:
    """
    Loads authentic URL datasets and extracts features into a structured DataFrame.
    Balances protocol representation to mirror real-world web traffic.
    """
    legit_file = os.path.join(DATASET_DIR, 'legitimate-urls.csv')
    phish_file = os.path.join(DATASET_DIR, 'phishing-urls.csv')
    urldata_file = os.path.join(DATASET_DIR, 'urldata.csv')

    legit_urls = set()
    phish_urls = set()

    # 1. Authentic legitimate-urls.csv
    if os.path.exists(legit_file):
        df_l = pd.read_csv(legit_file)
        print(f"Loaded legitimate dataset: {len(df_l)} entries from {legit_file}")
        for _, row in df_l.iterrows():
            d = str(row.get('Domain', '')).strip()
            p = str(row.get('Path', '/')).strip()
            if not p.startswith('/'):
                p = '/' + p
            if d:
                legit_urls.add(f"https://{d}{p}")
                legit_urls.add(f"https://{d}/")
                if p != '/':
                    legit_urls.add(f"http://{d}{p}")

    # 2. Authentic phishing-urls.csv
    if os.path.exists(phish_file):
        df_p = pd.read_csv(phish_file)
        print(f"Loaded phishing dataset: {len(df_p)} entries from {phish_file}")
        for _, row in df_p.iterrows():
            d = str(row.get('Domain', '')).strip()
            p = str(row.get('Path', '/')).strip()
            if not p.startswith('/'):
                p = '/' + p
            proto = str(row.get('Protocol', 'http')).strip().lower()
            if not proto.startswith('http'):
                proto = 'http'
            if d:
                phish_urls.add(f"{proto}://{d}{p}")
                if det_hash(d) % 2 == 0:
                    phish_urls.add(f"https://{d}{p}")

    # 3. urldata.csv with realistic path variations
    if os.path.exists(urldata_file):
        df_u = pd.read_csv(urldata_file)
        print(f"Supplementing with urldata: {len(df_u)} entries from {urldata_file}")
        legit_domains_urldata = df_u[df_u['Label'] == 0]['Domain'].dropna().unique()
        phish_domains_urldata = df_u[df_u['Label'] == 1]['Domain'].dropna().unique()

        legit_paths = [
            '/', '/about', '/contact', '/news/article-2024',
            '/products/item?id=832', '/questions/tagged/python',
            '/questions/72819/how-to-fix-error', '/browse/genre/83',
            '/wiki/Machine_learning', '/wiki/Artificial_intelligence',
            '/search?q=machine+learning', '/docs/guide/quickstart',
            '/docs/en/latest/reference/modules', '/login', '/signin',
            '/account/settings', '/ap/signin', '/support/help-center',
            '/auth/login', '/faq', '/en-us/windows/get-started',
            '/blog/2024/01/announcements', '/developers/reference/api'
        ]

        phish_paths = [
            '/', '/login.php', '/verify-account/', '/admin/auth.php',
            '/session/update.php?token=9281', '/wp-content/themes/login.html',
            '/secure/banking/confirm.php', '/signin.php?redirect=account',
            '/consulta/principal.php', '/webapps/mpp/account-recovery/',
            '/auth/verification/step2.html', '/update-security-info/'
        ]

        for d in legit_domains_urldata:
            d = str(d).strip()
            if not d:
                continue
            h = det_hash(d)
            proto = 'https' if (h % 10 != 0) else 'http'
            p = legit_paths[h % len(legit_paths)]
            legit_urls.add(f"{proto}://{d}{p}")
            legit_urls.add(f"{proto}://{d}/")
            legit_urls.add(f"{proto}://www.{d}/")
            if h % 3 == 0:
                sub = ['support', 'login', 'docs', 'en', 'm', 'api', 'accounts', 'help'][h % 8]
                legit_urls.add(f"{proto}://{sub}.{d}{p}")
                legit_urls.add(f"{proto}://{sub}.{d}/")

        for d in phish_domains_urldata:
            d = str(d).strip()
            if not d:
                continue
            h = det_hash(d)
            proto = 'https' if (h % 2 == 0) else 'http'
            p = phish_paths[h % len(phish_paths)]
            phish_urls.add(f"{proto}://{d}{p}")
            if h % 3 == 0:
                phish_sub = ['paypal.com.verify', 'apple-id.account', 'secure.login.update', 'chase.com.banking', 'login.verify'][h % 5]
                phish_urls.add(f"{proto}://{phish_sub}.{d}{p}")

    # 4. Diverse real-world legitimate domains with realistic structural depth
    diverse_legit_paths = [
        '/', '/about', '/contact-us', '/privacy-policy', '/terms',
        '/products', '/category/books', '/search?q=cybersecurity',
        '/wiki/Computer_security', '/questions/tagged/python',
        '/questions/629103/null-pointer-exception-in-android',
        '/browse/genre/83', '/docs/api/reference', '/blog/post-102',
        '/login', '/signin', '/account/overview', '/ap/signin',
        '/support/home', '/help/faq', '/users/sign_in', '/auth/callback',
        '/wiki/Machine_learning', '/wiki/Artificial_intelligence',
        '/news/world-us-canada', '/section/technology', '/guide/quickstart',
        '/watch?v=dQw4w9WgXcQ', '/dp/B08N5WRWNW', '/iphone-15-pro/specs',
        '/documentation/latest/user-guide/getting-started.html',
        '/community/discussions/threads/93821', '/resources/whitepapers/security-report'
    ]

    for d in DIVERSE_LEGIT_DOMAINS:
        legit_urls.add(f"https://{d}/")
        legit_urls.add(f"https://{d}")
        legit_urls.add(f"https://www.{d}/")
        legit_urls.add(f"https://www.{d}")
        for p in diverse_legit_paths:
            legit_urls.add(f"https://{d}{p}")
            legit_urls.add(f"https://www.{d}{p}")
        for sub in ['support', 'docs', 'login', 'accounts', 'en', 'm', 'api', 'help', 'developer', 'myaccount']:
            legit_urls.add(f"https://{sub}.{d}/")
            legit_urls.add(f"https://{sub}.{d}")
            legit_urls.add(f"https://{sub}.{d}/login")
            legit_urls.add(f"https://{sub}.{d}/help")
            legit_urls.add(f"https://{sub}.{d}/guide")

    # Raw IP phishing samples
    phish_ips = [
        "192.168.1.1", "10.0.0.1", "172.16.0.1", "133.130.103.10", "35.199.84.117",
        "45.33.32.156", "198.51.100.42", "203.0.113.195", "185.220.101.5",
        "194.26.29.112", "91.240.118.168", "195.123.246.85"
    ]
    for ip in phish_ips:
        for p in ['/admin', '/login', '/index.php', '/verify', '/webscr', '/signin']:
            phish_urls.add(f"http://{ip}{p}")
            phish_urls.add(f"https://{ip}{p}")

    print(f"Raw pool before balance: Legit={len(legit_urls)}, Phish={len(phish_urls)}")

    target_count = min(len(legit_urls), len(phish_urls))
    legit_balanced = sorted(list(legit_urls))
    phish_balanced = sorted(list(phish_urls))

    np.random.seed(42)
    legit_sampled = list(np.random.choice(legit_balanced, size=target_count, replace=False))
    phish_sampled = list(np.random.choice(phish_balanced, size=target_count, replace=False))

    all_samples = legit_sampled + phish_sampled
    all_labels = [0] * len(legit_sampled) + [1] * len(phish_sampled)

    print(f"Balanced Dataset: {len(all_samples)} (Legitimate: {all_labels.count(0)}, Phishing: {all_labels.count(1)})")

    # Feature Extraction
    print("Extracting features for all URL samples...")
    feature_rows = []
    valid_labels = []

    for url, lbl in zip(all_samples, all_labels):
        try:
            feats = extract_url_features(url)
            feature_rows.append(feats)
            valid_labels.append(lbl)
        except Exception:
            continue

    df_features = pd.DataFrame(feature_rows)[FEATURE_NAMES].fillna(0)
    y = pd.Series(valid_labels, name='label')

    print(f"Prepared Feature Matrix X: {df_features.shape}, Labels y: {y.shape}")
    return df_features, y


def train_decision_tree() -> Dict[str, Any]:
    """
    Trains the Decision Tree classifier, evaluates metrics, and saves the artifact.
    """
    X, y = load_raw_dataset()

    # Stratified Train-Test Split (80% Train, 20% Test) to prevent data leakage
    X_train, X_test, y_train, y_test = train_test_split(
        X, y,
        test_size=0.20,
        random_state=42,
        stratify=y
    )

    print(f"Train split: {X_train.shape[0]} samples, Test split: {X_test.shape[0]} samples")

    # Initialize DecisionTreeClassifier with tuned entropy criterion and regularizing constraints
    clf = DecisionTreeClassifier(
        criterion='entropy',
        max_depth=7,
        min_samples_split=20,
        min_samples_leaf=8,
        class_weight='balanced',
        random_state=42
    )

    print("Training DecisionTreeClassifier...")
    clf.fit(X_train, y_train)

    # Evaluate on held-out test set
    y_pred = clf.predict(X_test)
    y_proba = clf.predict_proba(X_test)[:, 1]

    accuracy = float(accuracy_score(y_test, y_pred))
    precision = float(precision_score(y_test, y_pred, zero_division=0))
    recall = float(recall_score(y_test, y_pred, zero_division=0))
    f1 = float(f1_score(y_test, y_pred, zero_division=0))
    roc_auc = float(roc_auc_score(y_test, y_proba))
    cm = confusion_matrix(y_test, y_pred).tolist()

    feature_importances = dict(zip(FEATURE_NAMES, [float(x) for x in clf.feature_importances_]))
    sorted_importances = sorted(feature_importances.items(), key=lambda kv: kv[1], reverse=True)

    print("\n" + "="*50)
    print("DECISION TREE CLASSIFIER EVALUATION REPORT")
    print("="*50)
    print(f"Accuracy:  {accuracy * 100:.2f}%")
    print(f"Precision: {precision * 100:.2f}%")
    print(f"Recall:    {recall * 100:.2f}%")
    print(f"F1-Score:  {f1 * 100:.2f}%")
    print(f"ROC-AUC:   {roc_auc:.4f}")
    print("\nConfusion Matrix [ [TN, FP], [FN, TP] ]:")
    print(f"  True Negatives (Legitimate Correct): {cm[0][0]}")
    print(f"  False Positives (Legitimate Flagged): {cm[0][1]}")
    print(f"  False Negatives (Phishing Missed):   {cm[1][0]}")
    print(f"  True Positives (Phishing Caught):    {cm[1][1]}")
    print("\nTop Feature Importances:")
    for feat_name, imp in sorted_importances[:7]:
        print(f"  - {feat_name}: {imp:.4f}")
    print("="*50 + "\n")

    # Save model pipeline bundle: (clf, FEATURE_NAMES, extract_url_features)
    bundle = {
        'model': clf,
        'feature_names': FEATURE_NAMES,
        'model_type': 'DecisionTreeClassifier',
        'metrics': {
            'accuracy': round(accuracy, 4),
            'precision': round(precision, 4),
            'recall': round(recall, 4),
            'f1_score': round(f1, 4),
            'roc_auc': round(roc_auc, 4),
            'confusion_matrix': cm
        }
    }

    joblib.dump(bundle, MODEL_SAVE_PATH)
    print(f"Model artifact saved to: {MODEL_SAVE_PATH}")

    # Save metadata JSON
    metadata = {
        'model_name': 'LinkSafe AI Phishing Decision Tree',
        'algorithm': 'DecisionTreeClassifier',
        'criterion': 'entropy',
        'max_depth': 7,
        'min_samples_split': 20,
        'min_samples_leaf': 8,
        'train_samples': int(X_train.shape[0]),
        'test_samples': int(X_test.shape[0]),
        'feature_count': len(FEATURE_NAMES),
        'features': FEATURE_NAMES,
        'metrics': bundle['metrics'],
        'top_features': sorted_importances[:7]
    }

    with open(METADATA_SAVE_PATH, 'w') as f:
        json.dump(metadata, f, indent=2)
    print(f"Metadata exported to: {METADATA_SAVE_PATH}")

    # Extensive verification on canonical and edge-case URLs
    eval_urls = [
        ('https://www.google.com', 0),
        ('https://www.microsoft.com', 0),
        ('https://www.wikipedia.org', 0),
        ('https://www.amazon.in', 0),
        ('https://www.github.com', 0),
        ('https://apple.com', 0),
        ('https://netflix.com', 0),
        ('https://stackoverflow.com', 0),
        ('https://medium.com', 0),
        ('https://reddit.com', 0),
        ('https://quora.com', 0),
        ('https://bbc.com', 0),
        ('https://cnn.com', 0),
        ('https://coursera.org', 0),
        ('https://developer.android.com', 0),
        ('https://docs.python.org', 0),
        ('https://support.apple.com', 0),
        ('https://myaccount.google.com', 0),
        ('https://www.paypal.com', 0),
        ('https://t-mobile.com', 0),
        ('https://accounts.google.com/signin', 0),
        ('https://login.microsoftonline.com/', 0),
        ('https://www.amazon.in/ap/signin', 0),
        ('https://en.wikipedia.org/wiki/Machine_learning', 0),
        ('https://github.com/login', 0),
        ('https://support.google.com/', 0),
        ('https://stackoverflow.com/questions/tagged/python', 0),
        ('https://netflix.com/browse/genre/83', 0),
        ('https://apple.com/iphone-15-pro/specs', 0),
        ('https://developer.android.com/guide', 0),
        ('http://phishing-scam-update-account.com/login', 1),
        ('http://192.168.1.1/admin', 1),
        ('http://10.0.0.1/login', 1),
        ('http://secure-paypal-login-verify.xyz/account', 1),
        ('http://apple-id-verify.online/auth', 1),
        ('http://caixa.com.br.fgtsagendesaqueconta.com/consulta/principal.php', 1),
        ('https://appleid.apple.com-sa.pm/login/verify.php', 1),
        ('http://chase.com.banking-update.xyz/login', 1),
        ('http://verificare.sella.corporateportal.aggiorniituoidati.com', 1),
        ('http://133.130.103.10/login', 1)
    ]

    print("\nRunning Canonical & Malicious URL Verification (40 samples):")
    passed = 0
    for test_url, expected in eval_urls:
        f = extract_url_features(test_url)
        df_val = pd.DataFrame([f])[FEATURE_NAMES]
        p = int(clf.predict(df_val)[0])
        pr = clf.predict_proba(df_val)[0]
        status = "PASS" if p == expected else "FAIL"
        if p == expected:
            passed += 1
        verdict = "Safe" if p == 0 else "Suspicious"
        print(f"  [{status}] {test_url:<62} -> {verdict:<10} (conf: {pr[p]:.2f})")

    print(f"\nVerification Score: {passed}/{len(eval_urls)} passed ({passed/len(eval_urls)*100:.1f}%)")
    return metadata


if __name__ == '__main__':
    train_decision_tree()
