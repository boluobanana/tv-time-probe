package com.example.tvtimeprobe;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PinCrypto {
    public static String salt() {
        byte[] bytes=new byte[16];new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
    public static String hash(String pin,String salt) {
        PBEKeySpec spec=new PBEKeySpec(pin.toCharArray(),Base64.getDecoder().decode(salt),60000,256);
        try {return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());}
        catch(Exception e) {throw new IllegalStateException(e);}
        finally {spec.clearPassword();}
    }
    public static boolean verify(String pin,String salt,String expected) {
        return MessageDigest.isEqual(hash(pin,salt).getBytes(java.nio.charset.StandardCharsets.US_ASCII),
            expected.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }
}
