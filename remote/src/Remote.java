package com.homestead.launcher;

import android.app.Activity;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.media.projection.MediaProjectionManager;
import java.net.InetAddress;
import java.util.concurrent.*;

public class Remote extends Activity {
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    AdbConnection adb;
    volatile String connected;
    String pending;
    TextView status;
    EditText ip;
    Nearby nearby;
    LinearLayout devices;
    TextView heading;
    String selected="";
    boolean choosing=true;

    protected void onStart(){
        super.onStart();
        discover();
    }
    protected void onStop(){
        nearby.stop();
        super.onStop();
    }
    void discover(){
        if(nearby!=null)nearby.stop();
        devices.removeAllViews();
        heading.setText("Looking for TVs on your Wi-Fi…");
        nearby=new Nearby(getSystemService(android.net.nsd.NsdManager.class),new Nearby.Listener(){
            public void unavailable(){heading.setText("Discovery unavailable • try Manual");}
            public void lost(String name){
                View v=devices.findViewWithTag(name);
                if(v!=null)devices.removeView(v);
                if(devices.getChildCount()==0)heading.setText("Looking for TVs on your Wi-Fi…");
            }
            public void found(String name,String id,String address){
                lost(name);
                heading.setText("Choose a TV");
                Button tv=ui.key(name,"Connect",ui.accent,ui.onAccent);
                tv.setPadding(dp(8),dp(8),dp(8),dp(8));
                tv.setTag(name);
                LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
                params.bottomMargin=dp(6);
                devices.addView(tv,params);
                tv.setOnClickListener(v->{
                    choosing=false;
                    selected=id;
                    tvName=name.split(" • ")[0];
                    ip.setVisibility(View.GONE);
                    ip.setText(address);
                    press("Connect");
                });
                if(choosing && id.equals(getPreferences(0).getString("tv","")))tv.performClick();
            }
        });
        nearby.start();
    }
    Console ui;
    String tvName="Fire TV";
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    void show(String s){runOnUiThread(()->status.setText(s));}

