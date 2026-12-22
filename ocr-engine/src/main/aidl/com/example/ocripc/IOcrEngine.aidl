package com.example.ocripc;
import android.os.ParcelFileDescriptor;
interface IOcrEngine {
    String recognize(in ParcelFileDescriptor image, in ParcelFileDescriptor model, String language);
}
