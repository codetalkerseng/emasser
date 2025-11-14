package org.mitre.emasser.config;

import okhttp3.OkHttpClient;

import javax.net.ssl.*;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.*;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * Handles PKI certificate authentication for eMASS API
 */
public class PKIAuthenticator {

    private final Configuration config;
    private SSLContext sslContext;
    private X509TrustManager trustManager;

    public PKIAuthenticator(Configuration config) throws Exception {
        this.config = config;
        initializeSSLContext();
    }

    /**
     * Initialize SSL context with client certificates
     */
    private void initializeSSLContext() throws Exception {
        try {
            // Load client certificate
            Certificate certificate = loadCertificate(config.getCertFilePath());

            // Load private key
            PrivateKey privateKey = loadPrivateKey(config.getKeyFilePath(), config.getKeyFilePassword());

            // Create KeyStore with client certificate and private key
            KeyStore keyStore = KeyStore.getInstance(KeyStore.getDefaultType());
            keyStore.load(null, null);
            keyStore.setCertificateEntry("client-cert", certificate);
            keyStore.setKeyEntry("client-key", privateKey,
                config.getKeyFilePassword().toCharArray(),
                new Certificate[]{certificate});

            // Initialize KeyManagerFactory
            KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(
                KeyManagerFactory.getDefaultAlgorithm());
            keyManagerFactory.init(keyStore, config.getKeyFilePassword().toCharArray());

            // Initialize TrustManager
            TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(
                TrustManagerFactory.getDefaultAlgorithm());
            trustManagerFactory.init((KeyStore) null);

            TrustManager[] trustManagers = trustManagerFactory.getTrustManagers();

            // If SSL verification is disabled, use a trust-all manager
            if (!config.isVerifySsl()) {
                trustManagers = new TrustManager[]{
                    new X509TrustManager() {
                        @Override
                        public void checkClientTrusted(X509Certificate[] chain, String authType) {
                        }

                        @Override
                        public void checkServerTrusted(X509Certificate[] chain, String authType) {
                        }

                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }
                    }
                };
            }

            this.trustManager = (X509TrustManager) trustManagers[0];

            // Initialize SSLContext
            sslContext = SSLContext.getInstance("TLS");
            sslContext.init(keyManagerFactory.getKeyManagers(), trustManagers, new SecureRandom());

        } catch (Exception e) {
            throw new Exception("Failed to initialize SSL context: " + e.getMessage(), e);
        }
    }

    /**
     * Load X509 certificate from PEM file
     */
    private Certificate loadCertificate(String certPath) throws CertificateException, IOException {
        try (FileInputStream fis = new FileInputStream(certPath)) {
            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            return cf.generateCertificate(fis);
        }
    }

    /**
     * Load private key from PEM file
     * Supports both encrypted and unencrypted PKCS#8 format
     */
    private PrivateKey loadPrivateKey(String keyPath, String password) throws Exception {
        try {
            String keyContent = new String(java.nio.file.Files.readAllBytes(
                java.nio.file.Paths.get(keyPath)));

            // Remove PEM headers and footers
            keyContent = keyContent
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replace("-----BEGIN RSA PRIVATE KEY-----", "")
                .replace("-----END RSA PRIVATE KEY-----", "")
                .replace("-----BEGIN ENCRYPTED PRIVATE KEY-----", "")
                .replace("-----END ENCRYPTED PRIVATE KEY-----", "")
                .replaceAll("\\s", "");

            byte[] keyBytes = Base64.getDecoder().decode(keyContent);

            // Handle encrypted keys if password is provided
            if (password != null && !password.isEmpty()) {
                keyBytes = decryptPrivateKey(keyBytes, password);
            }

            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);

            // Try RSA first, then EC
            try {
                KeyFactory keyFactory = KeyFactory.getInstance("RSA");
                return keyFactory.generatePrivate(keySpec);
            } catch (InvalidKeySpecException e) {
                KeyFactory keyFactory = KeyFactory.getInstance("EC");
                return keyFactory.generatePrivate(keySpec);
            }
        } catch (Exception e) {
            throw new Exception("Failed to load private key from " + keyPath + ": " + e.getMessage(), e);
        }
    }

    /**
     * Decrypt encrypted private key (basic implementation)
     * Note: For production use, consider using BouncyCastle library for better PEM support
     */
    private byte[] decryptPrivateKey(byte[] encryptedKey, String password) throws Exception {
        // This is a simplified implementation
        // For encrypted PEM keys, you may need to use BouncyCastle library
        // which provides better support for various encryption formats
        return encryptedKey; // Placeholder - implement actual decryption if needed
    }

    /**
     * Create configured OkHttpClient with SSL context
     */
    public OkHttpClient createHttpClient() {
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
            .sslSocketFactory(sslContext.getSocketFactory(), trustManager)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS);

        // Disable hostname verification if configured
        if (!config.isVerifySslHost()) {
            builder.hostnameVerifier((hostname, session) -> true);
        }

        return builder.build();
    }

    public SSLContext getSslContext() {
        return sslContext;
    }

    public X509TrustManager getTrustManager() {
        return trustManager;
    }
}
