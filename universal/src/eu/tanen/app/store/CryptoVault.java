package eu.tanen.app.store;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.KeyPairGeneratorSpec;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import java.math.BigInteger;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.util.Calendar;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.security.auth.x500.X500Principal;

/**
 * Hardware-backed local encryption helper using AndroidKeyStore + AES-256-GCM.
 *  - API 23+: Non-exportable AES-256 GCM key stored directly in AndroidKeyStore.
 *  - API 21-22: Random 256-bit AES key wrapped with a 2048-bit RSA keypair in AndroidKeyStore.
 */
public final class CryptoVault {
    private static final String TAG = "TanenVault";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String AES_ALIAS = "tanen_master_aes_v1";
    private static final String RSA_ALIAS = "tanen_wrap_rsa_v1";
    private static final String VAULT_PREFS = "tanen_vault_meta";
    private static final String WRAPPED_KEY_PREF = "wrapped_aes_v1";
    private static final String PREFIX = "enc1:";
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;

    private static SecretKey cachedAesKey;

    private CryptoVault() {}

    public static synchronized String encrypt(Context ctx, String plaintext) {
        if (plaintext == null || plaintext.length() == 0) return "";
        try {
            SecretKey key = getOrCreateAesKey(ctx.getApplicationContext());
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            byte[] iv = new byte[GCM_IV_BYTES];
            if (Build.VERSION.SDK_INT >= 23) {
                cipher.init(Cipher.ENCRYPT_MODE, key);
                iv = cipher.getIV();
            } else {
                new SecureRandom().nextBytes(iv);
                cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            }
            byte[] cipherBytes = cipher.doFinal(plaintext.getBytes("UTF-8"));
            byte[] combined = new byte[iv.length + cipherBytes.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(cipherBytes, 0, combined, iv.length, cipherBytes.length);
            return PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP);
        } catch (Throwable t) {
            Log.e(TAG, "Encrypt failed: " + t.getClass().getSimpleName());
            return "";
        }
    }

    public static synchronized String decrypt(Context ctx, String encoded) {
        if (encoded == null || encoded.length() == 0) return "";
        if (!encoded.startsWith(PREFIX)) return "";
        try {
            byte[] combined = Base64.decode(encoded.substring(PREFIX.length()), Base64.NO_WRAP);
            if (combined.length <= GCM_IV_BYTES) return "";
            byte[] iv = new byte[GCM_IV_BYTES];
            byte[] cipherBytes = new byte[combined.length - GCM_IV_BYTES];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_BYTES);
            System.arraycopy(combined, GCM_IV_BYTES, cipherBytes, 0, cipherBytes.length);

            SecretKey key = getOrCreateAesKey(ctx.getApplicationContext());
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plain = cipher.doFinal(cipherBytes);
            return new String(plain, "UTF-8");
        } catch (Throwable t) {
            Log.w(TAG, "Decrypt failed: " + t.getClass().getSimpleName());
            return "";
        }
    }

    private static SecretKey getOrCreateAesKey(Context ctx) throws Exception {
        if (cachedAesKey != null) return cachedAesKey;
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);
        if (Build.VERSION.SDK_INT >= 23) {
            cachedAesKey = Api23KeyHelper.getOrCreate(ks);
            return cachedAesKey;
        }
        cachedAesKey = Api21RsaHelper.getOrCreate(ctx, ks);
        return cachedAesKey;
    }

    private static final class Api23KeyHelper {
        static SecretKey getOrCreate(KeyStore ks) throws Exception {
            if (ks.containsAlias(AES_ALIAS)) {
                KeyStore.Entry entry = ks.getEntry(AES_ALIAS, null);
                if (entry instanceof KeyStore.SecretKeyEntry) {
                    return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
                }
            }
            KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
            kg.init(new KeyGenParameterSpec.Builder(
                    AES_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build());
            return kg.generateKey();
        }
    }

    @SuppressWarnings("deprecation")
    private static final class Api21RsaHelper {
        static SecretKey getOrCreate(Context ctx, KeyStore ks) throws Exception {
            if (!ks.containsAlias(RSA_ALIAS)) {
                Calendar start = Calendar.getInstance();
                Calendar end = Calendar.getInstance();
                end.add(Calendar.YEAR, 30);
                KeyPairGeneratorSpec spec = new KeyPairGeneratorSpec.Builder(ctx)
                        .setAlias(RSA_ALIAS)
                        .setSubject(new X500Principal("CN=TanenVault"))
                        .setSerialNumber(BigInteger.ONE)
                        .setStartDate(start.getTime())
                        .setEndDate(end.getTime())
                        .setKeySize(2048)
                        .build();
                KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA", ANDROID_KEYSTORE);
                kpg.initialize(spec);
                kpg.generateKeyPair();
            }
            SharedPreferences meta = ctx.getSharedPreferences(VAULT_PREFS, Context.MODE_PRIVATE);
            String wrappedB64 = meta.getString(WRAPPED_KEY_PREF, "");
            if (wrappedB64.length() > 0) {
                PrivateKey priv = (PrivateKey) ks.getKey(RSA_ALIAS, null);
                Cipher rsa = Cipher.getInstance("RSA/ECB/PKCS1Padding");
                rsa.init(Cipher.DECRYPT_MODE, priv);
                byte[] rawAes = rsa.doFinal(Base64.decode(wrappedB64, Base64.NO_WRAP));
                return new SecretKeySpec(rawAes, "AES");
            }
            byte[] rawAes = new byte[32];
            new SecureRandom().nextBytes(rawAes);
            PublicKey pub = ks.getCertificate(RSA_ALIAS).getPublicKey();
            Cipher rsa = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            rsa.init(Cipher.ENCRYPT_MODE, pub);
            byte[] wrapped = rsa.doFinal(rawAes);
            meta.edit().putString(WRAPPED_KEY_PREF, Base64.encodeToString(wrapped, Base64.NO_WRAP)).apply();
            return new SecretKeySpec(rawAes, "AES");
        }
    }
}
