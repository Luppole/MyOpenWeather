package com.example.weatherapptutorial;

import android.text.Editable;
import android.text.TextWatcher;

/** A text listener for code that only cares about the new text. */
interface AfterTyping extends TextWatcher {
    @Override
    void afterTextChanged(Editable text);

    @Override
    default void beforeTextChanged(CharSequence text, int start, int count, int after) {
    }

    @Override
    default void onTextChanged(CharSequence text, int start, int before, int count) {
    }
}
