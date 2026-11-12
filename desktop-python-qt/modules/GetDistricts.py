# -*- coding: utf-8 -*-

# Author: Rahman Yazgan (rahmanyazgan@gmail.com)
# License: GPL v.3

import json
from PyQt5 import QtCore
from modules.NetworkClient import NetworkClient
from modules.DiyanetCountries import DiyanetCountries

class GetDistricts:
    """Fetches district and URL mappings for a given country and city from Diyanet API."""
    settingsFile = None
    ayarDosyasi = None
    
    def __init__(self, cities_list, country, city):
        self.cities = cities_list
        self.country = country
        self.city = city
        self.sehirler = cities_list
        self.ulke = country
        self.sehir = city
        
    def checkConnection(self, url):
        """Check if target URL is reachable."""
        client = NetworkClient(url)
        client.start()
        client.join(3)
        return client.hasConnection

    def start(self):
        """Fetch district list and URLs from Diyanet."""
        url = DiyanetCountries.REQUEST_URL
        
        districts = None
        links = None
        
        if self.checkConnection(url):       
            try:
                response = NetworkClient.session.get(
                    url=url,
                    params={
                        "ChangeType": "state",
                        "CountryId": DiyanetCountries.countries.get(self.country),
                        "StateId": self.cities.get(self.city) if self.cities else None
                    },
                    timeout=10
                )
                data = json.loads(response.text)
                
                districts = {}
                links = {}
                region_list = data.get("StateRegionList") or []
                
                for item in region_list:
                    district_name = item.get("IlceAdi")
                    district_id = item.get("IlceID")
                    district_url = item.get("IlceUrl")
                    if district_name:
                        districts[district_name] = district_id
                        links[district_name] = district_url
                
                settings_path = GetDistricts.settingsFile or GetDistricts.ayarDosyasi
                if settings_path:
                    settings = QtCore.QSettings(settings_path, QtCore.QSettings.IniFormat)
                    settings.setValue("Diyanet/ilceler", districts)
                    settings.setValue("Diyanet/linkler", links)
        
            except Exception:
                districts = None
                links = None
        
        return districts, links

    # Backward compatibility aliases
    def basla(self): return self.start()
    def siteyeBaglantiVarMi(self, u): return self.checkConnection(u)

# Backward compatibility alias
IlceleriAl = GetDistricts
