package me.aap.fermata.auto;

import android.view.Surface;

interface IHomeAssistantDisplay {
    int attach(in Surface surface, int width, int height, int dpi) = 0;
    void tap(float x, float y) = 1;
    void back() = 2;
    void close() = 3;
    void showLauncher() = 4;
    void scroll(float anchorX, float dx, float dy) = 5;
    void destroy() = 16777114;
}
