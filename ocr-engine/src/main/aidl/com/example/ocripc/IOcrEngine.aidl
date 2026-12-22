package com.example.ocripc;
import android.os.ParcelFileDescriptor;
import android.os.Bundle;
interface IOcrEngine {
    String recognize(in ParcelFileDescriptor image, in ParcelFileDescriptor model, String language);
    List<Bundle> recognizeLines(in ParcelFileDescriptor image, in ParcelFileDescriptor model,
        String language, in @nullable ParcelFileDescriptor secondModel, @nullable String secondLanguage);
}