    public void onCreate(Bundle b){
        super.onCreate(b);
        ui=new Console(this);
    }
    protected void onResume(){
        super.onResume();
        ui.share.setText(Cast.active?"Stop":"Mirror");
    }
    public void onBackPressed(){
        if(ui.picker.isShown() && connected!=null && connected.equals(ip.getText().toString().trim())){
            ui.choose(false);
            ui.title.setText(tvName);
        }else super.onBackPressed();
    }
    void checkUpdates(){
        show("Checking GitHub…");
        worker.execute(()->{
            String repo="https://github.com/theworstdrug/Homestead";
            java.net.HttpURLConnection c=null;
            try{
                c=(java.net.HttpURLConnection)new java.net.URL(
                    "https://api.github.com/repos/theworstdrug/Homestead/releases/latest").openConnection();
                c.setConnectTimeout(6000);
                c.setReadTimeout(6000);
                org.json.JSONArray assets;
                try(java.util.Scanner in=new java.util.Scanner(c.getInputStream(),"UTF-8")){
                    assets=new org.json.JSONObject(in.useDelimiter("\\A").next()).getJSONArray("assets");
                }
                int installed=getPackageManager().getPackageInfo(getPackageName(),0).versionCode;
                for(int i=0;i<assets.length();i++){
                    String name=assets.getJSONObject(i).getString("name");
                    if(name.matches("Relay-[0-9]+[.]zip") &&
                       Integer.parseInt(name.substring(6,name.length()-4))>installed){
                        runOnUiThread(()->{
                            if(isFinishing() || isDestroyed())return;
                            show("Update available");
                            new android.app.AlertDialog.Builder(this).setTitle("Update Relay")
                                .setMessage("Download "+name+", extract it and open Relay.apk.")
                                .setPositiveButton("Open release",(d,w)->{
                                    Intent open=new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(repo+"/releases/latest"));
                                    try{startActivity(open);}catch(ActivityNotFoundException e){show(repo+"/releases/latest");}
                                }).setNegativeButton("Later",null).show();
                        });
                        return;
                    }
                }
                show("No newer Relay package found");
            }catch(Exception e){show("Could not check GitHub");}
            finally{if(c!=null)c.disconnect();}
        });
    }
    void press(String label){
        if(label.equals("Share")){
            press(Cast.active || "Stop".contentEquals(ui.share.getText())?"Stop":"Mirror");
            return;
        }
        if(label.equals("TVs")){
            choosing=false;
            ui.choose(true);
            discover();
            return;
        }
        if(label.equals("More")){
            android.app.AlertDialog menu=new android.app.AlertDialog.Builder(this)
                .setItems(new String[]{"TV settings","Check for updates","Reconnect"},
                    (d,i)->press(new String[]{"Settings","Updates","Connect"}[i])).create();
            menu.getWindow().setGravity(Gravity.BOTTOM);
            menu.show();
            return;
        }
        if(label.equals("Refresh")){choosing=true;discover();return;}
        if(label.equals("Manual")){
            choosing=false;
            selected="";
            ip.setVisibility(View.VISIBLE);
            ip.requestFocus();
            ip.selectAll();
            show("Enter the TV address and tap Connect");
            return;
        }
        if(label.equals("Updates")){checkUpdates();return;}
        if(label.equals("Stop")){
            stopService(new Intent(this,Cast.class));
            ui.share.setText("Mirror");
            show("Mirroring stopped");
            return;
        }
        if(label.equals("Mirror") && Cast.active){
            show("Tap Stop before starting another share");return;
        }
        if(ip.getVisibility()==View.GONE && selected.isEmpty()){
            if(label.equals("Connect") && devices.getChildCount()==1){
                devices.getChildAt(0).performClick();return;
            }
            show("Choose a nearby TV or tap Manual");return;
        }
        String device=selected;
        String host=ip.getText().toString().trim();
        if(!android.util.Patterns.IP_ADDRESS.matcher(host).matches() || host.contains(":")){
            show("Enter the TV’s IPv4 address");return;
        }

        worker.execute(()->{
            try{
                if(adb==null || !host.equals(connected) || !adb.isAlive()){
                    close();
                    show("Connecting…");
                    AdbConnection.setOverrideHost(InetAddress.getByName(host));
                    adb=AdbConnection.open(this,AdbCrypto.load(this),fp->show("Approve on TV • "+fp));
                    connected=host;
                }
                if(label.equals("Mirror")){
                    runOnUiThread(()->{
                        pending=host;
                        startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(),1);
                    });
                    return;
                }
                execute(Keys.command(label));
                getPreferences(0).edit().putString("ip",host).putString("tv",device).apply();
                if(label.equals("Connect"))runOnUiThread(()->{
                    if(!host.equals(ip.getText().toString().trim()))return;
                    if(device.isEmpty())tvName="Fire TV";
                    ui.choose(false);
                    ui.title.setText(tvName);
                    show("Connected");
                });
            }catch(Exception e){close();show("Connection failed • "+e.getMessage());}
        });
    }
    void execute(String cmd)throws Exception{
        AdbConnection.Result r=adb.shell(cmd);
        if(!r.ok()||r.output.contains("Error")||r.output.contains("Exception"))
            throw new java.io.IOException(r.toString());
    }
    protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("host",pending);}
    protected void onRestoreInstanceState(Bundle b){super.onRestoreInstanceState(b);pending=b.getString("host");}
    protected void onActivityResult(int request,int result,Intent data){
        if(result!=RESULT_OK){show("Sharing cancelled");return;}
        String host=pending;
        worker.execute(()->{
            try{
                if(adb==null || !connected.equals(host)){show("Reconnect and tap Mirror again");return;}
                String key=Wire.key();
                execute("am start -n com.homestead.launcher/.Screen --es key "+key);
                runOnUiThread(()->{
                    Intent i=new Intent(this,Cast.class).putExtra("host",host).putExtra("key",key).putExtra("grant",data);
                    if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);
                    ui.share.setText("Stop");
                    show("Sharing screen • tap Stop to end");
                });
            }catch(Exception e){show("Receiver failed • "+e.getMessage());}
        });
    }
    void close(){if(adb!=null)adb.closeQuietly();adb=null;}
    protected void onDestroy(){worker.execute(this::close);worker.shutdown();super.onDestroy();}
}
