package com.rajai.assistant.ui;

import android.os.Bundle;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.rajai.assistant.R;
import com.rajai.assistant.data.local.RajAiDatabase;
import com.rajai.assistant.prefs.RajPreferences;

import java.util.concurrent.Executors;

public class SettingsFragment extends PreferenceFragmentCompat {
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences, rootKey);

        Preference clearMemory = findPreference("pref_clear_memory");
        if (clearMemory != null) {
            clearMemory.setOnPreferenceClickListener(pref -> {
                Executors.newSingleThreadExecutor().execute(() ->
                        RajAiDatabase.getInstance(requireContext()).dao().clearMemories());
                Toast.makeText(requireContext(), "Conversation memory cleared.", Toast.LENGTH_SHORT).show();
                return true;
            });
        }

        Preference clearFace = findPreference("pref_clear_face");
        if (clearFace != null) {
            clearFace.setOnPreferenceClickListener(pref -> {
                new RajPreferences(requireContext()).clearFaceProfile();
                Toast.makeText(requireContext(), "Face data & consent reset.", Toast.LENGTH_SHORT).show();
                return true;
            });
        }
    }
}