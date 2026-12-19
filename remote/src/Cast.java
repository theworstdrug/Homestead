package com.homestead.launcher;

import android.app.*;
import android.content.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.view.Surface;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;

public class Cast extends Service {
    static volatile boolean active;
    volatile boolean done;
    volatile Socket socket;
    MediaProjection projection;
    public IBinder onBind(Intent i){return null;}
    public int onStartCommand(Intent i,int flags,int id){
        if(projection!=null)return START_NOT_STICKY;
        active=true;
        Notification.Builder b;
        if(Build.VERSION.SDK_INT>=26){
            getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("relay","Screen sharing",NotificationManager.IMPORTANCE_LOW));
            b=new Notification.Builder(this,"relay");
        }else b=new Notification.Builder(this);
        startForeground(1,b.setContentTitle("Sharing screen with Fire TV")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Remote.class),
                PendingIntent.FLAG_IMMUTABLE)).build());
        try{
            projection=getSystemService(MediaProjectionManager.class)
                .getMediaProjection(Activity.RESULT_OK,(Intent)i.getParcelableExtra("grant"));
            projection.registerCallback(new MediaProjection.Callback(){
                public void onStop(){stopSelf();}
            },new Handler(getMainLooper()));
            new Thread(()->stream(i)).start();
        }catch(Exception e){fail(e);stopSelf();}
        return START_NOT_STICKY;
    }
    void fail(Exception e){
        if(!done)new Handler(getMainLooper()).post(()->android.widget.Toast.makeText(this,
            "Sharing ended • "+e,android.widget.Toast.LENGTH_LONG).show());
    }
    void stream(Intent i){
        MediaCodec codec=null;
        Surface surface=null;
        VirtualDisplay display=null;
        try{
            Wire wire=new Wire(i.getStringExtra("key"));
            for(int tries=0;!done;tries++){
                socket=new Socket();
                try{
                    socket.connect(new InetSocketAddress(i.getStringExtra("host"),Wire.PORT),700);
                    break;
                }catch(IOException e){
                    socket.close();
                    if(tries>=15)throw e;
                    Thread.sleep(300);
                }
            }
            if(done)return;
            socket.setTcpNoDelay(true);
            socket.setSendBufferSize(128*1024);
            DataOutputStream out=new DataOutputStream(socket.getOutputStream());
            MediaFormat f=MediaFormat.createVideoFormat("video/avc",Wire.WIDTH,Wire.HEIGHT);
            f.setInteger(MediaFormat.KEY_BIT_RATE,4500000);
            f.setInteger(MediaFormat.KEY_FRAME_RATE,30);
            if(Build.VERSION.SDK_INT>=29)f.setFloat(MediaFormat.KEY_MAX_FPS_TO_ENCODER,30f);
            f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);
            f.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
            f.setLong("repeat-previous-frame-after",300000);
            codec=MediaCodec.createEncoderByType("video/avc");
            codec.configure(f,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);
            surface=codec.createInputSurface();
            codec.start();
            display=projection.createVirtualDisplay("Relay",Wire.WIDTH,Wire.HEIGHT,
                getResources().getDisplayMetrics().densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                surface,null,null);
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            while(!done){
                int index=codec.dequeueOutputBuffer(info,100000);
                if(index<0)continue;
                ByteBuffer buf=codec.getOutputBuffer(index);
                if(info.size>0){
                    byte[] frame=new byte[info.size+1];
                    frame[0]=(byte)(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG);
                    buf.get(frame,1,info.size);
                    wire.send(out,frame);
                }
                codec.releaseOutputBuffer(index,false);
            }
        }catch(Exception e){fail(e);}
        finally{
            if(display!=null)display.release();
            if(surface!=null)surface.release();
            if(codec!=null)codec.release();
            disconnect();
            stopSelf();
        }
    }
    void disconnect(){try{if(socket!=null)socket.close();}catch(IOException ignored){}}
    public void onDestroy(){
        active=false;
        done=true;
        disconnect();
        if(projection!=null)projection.stop();
        super.onDestroy();
    }
}
