package org.se.lab;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class HmacService
{
    private static final String ALGORITHM = "HmacSHA256";
    private static final int MIN_KEY_LENGTH = 32; // bytes = 256 bit

    private final SecretKeySpec key;

    public HmacService(@Value("${hmac.secret-key}") String base64Key)
    {
        byte[] keyBytes = Base64.getDecoder().decode(base64Key);
        if(keyBytes.length < MIN_KEY_LENGTH)
            throw new IllegalArgumentException(
                "hmac.secret-key must be at least " + MIN_KEY_LENGTH + " bytes!");
        this.key = new SecretKeySpec(keyBytes, ALGORITHM);
    }

    /*
     * Calculates the HMAC over the given fields (in the given order).
     * Names and values are URL encoded, so that "&" and "=" inside a value
     * cannot shift the boundary between two fields, e.g.
     *   data=28a76cd5ef9031c0&role=user
     */
    public String calculate(LinkedHashMap<String, String> fields)
    {
        String message = fields.entrySet().stream()
            .map(e -> encode(e.getKey()) + "=" + encode(e.getValue()))
            .collect(Collectors.joining("&"));
        try
        {
            // A Mac instance is not thread-safe, so we create one per call.
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            byte[] hmac = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hmac);
        }
        catch(GeneralSecurityException e)
        {
            throw new IllegalStateException("Can't calculate HMAC!", e);
        }
    }

    /*
     * Compares the received HMAC with the expected one in constant time
     * (MessageDigest.isEqual), to prevent timing attacks.
     */
    public boolean verify(LinkedHashMap<String, String> fields, String receivedHmac)
    {
        if(receivedHmac == null)
            return false;
        byte[] expected = calculate(fields).getBytes(StandardCharsets.US_ASCII);
        byte[] received = receivedHmac.toLowerCase().getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, received);
    }

    private static String encode(String s)
    {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }
}
