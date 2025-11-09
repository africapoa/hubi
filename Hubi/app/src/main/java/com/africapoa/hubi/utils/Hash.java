package com.africapoa.hubi.utils;

import android.util.Base64;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.security.MessageDigest;

/**
 * This class is here  just in case there is a need for hashing
 */

public class Hash {

    public static final String MD5="MD5",SHA1="SHA-1",SHA256="SHA-256",SHA512="SHA-512";


    public static byte[] checksum(byte[] input,String name){
        try (InputStream in = new ByteArrayInputStream(input)) { return checksum(in,name);}
        catch (Exception e){return new byte[0];}
    }
    public static byte[] checksum(InputStream in,String name){
        try{
            MessageDigest digest = MessageDigest.getInstance(name);
            byte[] block = new byte[4096];
            int length;
            while ((length = in.read(block)) > 0) { digest.update(block, 0, length);}
            return digest.digest();
        } catch (Exception e) { e.printStackTrace(); }
        return new byte[0];
    }
    public static String hexChecksum(byte[] input,String name){return bytesToHex(checksum(input,name));}
    public static String hexChecksum(InputStream input,String name){return bytesToHex(checksum(input,name));}

    public static String base64Checksum(byte[] input,String name){ return Base64.encodeToString(checksum(input,name),Base64.DEFAULT);}
    public static String base64Checksum(InputStream input,String name){ return Base64.encodeToString(checksum(input,name),Base64.DEFAULT);}

    private final static char[] hexArray = "0123456789abcdef".toCharArray();
    private static String bytesToHex(byte[] bytes) {
        char[] hexChars = new char[bytes.length * 2];
            for ( int j = 0; j < bytes.length; j++ ) {
                int v = bytes[j] & 0xFF;
                hexChars[j * 2] = hexArray[v >>> 4];
                hexChars[j * 2 + 1] = hexArray[v & 0x0F];
            }
        return new String(hexChars);
}
public static void main(String...a){
        base64Checksum("mambo".getBytes(),Hash.MD5);
}
}
