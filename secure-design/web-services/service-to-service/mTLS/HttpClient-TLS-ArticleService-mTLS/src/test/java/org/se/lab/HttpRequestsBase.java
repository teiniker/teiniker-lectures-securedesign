package org.se.lab;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.SecureRandom;

import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

public class HttpRequestsBase
{
    // Replacement for system property setting on the command line
    // -Djavax.net.ssl.trustStore=...
    // -Djavax.net.ssl.trustStorePassword=...
    // -Djavax.net.ssl.keyStore=...
    // -Djavax.net.ssl.keyStorePassword=...
    SSLContext sslContext(String trustStorePath, String trustStorePassword,
                          String keyStorePath, String keyStorePassword)
            throws Exception
    {
        // Truststore: which server certificates do we trust?
        KeyStore ts = loadKeyStore(trustStorePath, trustStorePassword);
        TrustManagerFactory tmf =
                TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ts);

        // Keystore: which private key and certificate do we use to
        // authenticate ourselves (client certificate)?
        KeyManager[] keyManagers = null;    // null => no client certificate
        if(keyStorePath != null)
        {
            KeyStore ks = loadKeyStore(keyStorePath, keyStorePassword);
            KeyManagerFactory kmf =
                    KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(ks, keyStorePassword.toCharArray());
            keyManagers = kmf.getKeyManagers();
        }

        SSLContext ctx = SSLContext.getInstance("TLS"); // negotiates best supported TLS version
        ctx.init(keyManagers, tmf.getTrustManagers(), new SecureRandom());
        return ctx;
    }

    private KeyStore loadKeyStore(String path, String password)
            throws Exception
    {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(Path.of(path)))
        {
            ks.load(in, password.toCharArray());
        }
        return ks;
    }
}
