package com.homestead.launcher;

import android.app.Activity;
import android.media.*;
import android.os.*;
import android.view.*;
import java.io.*;
import java.net.*;

public class Screen extends Activity implements SurfaceHolder.Callback {
    volatile ServerSocket listener;
    volatile Socket client;
    volatile boolean stopped;
    public void onCreate(Bundle state){
        super.onCreate(state);
        if(state!=null){finish();return;}
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_FULLSCREEN);
        SurfaceView view=new SurfaceView(this);
        view.getHolder().addCallback(this);
        setContentView(view);
    }
    public void surfaceChanged(SurfaceHolder h,int format,int w,int height){}
    public void surfaceCreated(SurfaceHolder h){new Thread(()->receive(h.getSurface())).start();}
    void receive(Surface surface){
        MediaCodec decoder=null;
        try{
            Wire wire=new Wire(getIntent().getStringExtra("key"));
            listener=new ServerSocket(Wire.PORT);
            listener.setSoTimeout(20000);
            if(stopped)return;
            client=listener.accept();
            listener.close();
            client.setSoTimeout(15000);
            DataInputStream in=new DataInputStream(new BufferedInputStream(client.getInputStream()));
            decoder=MediaCodec.createDecoderByType("video/avc");
            decoder.configure(MediaFormat.createVideoFormat("video/avc",Wire.WIDTH,Wire.HEIGHT),surface,null,0);
            decoder.start();
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            while(!stopped){
                byte[] frame=wire.read(in);
                int index;
                do{
                    int output;
                    while((output=decoder.dequeueOutputBuffer(info,0))>=0)
                        decoder.releaseOutputBuffer(output,true);
                    index=decoder.dequeueInputBuffer(10000);
                }while(index<0 && !stopped);
                if(stopped)return;
                decoder.getInputBuffer(index).put(frame,1,frame.length-1);
                decoder.queueInputBuffer(index,0,frame.length-1,System.nanoTime()/1000,frame[0]);
            }
        }catch(Exception e){if(!stopped)android.util.Log.i("Relay","Session ended",e);}
        finally{
            close();
            if(decoder!=null)decoder.release();
            runOnUiThread(this::finish);
        }
    }
    void close(){
        stopped=true;
        try{if(listener!=null)listener.close();}catch(IOException ignored){}
        try{if(client!=null)client.close();}catch(IOException ignored){}
    }
    public void surfaceDestroyed(SurfaceHolder h){close();}
    protected void onStop(){close();finish();super.onStop();}
}
