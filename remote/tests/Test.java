package com.homestead.launcher;

import java.io.*;
import java.util.*;
import javax.crypto.AEADBadTagException;

public class Test {
    static DataInputStream input(byte[] b){return new DataInputStream(new ByteArrayInputStream(b));}
    public static void main(String[] args)throws Exception{
        assert Keys.command("Home").equals("am start -n com.homestead.launcher/.MainActivity");
        assert Keys.command("OK").equals("input keyevent 23");
        assert Keys.command("Back").equals("input keyevent 4");
        assert Keys.command("Play / II").equals("input keyevent 85");
        try{Keys.command("unknown");throw new AssertionError();}catch(IllegalArgumentException expected){}
        String key=Wire.key();
        Wire tx=new Wire(key),rx=new Wire(key);
        Random random=new Random(42);
        for(int n:new int[]{2,64,31000,560000}){
            byte[] frame=new byte[n];
            random.nextBytes(frame);
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            tx.send(new DataOutputStream(bytes),frame);
            assert Arrays.equals(rx.read(input(bytes.toByteArray())),frame);
            if(n==2){
                byte[] bad=bytes.toByteArray();
                bad[5]^=1;
                try{new Wire(key).read(input(bad));throw new AssertionError();}
                catch(AEADBadTagException expected){}
                try{rx.read(input(bytes.toByteArray()));throw new AssertionError();}
                catch(AEADBadTagException expected){}
                // Recreate the receiver at frame 1 after the intentional sequence error.
                rx=new Wire(key);
                rx.read(input(bytes.toByteArray()));
            }
        }
        try{rx.read(input(new byte[]{127,0,0,0}));throw new AssertionError();}
        catch(IOException expected){}
        System.out.println("Key mapping and frame tests passed");
    }
}
