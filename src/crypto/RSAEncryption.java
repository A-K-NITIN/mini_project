package crypto;

import java.math.BigInteger;
import java.security.SecureRandom;
import java.util.Base64;

public class RSAEncryption {
    private BigInteger n, d, e;
    private int bitLength = 1024;
    private SecureRandom random;

    // Constructor generates new key pair
    public RSAEncryption() {
        random = new SecureRandom();
        generateKeys();
    }

    // Constructor with existing keys
    public RSAEncryption(String publicKey, String privateKey) {
        String[] pubParts = publicKey.split(",");
        String[] privParts = privateKey.split(",");
        
        this.n = new BigInteger(pubParts[0]);
        this.e = new BigInteger(pubParts[1]);
        this.d = new BigInteger(privParts[0]);
    }

    // Generate RSA key pair
    private void generateKeys() {
        BigInteger p = BigInteger.probablePrime(bitLength / 2, random);
        BigInteger q = BigInteger.probablePrime(bitLength / 2, random);
        
        n = p.multiply(q);
        BigInteger phi = (p.subtract(BigInteger.ONE)).multiply(q.subtract(BigInteger.ONE));
        
        e = BigInteger.valueOf(65537); // Common public exponent
        
        while (phi.gcd(e).compareTo(BigInteger.ONE) > 0 && e.compareTo(phi) < 0) {
            e = e.add(BigInteger.ONE);
        }
        
        d = e.modInverse(phi);
    }

    // Encrypt message using public key
    public String encrypt(String message, String publicKey) {
        String[] parts = publicKey.split(",");
        BigInteger n = new BigInteger(parts[0]);
        BigInteger e = new BigInteger(parts[1]);
        
        byte[] bytes = message.getBytes();
        BigInteger plaintext = new BigInteger(bytes);
        BigInteger ciphertext = plaintext.modPow(e, n);
        
        return Base64.getEncoder().encodeToString(ciphertext.toByteArray());
    }

    // Decrypt message using private key
    public String decrypt(String encryptedMessage) {
        try {
            byte[] bytes = Base64.getDecoder().decode(encryptedMessage);
            BigInteger ciphertext = new BigInteger(bytes);
            BigInteger plaintext = ciphertext.modPow(d, n);
            
            return new String(plaintext.toByteArray());
        } catch (Exception e) {
            System.err.println("Decryption error: " + e.getMessage());
            return null;
        }
    }

    // Get public key as string (n,e)
    public String getPublicKey() {
        return n.toString() + "," + e.toString();
    }

    // Get private key as string (d)
    public String getPrivateKey() {
        return d.toString() + "," + n.toString();
    }

    // Get modulus
    public BigInteger getN() {
        return n;
    }

    // Get public exponent
    public BigInteger getE() {
        return e;
    }

    // Get private exponent
    public BigInteger getD() {
        return d;
    }
}