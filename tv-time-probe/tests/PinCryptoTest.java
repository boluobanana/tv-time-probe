import com.example.tvtimeprobe.PinCrypto;

public final class PinCryptoTest {
    public static void main(String[] args) {
        String salt=PinCrypto.salt(),hash=PinCrypto.hash("4836",salt);
        if(!PinCrypto.verify("4836",salt,hash))throw new AssertionError("correct PIN");
        if(PinCrypto.verify("0000",salt,hash))throw new AssertionError("wrong PIN accepted");
        if(hash.equals(PinCrypto.hash("4836",PinCrypto.salt())))throw new AssertionError("salt ineffective");
        System.out.println("PASS: correct PIN, wrong PIN, independent salted verifier");
    }
}
