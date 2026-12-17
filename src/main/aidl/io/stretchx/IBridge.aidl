package io.stretchx;
import android.view.MotionEvent;
interface IBridge {
 String launch(int screen, String component) = 0;
 String touch(in MotionEvent event) = 1;
 String recover(int screen, String packageName) = 2;
 String attachExisting(int screen, String packageName) = 3;
 String back(int screen) = 4;
 void destroy() = 16777114;
}
