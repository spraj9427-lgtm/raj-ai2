package com.rajai.assistant.device;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.Build;
import android.provider.AlarmClock;
import android.provider.Settings;

import java.util.Locale;

public class DeviceControlManager {

    private final Context context;

    public DeviceControlManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public String handleDeviceCommand(String normalizedCommand) {
        if (normalizedCommand.contains("flashlight")) {
            boolean turnOn = !normalizedCommand.contains("off");
            return toggleFlashlight(turnOn)
                    ? (turnOn ? "Flashlight turned on." : "Flashlight turned off.")
                    : "Flashlight is not available on this device.";
        }

        if (normalizedCommand.contains("wifi") || normalizedCommand.contains("wi-fi")) {
            openWifiPanel();
            return "Opening Wi-Fi settings panel.";
        }

        if (normalizedCommand.contains("bluetooth")) {
            openBluetoothSettings();
            return "Opening Bluetooth settings.";
        }

        if (normalizedCommand.contains("volume up") || normalizedCommand.contains("आवाज़ बढ़ा")) {
            adjustVolume(AudioManager.ADJUST_RAISE);
            return "Volume increased.";
        }

        if (normalizedCommand.contains("volume down") || normalizedCommand.contains("आवाज़ कम")) {
            adjustVolume(AudioManager.ADJUST_LOWER);
            return "Volume decreased.";
        }

        if (normalizedCommand.contains("alarm")) {
            openAlarmSetter();
            return "Opening alarm setup.";
        }

        if (normalizedCommand.contains("open youtube") || normalizedCommand.contains("यूट्यूब")) {
            return openAppByPackage("com.google.android.youtube", "YouTube");
        }

        if (normalizedCommand.contains("open whatsapp") || normalizedCommand.contains("व्हाट्सएप")) {
            return openAppByPackage("com.whatsapp", "WhatsApp");
        }

        return null;
    }

    private boolean toggleFlashlight(boolean enable) {
        if (!context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            return false;
        }
        try {
            CameraManager cm = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) return false;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics chars = cm.getCameraCharacteristics(id);
                Boolean hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = chars.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(hasFlash) && facing != null
                        && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    cm.setTorchMode(id, enable);
                    return true;
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private void openWifiPanel() {
        Intent intent = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                ? new Intent(Settings.Panel.ACTION_WIFI)
                : new Intent(Settings.ACTION_WIFI_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    private void openBluetoothSettings() {
        Intent intent = new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    private void adjustVolume(int direction) {
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
        }
    }

    private void openAlarmSetter() {
        Intent intent = new Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_MESSAGE, "RAJ AI Alarm")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (intent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(intent);
        }
    }

    private String openAppByPackage(String packageName, String label) {
        Intent launch = context.getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(launch);
            return String.format(Locale.ROOT, "Opening %s.", label);
        }
        return label + " is not installed on this device.";
    }
}