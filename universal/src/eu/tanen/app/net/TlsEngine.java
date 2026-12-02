package eu.tanen.app.net;

import android.content.Context;
import android.util.Log;

import org.conscrypt.Conscrypt;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URL;
import java.security.KeyStore;
import java.security.Provider;
import java.security.Security;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

import eu.tanen.app.R;
import eu.tanen.app.model.Models;

/**
 * Production TLS security engine:
 *  - Conscrypt 2.10.0 provider (TLS 1.3 + TLS 1.2 + AEAD cipher suites) across API 21-36
 *    with platform TLS fallback if Conscrypt JNI is unavailable.
 *  - Strictly permits HTTPS only; rejects cleartext HTTP at connection time.
 *  - Trusts official system CAs + bundled cacerts_2026 (excludes user-installed MITM CAs).
 */
public final class TlsEngine {
    private static final String TAG = "TanenTLS";
    private static volatile boolean initialized = false;
    private static Context appContext;
    private static TanenSSLSocketFactory socketFactory;
    private static X509TrustManager trustManager;
    private static String initStatus = "initializing";

    private TlsEngine() {}

    public static void initAsync(final Context ctx) {
        appContext = ctx.getApplicationContext();
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                init(appContext);
            }
        }, "TanenTlsInit");
        t.start();
    }

    public static synchronized void init(Context ctx) {
        if (initialized) return;
        if (ctx == null) ctx = appContext;
        try {
            long t0 = System.currentTimeMillis();
            KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
            ks.load(null, null);

            CertificateFactory cf = CertificateFactory.getInstance("X.509");
            int loadedPem = loadPemResource(ctx, ks, cf);
            int loadedSys = loadAndroidSystemCerts(ks);

            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(ks);
            for (TrustManager tm : tmf.getTrustManagers()) {
                if (tm instanceof X509TrustManager) {
                    trustManager = (X509TrustManager) tm;
                    break;
                }
            }

            SSLContext sslContext = null;
            String engineLabel = "Platform TLS";
            try {
                Provider conscrypt = Conscrypt.newProvider();
                Security.insertProviderAt(conscrypt, 1);
                sslContext = SSLContext.getInstance("TLS", conscrypt);
                sslContext.init(null, new TrustManager[]{trustManager}, null);
                engineLabel = "Conscrypt 2.10 ready";
            } catch (Throwable conscryptErr) {
                Log.w(TAG, "Conscrypt unavailable, falling back to platform TLS: " + conscryptErr.getClass().getSimpleName());
                sslContext = SSLContext.getInstance("TLS");
                sslContext.init(null, new TrustManager[]{trustManager}, null);
            }

            socketFactory = new TanenSSLSocketFactory(sslContext.getSocketFactory());
            HttpsURLConnection.setDefaultSSLSocketFactory(socketFactory);

            initialized = true;
            initStatus = engineLabel + " (" + loadedPem + " bundled CAs, " + loadedSys + " system CAs in " + (System.currentTimeMillis() - t0) + "ms)";
            Log.i(TAG, initStatus);
        } catch (Throwable t) {
            initStatus = "TLS init error: " + t.getClass().getSimpleName();
            Log.e(TAG, initStatus, t);
        }
    }

    public static String getInitStatus() {
        return initStatus;
    }

    public static SSLSocketFactory getSocketFactory() {
        if (!initialized && appContext != null) init(appContext);
        return socketFactory;
    }

    public static HttpsURLConnection openConnection(String urlStr) throws IOException {
        if (!initialized && appContext != null) init(appContext);
        URL url = new URL(urlStr);
        if (!"https".equalsIgnoreCase(url.getProtocol())) {
            throw new SSLException("Cleartext HTTP blocked by security policy");
        }
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        if (!(conn instanceof HttpsURLConnection)) {
            throw new SSLException("Non-HTTPS connection blocked by security policy");
        }
        HttpsURLConnection https = (HttpsURLConnection) conn;
        https.setInstanceFollowRedirects(false);
        if (socketFactory != null) {
            https.setSSLSocketFactory(socketFactory);
        }
        https.setHostnameVerifier(HttpsURLConnection.getDefaultHostnameVerifier());
        return https;
    }

    private static int loadPemResource(Context ctx, KeyStore ks, CertificateFactory cf) {
        int count = 0;
        InputStream in = null;
        BufferedReader br = null;
        try {
            in = ctx.getResources().openRawResource(R.raw.cacerts_2026);
            br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder block = null;
            String line;
            while ((line = br.readLine()) != null) {
                if (line.contains("-----BEGIN CERTIFICATE-----")) {
                    block = new StringBuilder();
                    block.append(line).append('\n');
                } else if (block != null) {
                    block.append(line).append('\n');
                    if (line.contains("-----END CERTIFICATE-----")) {
                        try {
                            ByteArrayInputStream bais = new ByteArrayInputStream(block.toString().getBytes("UTF-8"));
                            Certificate cert = cf.generateCertificate(bais);
                            ks.setCertificateEntry("bundled_" + count, cert);
                            count++;
                        } catch (Throwable ignored) {
                        }
                        block = null;
                    }
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "Error loading bundled CAs");
        } finally {
            try { if (br != null) br.close(); else if (in != null) in.close(); } catch (IOException ignored) {}
        }
        return count;
    }

    private static int loadAndroidSystemCerts(KeyStore dest) {
        int count = 0;
        try {
            KeyStore sys = KeyStore.getInstance("AndroidCAStore");
            sys.load(null, null);
            Enumeration<String> aliases = sys.aliases();
            while (aliases.hasMoreElements()) {
                String alias = aliases.nextElement();
                // Trust official system root certificates only; never user-installed MITM CAs
                if (alias != null && alias.startsWith("system:")) {
                    Certificate c = sys.getCertificate(alias);
                    if (c != null) {
                        dest.setCertificateEntry("sys_" + count + "_" + alias, c);
                        count++;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return count;
    }

    public static Models.TlsDiagnostic testConnection(String endpointUrl) {
        Models.TlsDiagnostic diag = new Models.TlsDiagnostic();
        diag.url = endpointUrl;
        long t0 = System.currentTimeMillis();
        HttpsURLConnection https = null;
        try {
            https = openConnection(endpointUrl);
            https.setRequestMethod("GET");
            https.setConnectTimeout(12000);
            https.setReadTimeout(12000);
            https.setRequestProperty("Accept", "application/json");
            https.setRequestProperty("Connection", "close");
            https.connect();

            diag.httpCode = https.getResponseCode();
            diag.cipherSuite = https.getCipherSuite();
            try {
                Certificate[] certs = https.getServerCertificates();
                if (certs != null && certs.length > 0 && certs[0] instanceof X509Certificate) {
                    X509Certificate leaf = (X509Certificate) certs[0];
                    diag.peerSubject = leaf.getSubjectDN().getName();
                    diag.peerIssuer = leaf.getIssuerDN().getName();
                }
            } catch (Throwable ignored) {
            }
            if (socketFactory != null && socketFactory.lastProtocol != null) {
                diag.protocol = socketFactory.lastProtocol;
            } else {
                diag.protocol = "TLS (modern)";
            }

            InputStream is = diag.httpCode >= 400 ? https.getErrorStream() : https.getInputStream();
            if (is != null) {
                byte[] buf = new byte[256];
                int n = is.read(buf);
                if (n > 0) {
                    diag.bodyPreview = new String(buf, 0, n, "UTF-8");
                }
                is.close();
            }
            diag.elapsedMs = System.currentTimeMillis() - t0;
            diag.success = diag.httpCode >= 200 && diag.httpCode < 400;
            Log.i(TAG, "TLS test OK: http=" + diag.httpCode
                    + " protocol=" + diag.protocol
                    + " cipher=" + diag.cipherSuite
                    + " ms=" + diag.elapsedMs);
        } catch (Throwable t) {
            diag.elapsedMs = System.currentTimeMillis() - t0;
            diag.success = false;
            diag.error = t.getClass().getSimpleName() + ": " + t.getMessage();
            Log.e(TAG, "TLS test FAILED: " + t.getClass().getSimpleName());
        } finally {
            if (https != null) https.disconnect();
        }
        return diag;
    }

    public static final class TanenSSLSocketFactory extends SSLSocketFactory {
        private final SSLSocketFactory delegate;
        public volatile String lastProtocol;
        public volatile String lastCipher;

        TanenSSLSocketFactory(SSLSocketFactory delegate) {
            this.delegate = delegate;
        }

        private Socket configure(Socket s, String host) {
            if (s instanceof SSLSocket) {
                final SSLSocket ssl = (SSLSocket) s;
                String[] supported = ssl.getSupportedProtocols();
                List<String> want = new ArrayList<String>();
                if (supported != null) {
                    for (String p : supported) {
                        if ("TLSv1.3".equals(p) || "TLSv1.2".equals(p)) {
                            want.add(p);
                        }
                    }
                }
                if (!want.isEmpty()) {
                    ssl.setEnabledProtocols(want.toArray(new String[0]));
                }
                try {
                    if (Conscrypt.isConscrypt(ssl)) {
                        Conscrypt.setUseSessionTickets(ssl, true);
                        if (host != null && host.length() > 0) {
                            Conscrypt.setHostname(ssl, host);
                        }
                    }
                } catch (Throwable ignored) {}
                ssl.addHandshakeCompletedListener(new javax.net.ssl.HandshakeCompletedListener() {
                    @Override
                    public void handshakeCompleted(javax.net.ssl.HandshakeCompletedEvent event) {
                        SSLSession sess = event.getSession();
                        if (sess != null) {
                            lastProtocol = sess.getProtocol();
                            lastCipher = sess.getCipherSuite();
                        }
                    }
                });
            }
            return s;
        }

        public void setHostname(Socket s, String host) {
            try {
                if (s instanceof SSLSocket && Conscrypt.isConscrypt((SSLSocket) s) && host != null) {
                    Conscrypt.setHostname((SSLSocket) s, host);
                }
            } catch (Throwable ignored) {}
        }

        @Override
        public String[] getDefaultCipherSuites() {
            return delegate.getDefaultCipherSuites();
        }

        @Override
        public String[] getSupportedCipherSuites() {
            return delegate.getSupportedCipherSuites();
        }

        @Override
        public Socket createSocket() throws IOException {
            return configure(delegate.createSocket(), null);
        }

        @Override
        public Socket createSocket(Socket s, String host, int port, boolean autoClose) throws IOException {
            return configure(delegate.createSocket(s, host, port, autoClose), host);
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            return configure(delegate.createSocket(host, port), host);
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
            return configure(delegate.createSocket(host, port, localHost, localPort), host);
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            return configure(delegate.createSocket(host, port), host != null ? host.getHostName() : null);
        }

        @Override
        public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
            return configure(delegate.createSocket(address, port, localAddress, localPort), address != null ? address.getHostName() : null);
        }
    }
}
