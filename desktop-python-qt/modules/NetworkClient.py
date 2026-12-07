# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

import threading
import time
import requests
from requests.adapters import HTTPAdapter
from urllib3.util.retry import Retry

class NetworkClient(threading.Thread):
    """Checks URL reachability asynchronously using a shared requests session."""
    hasConnection = False
    baglantiVarmi = False
    _lastSuccessfulCheck = {}
    _lastFailedCheck = {}

    session = requests.Session()
    session.headers.update({
        "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36",
        "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,application/json,*/*;q=0.8",
        "Accept-Language": "en-US,en;q=0.9,tr;q=0.8",
    })
    _retry = Retry(total=2, backoff_factor=0.2, status_forcelist=[500, 502, 503, 504])
    _adapter = HTTPAdapter(max_retries=_retry, pool_connections=4, pool_maxsize=8)
    session.mount("https://", _adapter)
    session.mount("http://", _adapter)

    def __init__(self, url, force=False):
        super().__init__()
        self.url = url
        self.force = force
        self.hasConnection = False
        self.baglantiVarmi = False

    def _set_state(self, connected):
        self.hasConnection = connected
        self.baglantiVarmi = connected
        NetworkClient.hasConnection = connected
        NetworkClient.baglantiVarmi = connected

    def run(self):
        now = time.time()
        if not self.force:
            if now - NetworkClient._lastSuccessfulCheck.get(self.url, 0) < 10:
                self._set_state(True)
                return
            if now - NetworkClient._lastFailedCheck.get(self.url, 0) < 5:
                self._set_state(False)
                return

        try:
            resp = NetworkClient.session.get(self.url, timeout=3, stream=True)
            resp.close()
            if resp.status_code < 500:
                NetworkClient._lastSuccessfulCheck[self.url] = now
                NetworkClient._lastFailedCheck.pop(self.url, None)
                self._set_state(True)
            else:
                NetworkClient._lastFailedCheck[self.url] = now
                self._set_state(False)
        except Exception:
            print(f"Cannot connect to {self.url}")
            NetworkClient._lastFailedCheck[self.url] = now
            self._set_state(False)

# Backward compatibility alias
SiteyeBaglan = NetworkClient
