package server;

import javax.crypto.*;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.util.Base64;



class Encryption {
    // Constants used in the password storage process
    private static final String AB = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final int USER_TOKEN_LENGTH = 22;
    static SecureRandom rnd;
    private static final String HASHING_ALGORITHM = "SHA-256";

    // Constants used in the password transmission
    private static final String SECRET_PASSWORD = "OurGraderIsTheBest";
    private static final String SECRET_SALT = "JustKidding";
    // Initialization vector used by both client and server
    private static final byte[] iv = { 15, 5, 99, 39, 66, 81, 23, 2, 0, 74, 93, 15, 127, 64, 56, 1 };
    private static final String KEY_DERIVATION_FUNCTION = "PBKDF2WithHmacSHA256";
    private static final String ENCRYPTION_STANDARD = "AES";
    private static final String CIPHER_ALGORITHM = "AES/CFB/NoPadding";


    // PASSWORD STORAGE

    /**
     * Returns a pseudo-random generated string of fixed length
     *
     * @return String with random values of length USER_TOKEN_LENGTH
     * @ see <a href="https://stackoverflow.com/a/157202">Source</a>
     */
    public static String generateRandomString(){
        rnd = new SecureRandom();
        StringBuilder sb = new StringBuilder(USER_TOKEN_LENGTH);
        for(int i = 0; i < USER_TOKEN_LENGTH; i++)
            sb.append(AB.charAt(rnd.nextInt(AB.length())));
        return sb.toString();
    }

    /**
     * Hashes a given input using the algorithm HASHING_ALGORITHM
     *
     * @param input String to be hashed
     * @return      byte[] obtained after the hashing process
     * @see <a href="https://www.geeksforgeeks.org/sha-256-hash-in-java/">Source</a>
     */
    public static byte[] getSHA(String input) throws NoSuchAlgorithmException {
        // Static getInstance method is called with hashing SHA
        MessageDigest md = MessageDigest.getInstance(HASHING_ALGORITHM);

        return md.digest(input.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Converts the array of bytes containing the hash value into a String
     *
     * @param hash byte[]
     * @return     String with the hashed value
     * @see <a href="https://www.geeksforgeeks.org/sha-256-hash-in-java/">Source</a>
     */
    public static String toHexString(byte[] hash) {
        // Convert byte array into signum representation
        BigInteger number = new BigInteger(1, hash);

        // Convert message digest into hex value
        StringBuilder hexString = new StringBuilder(number.toString(16));

        // Pad with leading zeros
        while (hexString.length() < 64)
        {
            hexString.insert(0, '0');
        }

        return hexString.toString();
    }

    /**
     * Hashes a given String input
     *
     * @param input String containing the content to be hashed
     * @return      String with the hash value if no exceptions were found,
     *              null otherwise
     */
    public static String secureHash(String input) {
        try {
            return toHexString(getSHA(input));
        }
        catch (NoSuchAlgorithmException e) {
            return null;
        }
    }

    // PASSWORD TRANSMISSION

    /**
     * Generates one AES secret key using a secret password and salt
     *
     * @return SecretKey object containing the AES key
     * @see <a href="https://www.baeldung.com/java-aes-encryption-decryption">Source</a>
     */
    private static SecretKey getKeyFromPassword() throws NoSuchAlgorithmException, InvalidKeySpecException {

        SecretKeyFactory factory = SecretKeyFactory.getInstance(KEY_DERIVATION_FUNCTION);
        KeySpec spec = new PBEKeySpec(SECRET_PASSWORD.toCharArray(), SECRET_SALT.getBytes(), 65536, 256);
        return new SecretKeySpec(factory.generateSecret(spec).getEncoded(), ENCRYPTION_STANDARD);
    }

    /**
     * Converts an array of Bytes into a IvParameterSpec object
     *
     * @return IvParameterSpec object with the initialization vector
     */
    private static IvParameterSpec generateIv() {
        return new IvParameterSpec(iv);
    }

    /**
     * Decrypts cypher text using a given key and initialization vector
     *
     * @param cipherText String with the content to be decrypted
     * @param key   Key to be used for decrypting the input
     * @param iv    IvParameterSpec object that contains the initialization vector to be used in the decrypting process
     * @return      String with plain text
     * @see <a href="https://www.baeldung.com/java-aes-encryption-decryption">Source</a>
     */
    public static String decrypt(String cipherText, SecretKey key, IvParameterSpec iv)
            throws NoSuchPaddingException, NoSuchAlgorithmException, InvalidAlgorithmParameterException,
            InvalidKeyException, BadPaddingException, IllegalBlockSizeException {

        Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, key, iv);
        byte[] plainText = cipher.doFinal(Base64.getDecoder().decode(cipherText));
        return new String(plainText);
    }

    /**
     * Wrapper method that, after having generated the key and iv, calls decrypt(cipherText, key, ivParameterSpec)
     * to obtain the plain text
     *
     * @param cipherText String with the content to be decrypted
     * @return           String with the plain text if no exception is found, null otherwise
     */
    public static String decryptCypherText(String cipherText) {

        String plainText;
        try{
            SecretKeySpec key = (SecretKeySpec) getKeyFromPassword();
            IvParameterSpec ivParameterSpec = generateIv();
            plainText = decrypt(cipherText, key, ivParameterSpec);
        }
        catch(Exception e){
            plainText = null;
        }
        return plainText;
    }
}
