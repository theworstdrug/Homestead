package com.homestead.launcher;

import java.io.*;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.spec.*;

final class Wire {
    static final int PORT=39841, WIDTH=1280, HEIGHT=720;
    static String key(){
        byte[] bytes=new byte[16];
        new SecureRandom().nextBytes(bytes);
        StringBuilder s=new StringBuilder();
        for(byte b:bytes)s.append(String.format("%02x",b&255));
        return s.toString();
    }
    private final SecretKeySpec secret;
    private long counter;
    Wire(String key){
        if(!key.matches("[0-9a-f]{32}"))throw new IllegalArgumentException();
        byte[] bytes=new byte[16];
        for(int i=0;i<16;i++)bytes[i]=(byte)Integer.parseInt(key.substring(i*2,i*2+2),16);
        secret=new SecretKeySpec(bytes,"AES");
    }
    private byte[] crypt(int mode,byte[] data)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        byte[] iv=ByteBuffer.allocate(12).putInt(1).putLong(counter++).array();
        c.init(mode,secret,new GCMParameterSpec(128,iv));
        return c.doFinal(data);
    }
    void send(DataOutputStream out,byte[] frame)throws Exception{
        byte[] bytes=crypt(Cipher.ENCRYPT_MODE,frame);
        out.writeInt(bytes.length);
        out.write(bytes);
    }
    byte[] read(DataInputStream in)throws Exception{
        int n=in.readInt();
        if(n<17 || n>4194304)throw new IOException("Invalid frame size");
        byte[] bytes=new byte[n];
        in.readFully(bytes);
        return crypt(Cipher.DECRYPT_MODE,bytes);
    }
}
