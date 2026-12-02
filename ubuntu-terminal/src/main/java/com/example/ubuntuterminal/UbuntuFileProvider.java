package com.example.ubuntuterminal;

/** Separate provider class so Android manifest merging does not combine it with the host provider. */
public final class UbuntuFileProvider extends androidx.core.content.FileProvider {
}
