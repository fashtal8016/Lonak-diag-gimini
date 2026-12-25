// lonak diag - OBD-II PID Header Library (updatable inside app)
// Standard SAE J1979 / ISO 15031-5 definitions + PSA/ECU extended definitions
// Format: #define PID_NAME   0xXX

#ifndef LONAK_OBDII_PIDS_H
#define LONAK_OBDII_PIDS_H

// --- Live Engine & Sensor PIDs (Mode 01) ---
#define PID_ENGINE_LOAD          0x04
#define PID_COOLANT_TEMP         0x05
#define PID_STFT_BANK1           0x06
#define PID_LTFT_BANK1           0x07
#define PID_FUEL_PRESSURE        0x0A
#define PID_INTAKE_MAP           0x0B
#define PID_ENGINE_RPM           0x0C
#define PID_VEHICLE_SPEED        0x0D
#define PID_TIMING_ADVANCE       0x0E
#define PID_INTAKE_AIR_TEMP      0x0F
#define PID_THROTTLE_POS         0x11
#define PID_FUEL_SYSTEM_STATUS   0x03
#define PID_O2_B1S1_VOLTAGE      0x14
#define PID_O2_B1S2_VOLTAGE      0x15
#define PID_FUEL_RAIL_PRESSURE   0x23
#define PID_EVAP_PURGE_PCT       0x2E
#define PID_BARO_PRESSURE        0x33
#define PID_CTRL_MODULE_VOLTAGE  0x42
#define PID_REL_THROTTLE_POS     0x45
#define PID_AMBIENT_AIR_TEMP     0x46
#define PID_ACCEL_PEDAL_D        0x49
#define PID_ACCEL_PEDAL_E        0x4A
#define PID_DISTANCE_MIL         0x21
#define PID_O2_HEATER_MONITOR    0x1C

// --- Extended / Manufacturer PIDs (customizable per ECU) ---
#define PID_O2_B1S1_OUTPUT       0x14
#define PID_O2_B1S2_OUTPUT       0x15
#define PID_INJECTOR_1_TIME      0xF1
#define PID_INJECTOR_2_TIME      0xF2
#define PID_INJECTOR_3_TIME      0xF3
#define PID_INJECTOR_4_TIME      0xF4
#define PID_FUEL_RAIL_TEMP       0x46
#define PID_BATTERY_VOLTAGE_AT   0xFF

// --- OBD-II Modes ---
#define OBD_MODE_LIVE_DATA       0x01
#define OBD_MODE_FREEZE_FRAME    0x02
#define OBD_MODE_READ_DTC        0x03
#define OBD_MODE_CLEAR_DTC       0x04
#define OBD_MODE_O2_MONITOR      0x05
#define OBD_MODE_ONBOARD_MON     0x06
#define OBD_MODE_PENDING_DTC     0x07
#define OBD_MODE_CONTROL_TEST    0x08
#define OBD_MODE_VEHICLE_INFO    0x09
#define OBD_MODE_PERMANENT_DTC   0x0A

#endif
