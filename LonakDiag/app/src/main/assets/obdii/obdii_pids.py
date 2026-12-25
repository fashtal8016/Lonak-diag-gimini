# -*- coding: utf-8 -*-
"""
lonak diag - کتابخانه پایتون مشخصات OBD-II و پارامترهای زنده
این فایل توسط اپلیکیشن lonak diag برای استناد به لیست پارامترها،
کدهای PID و مقادیر استاندارد خوانده و از منوی تنظیمات قابل آپدیت است.
"""

LIBRARY_VERSION = "2.0.0"

# ثابت‌های سبک هدر برای سازگاری
PID_VEHICLE_SPEED = 0x0D
PID_COOLANT_TEMP = 0x05
PID_ENGINE_RPM = 0x0C
PID_INTAKE_MAP = 0x0B
PID_INTAKE_AIR_TEMP = 0x0F
PID_THROTTLE_POS = 0x11
PID_O2_B1S1_VOLTAGE = 0x14
PID_O2_B1S2_VOLTAGE = 0x15
PID_EVAP_PURGE_PCT = 0x2E
PID_FUEL_RAIL_PRESSURE = 0x23
PID_ACCEL_PEDAL_D = 0x49
PID_FUEL_SYSTEM_STATUS = 0x03

# لیست پارامترهای زنده با کد، فرمول و محدوده استاندارد
LIVE_PARAMETERS = [
    {"id": "o2_b1s1_v", "name": "ولتاژ سنسور اکسیژن بالا", "command": "0114", "header": "4114", "bytes": 2, "unit": "V", "min": 0.0, "max": 1.275, "formula": "o2_v", "standard": "0.10 - 0.90 V"},
    {"id": "o2_b1s2_v", "name": "ولتاژ سنسور اکسیژن پایین", "command": "0115", "header": "4115", "bytes": 2, "unit": "V", "min": 0.0, "max": 1.275, "formula": "o2_v", "standard": "0.40 - 0.75 V"},
    {"id": "o2_b1s1_out", "name": "خروجی سنسور اکسیژن بالا (اصلاح)", "command": "0114", "header": "4114", "bytes": 2, "unit": "%", "min": -100.0, "max": 99.2, "formula": "o2_trim", "standard": "-10% تا +10%"},
    {"id": "o2_b1s2_out", "name": "خروجی سنسور اکسیژن پایین (اصلاح)", "command": "0115", "header": "4115", "bytes": 2, "unit": "%", "min": -100.0, "max": 99.2, "formula": "o2_trim", "standard": "نوسان محدود ±5%"},
    {"id": "o2_heater", "name": "گرمکن سنسور اکسیژن", "command": "011C", "header": "411C", "bytes": 1, "unit": "Status", "min": 0.0, "max": 255.0, "formula": "direct", "standard": "فعال / استاندارد OBD"},
    {"id": "inj_1", "name": "انژکتور یک (زمان پاشش)", "command": "2101", "header": "6101", "bytes": 2, "unit": "ms", "min": 0.0, "max": 20.0, "formula": "inj_ms", "standard": "2.2 - 3.6 ms (آرام)"},
    {"id": "inj_2", "name": "انژکتور دو (زمان پاشش)", "command": "2102", "header": "6102", "bytes": 2, "unit": "ms", "min": 0.0, "max": 20.0, "formula": "inj_ms", "standard": "2.2 - 3.6 ms (آرام)"},
    {"id": "inj_3", "name": "انژکتور سه (زمان پاشش)", "command": "2103", "header": "6103", "bytes": 2, "unit": "ms", "min": 0.0, "max": 20.0, "formula": "inj_ms", "standard": "2.2 - 3.6 ms (آرام)"},
    {"id": "inj_4", "name": "انژکتور چهار (زمان پاشش)", "command": "2104", "header": "6104", "bytes": 2, "unit": "ms", "min": 0.0, "max": 20.0, "formula": "inj_ms", "standard": "2.2 - 3.6 ms (آرام)"},
    {"id": "map", "name": "سنسور فشار منیفولد", "command": "010B", "header": "410B", "bytes": 1, "unit": "kPa", "min": 0.0, "max": 255.0, "formula": "direct", "standard": "28 - 42 kPa (آرام)"},
    {"id": "iat", "name": "سنسور دمای هوا", "command": "010F", "header": "410F", "bytes": 1, "unit": "°C", "min": -40.0, "max": 120.0, "formula": "temp", "standard": "10 - 65 °C"},
    {"id": "tps", "name": "دریچه برقی گاز", "command": "0111", "header": "4111", "bytes": 1, "unit": "%", "min": 0.0, "max": 100.0, "formula": "percent", "standard": "0 - 15% (آرام)"},
    {"id": "coolant", "name": "دمای آب", "command": "0105", "header": "4105", "bytes": 1, "unit": "°C", "min": -40.0, "max": 130.0, "formula": "temp", "standard": "85 - 98 °C"},
    {"id": "rpm", "name": "دور موتور", "command": "010C", "header": "410C", "bytes": 2, "unit": "RPM", "min": 0.0, "max": 7000.0, "formula": "rpm", "standard": "750 - 900 RPM (آرام)"},
    {"id": "speed", "name": "سرعت", "command": "010D", "header": "410D", "bytes": 1, "unit": "km/h", "min": 0.0, "max": 220.0, "formula": "direct", "standard": "0 - 200 km/h"},
    {"id": "battery_v", "name": "ولتاژ باتری", "command": "ATRV", "header": "", "bytes": 0, "unit": "V", "min": 8.0, "max": 16.0, "formula": "atrv", "standard": "12.4V خاموش | 13.8-14.4V روشن"},
    {"id": "inj_phase", "name": "مرحله‌بندی پاشش سوخت", "command": "0103", "header": "4103", "bytes": 1, "unit": "Code", "min": 0.0, "max": 16.0, "formula": "direct", "standard": "2 = حلقه بسته"},
    {"id": "evap_purge", "name": "شیر برقی کنیستر", "command": "012E", "header": "412E", "bytes": 1, "unit": "%", "min": 0.0, "max": 100.0, "formula": "percent", "standard": "0 - 85%"},
    {"id": "fuel_rail_p", "name": "فشار ریل سوخت", "command": "0123", "header": "4123", "bytes": 2, "unit": "kPa", "min": 0.0, "max": 25000.0, "formula": "rail_p", "standard": "300 - 380 kPa"},
    {"id": "fuel_rail_t", "name": "دمای هوا ریل سوخت", "command": "0146", "header": "4146", "bytes": 1, "unit": "°C", "min": -40.0, "max": 120.0, "formula": "temp", "standard": "10 - 60 °C"},
    {"id": "intake_map_abs", "name": "فشار منیفولد ورودی", "command": "010B", "header": "410B", "bytes": 1, "unit": "kPa", "min": 0.0, "max": 255.0, "formula": "direct", "standard": "30 - 45 kPa (آرام)"},
    {"id": "accel_pedal", "name": "سنسور پدال گاز", "command": "0149", "header": "4149", "bytes": 1, "unit": "%", "min": 0.0, "max": 100.0, "formula": "percent", "standard": "0 - 16% (رها) تا 100%"},
    {"id": "engine_load", "name": "بار موتور", "command": "0104", "header": "4104", "bytes": 1, "unit": "%", "min": 0.0, "max": 100.0, "formula": "percent", "standard": "15 - 35% (آرام)"},
    {"id": "timing", "name": "آوانس جرقه", "command": "010E", "header": "410E", "bytes": 1, "unit": "°", "min": -64.0, "max": 63.5, "formula": "timing", "standard": "5° - 15° (آرام)"},
    {"id": "stft", "name": "اصلاح سوخت کوتاه‌مدت (STFT)", "command": "0106", "header": "4106", "bytes": 1, "unit": "%", "min": -100.0, "max": 99.2, "formula": "fuel_trim", "standard": "-10% تا +10%"},
    {"id": "ltft", "name": "اصلاح سوخت بلندمدت (LTFT)", "command": "0107", "header": "4107", "bytes": 1, "unit": "%", "min": -100.0, "max": 99.2, "formula": "fuel_trim", "standard": "-10% تا +10%"},
    {"id": "baro", "name": "فشار اتمسفر", "command": "0133", "header": "4133", "bytes": 1, "unit": "kPa", "min": 50.0, "max": 115.0, "formula": "direct", "standard": "85 - 103 kPa"},
    {"id": "distance_mil", "name": "مسافت طی شده با چراغ چک", "command": "0121", "header": "4121", "bytes": 2, "unit": "km", "min": 0.0, "max": 65535.0, "formula": "uint16", "standard": "0 km"},
]
