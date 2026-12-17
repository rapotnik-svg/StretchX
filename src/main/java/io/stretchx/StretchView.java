package io.stretchx;
import android.content.Context;
import android.graphics.SurfaceTexture;
import android.view.*;
import android.opengl.GLSurfaceView;
import static android.opengl.GLES20.*;
import static android.opengl.GLES11Ext.GL_TEXTURE_EXTERNAL_OES;
import javax.microedition.khronos.opengles.GL10;
import javax.microedition.khronos.egl.EGLConfig;
import java.util.concurrent.atomic.AtomicBoolean;

final class StretchView extends GLSurfaceView implements GLSurfaceView.Renderer {
 interface Listener {void ready(Surface surface,int w,int h); void failed(String reason);}
 final Listener listener;
 final AtomicBoolean pending=new AtomicBoolean();
 final float[] matrix=new float[16];
 volatile int sourceWidth,sourceHeight;
 volatile boolean closed;
 volatile Surface surface;
 volatile SurfaceTexture texture;
 int program,tex,uMatrix,uScale,uEdges;
 volatile float scale;
 volatile boolean edges;
 void change(int percent,boolean showEdges){
  scale=100f/percent;edges=showEdges;requestRender();
 }
 boolean frame;
 StretchView(Context context,int percent,Listener l){
  super(context);listener=l;scale=100f/percent;
  setEGLContextClientVersion(3);setPreserveEGLContextOnPause(true);
  setRenderer(this);setRenderMode(RENDERMODE_WHEN_DIRTY);
 }
 synchronized void size(int w,int h){
  sourceWidth=w;sourceHeight=h;
  if(texture!=null)texture.setDefaultBufferSize(w,h);
 }
 static final String V="#version 300 es\n"+
 "out highp vec2 uv;void main(){vec2 p=vec2(float((gl_VertexID<<1)&2),float(gl_VertexID&2));"+
 "uv=p;gl_Position=vec4(p*2.0-1.0,0.,1.);}";
 static final String F="#version 300 es\n#extension GL_OES_EGL_image_external_essl3 : require\n"+
 "precision highp float;uniform lowp samplerExternalOES img;uniform mat4 transform;uniform float k;uniform bool edges;"+
 "in vec2 uv;out vec4 color;void main(){float x=2.*uv.x-1.;float a=abs(x);float z=x*k;"+
 "if(edges && a>.5)z=sign(x)*(.5*k+(a-.5)*(2.-k));"+
 "color=texture(img,(transform*vec4(.5+.5*z,uv.y,0.,1.)).xy);}";
 int shader(int type,String source){
  int sh=glCreateShader(type);glShaderSource(sh,source);glCompileShader(sh);
  int[] ok=new int[1];glGetShaderiv(sh,GL_COMPILE_STATUS,ok,0);
  if(ok[0]==0)throw new IllegalStateException(glGetShaderInfoLog(sh));return sh;
 }
 public void onSurfaceCreated(GL10 unused,EGLConfig config){
  try{
   frame=false;program=glCreateProgram();glAttachShader(program,shader(GL_VERTEX_SHADER,V));
   glAttachShader(program,shader(GL_FRAGMENT_SHADER,F));glLinkProgram(program);
   int[] a=new int[1];glGetProgramiv(program,GL_LINK_STATUS,a,0);
   if(a[0]==0)throw new IllegalStateException(glGetProgramInfoLog(program));
   uScale=glGetUniformLocation(program,"k");uEdges=glGetUniformLocation(program,"edges");uMatrix=glGetUniformLocation(program,"transform");
   glGenTextures(1,a,0);tex=a[0];glBindTexture(GL_TEXTURE_EXTERNAL_OES,tex);
   glTexParameteri(GL_TEXTURE_EXTERNAL_OES,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
   glTexParameteri(GL_TEXTURE_EXTERNAL_OES,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
   glTexParameteri(GL_TEXTURE_EXTERNAL_OES,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
   glTexParameteri(GL_TEXTURE_EXTERNAL_OES,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
   synchronized(this){
    if(closed)return;
    releaseBuffers();pending.set(false);
    texture=new SurfaceTexture(tex);
    texture.setOnFrameAvailableListener(t->{if(t==texture&&!closed){pending.set(true);requestRender();}});
    surface=new Surface(texture);
   }
  }catch(Exception e){post(()->listener.failed("OpenGL: "+e.getMessage()));}
 }
 public synchronized void onSurfaceChanged(GL10 unused,int w,int h){
  if(closed||texture==null)return;
  glViewport(0,0,w,h);texture.setDefaultBufferSize(w,h);
  Surface target=surface;post(()->{if(!closed&&target==surface)listener.ready(target,w,h);});
 }
 public synchronized void onDrawFrame(GL10 unused){
  if(closed||texture==null)return;
  if(pending.getAndSet(false)){texture.updateTexImage();texture.getTransformMatrix(matrix);frame=true;}
  if(!frame){glClear(GL_COLOR_BUFFER_BIT);return;}
  glUseProgram(program);glBindTexture(GL_TEXTURE_EXTERNAL_OES,tex);
  glUniform1f(uScale,scale);glUniform1i(uEdges,edges?1:0);
  glUniformMatrix4fv(uMatrix,1,false,matrix,0);glDrawArrays(GL_TRIANGLES,0,3);
 }
 void releaseBuffers(){
  if(surface!=null)surface.release();
  if(texture!=null){texture.setOnFrameAvailableListener(null);texture.release();}
  surface=null;texture=null;
 }
 synchronized void finishSession(){closed=true;releaseBuffers();}
 MotionEvent map(MotionEvent e){
  float k=scale;
  if(!edges){
   MotionEvent result=MotionEvent.obtain(e);
   android.graphics.Matrix m=new android.graphics.Matrix();
   m.setScale(k*sourceWidth/getWidth(),sourceHeight/(float)getHeight());
   m.postTranslate(sourceWidth*(1-k)*.5f,0);result.transform(m);return result;
  }
  int n=e.getPointerCount();
  MotionEvent.PointerCoords[] c=new MotionEvent.PointerCoords[n];
  MotionEvent.PointerProperties[] props=new MotionEvent.PointerProperties[n];
  for(int i=0;i<n;i++){
   props[i]=new MotionEvent.PointerProperties();e.getPointerProperties(i,props[i]);
   c[i]=new MotionEvent.PointerCoords();e.getPointerCoords(i,c[i]);
   float x=2*c[i].x/getWidth()-1,a=Math.abs(x);
   float z=a<=.5f?x*k:Math.signum(x)*(.5f*k+(a-.5f)*(2-k));
   c[i].x=(.5f+.5f*z)*sourceWidth;c[i].y*=sourceHeight/(float)getHeight();
  }
  return MotionEvent.obtain(e.getDownTime(),e.getEventTime(),e.getAction(),n,props,c,e.getMetaState(),e.getButtonState(),e.getXPrecision(),e.getYPrecision(),e.getDeviceId(),e.getEdgeFlags(),e.getSource(),e.getFlags());
 }
}
