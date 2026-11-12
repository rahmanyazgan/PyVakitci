# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

import json
from PyQt5 import QtCore
from modules.NetworkClient import NetworkClient
from modules.DiyanetCountries import DiyanetCountries

class GetCities:
    """Fetches states/cities for a selected country from Diyanet API."""
    country = None
    settingsFile = None
    ulke = None
    ayarDosyasi = None
    
    def __init__(self, country):
        self.country = country
        self.ulke = country
        
    def checkConnection(self, url):
        """Check if target URL is reachable."""
        client = NetworkClient(url)
        client.start()
        client.join(3)
        return client.hasConnection

    def start(self):
        """Fetch city list from Diyanet."""
        url = DiyanetCountries.REQUEST_URL
        cities = None
        
        if self.checkConnection(url):
            try:
                country_id = DiyanetCountries.countries.get(self.country)
                response = NetworkClient.session.get(
                    url=url,
                    params={"ChangeType": "country", "CountryId": country_id},
                    timeout=10
                )
                data = json.loads(response.text)
                
                cities = {}
                state_list = data.get("StateList") or []
                
                for item in state_list:
                    city_name = item.get("SehirAdi")
                    city_id = item.get("SehirID")
                    if city_name and city_id:
                        cities[city_name] = city_id
                    
                settings_path = GetCities.settingsFile or GetCities.ayarDosyasi
                if settings_path:
                    settings = QtCore.QSettings(settings_path, QtCore.QSettings.IniFormat)
                    settings.setValue("Diyanet/sehirler", cities)
            except Exception:
                cities = None
            
        return cities

    # Backward compatibility aliases
    def basla(self): return self.start()
    def siteyeBaglantiVarMi(self, u): return self.checkConnection(u)

# Backward compatibility alias
SehirleriAl = GetCities
