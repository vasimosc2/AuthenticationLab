package client;

import javax.crypto.*;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.util.Base64;

public class Encryption {
    private static final String SECRET_PASSWORD = "OurGraderIsTheBest";
    private static final String SECRET_SALT = "JustKidding";

    // Initialization vector used by both client and server
    private static final byte[] iv = { 15, 5, 99, 39, 66, 81, 23, 2, 0, 74, 93, 15, 127, 64, 56, 1 };
    private static final String KEY_DERIVATION_FUNCTION = "PBKDF2WithHmacSHA256";
    private static final String ENCRYPTION_STANDARD = "AES";
    private static final String CIPHER_ALGORITHM = "AES/CFB/NoPadding";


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
     * Encrypts plain text using a given key and initialization vector
     *
     * @param input String with the content to be encrypted
     * @param key   Key to be used for encrypting the input
     * @param iv    IvParameterSpec object that contains the initialization vector to be used in the encrypting process
     * @return      String with cypher text
     * @see <a href="https://www.baeldung.com/java-aes-encryption-decryption">Source</a>
     */
    private static String encrypt(String input, SecretKey key, IvParameterSpec iv)
            throws NoSuchPaddingException, NoSuchAlgorithmException, InvalidAlgorithmParameterException,
            InvalidKeyException, BadPaddingException, IllegalBlockSizeException {

        Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, key, iv);
        byte[] cipherText = cipher.doFinal(input.getBytes());
        return Base64.getEncoder().encodeToString(cipherText);
    }

    /**
     * Wrapper method that, after having generated the key and iv, calls encrypt(input, key, ivParameterSpec)
     * to obtain the cypher text
     *
     * @param input String with the content to be encrypted
     * @return      String with the cypher text if no exception is found, null otherwise
     */
    public static String encryptString(String input) {

        String cypherText;
        try{
            SecretKeySpec key = (SecretKeySpec) getKeyFromPassword();
            IvParameterSpec ivParameterSpec = generateIv();
            cypherText = encrypt(input, key, ivParameterSpec);
        }
        catch(Exception e){
            cypherText = null;
        }
        return cypherText;
    }

}
