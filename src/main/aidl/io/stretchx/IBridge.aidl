package io.stretchx;
import android.view.MotionEvent;
interface IBridge {
 String launch(int screen);
 String touch(in MotionEvent event);
 void destroy() = 16777114;
}
