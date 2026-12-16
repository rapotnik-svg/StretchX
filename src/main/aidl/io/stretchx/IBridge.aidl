package io.stretchx;
import android.view.MotionEvent;
interface IBridge {
 String launch(int screen, String component) = 0;
 String touch(in MotionEvent event) = 1;
 void destroy() = 16777114;
}
