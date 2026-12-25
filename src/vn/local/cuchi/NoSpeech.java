package vn.local.cuchi;

import android.content.Intent;
import android.os.RemoteException;
import android.speech.RecognitionService;
import android.speech.SpeechRecognizer;

/**
 * Placeholder that never listens. At boot the system clears the default assistant unless the default speech service
 * is valid, and this phone has no other one that can be the default.
 */
public class NoSpeech extends RecognitionService {
    @Override protected void onStartListening(Intent i, Callback c) {
        try { c.error(SpeechRecognizer.ERROR_CLIENT); } catch (RemoteException e) { /* caller is gone */ }
    }
    @Override protected void onStopListening(Callback c) { }
    @Override protected void onCancel(Callback c) { }
}
