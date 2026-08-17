package com.eaglebank.transaction;

import com.eaglebank.transaction.api.CreateTransactionRequest;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

final class TransactionRequestFingerprint {

    private TransactionRequestFingerprint() {}

    static String create(String userId, String accountNumber, CreateTransactionRequest request) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            update(digest, userId);
            update(digest, accountNumber);
            update(digest, request.amount().stripTrailingZeros().toPlainString());
            update(digest, request.currency());
            update(digest, request.type());
            update(digest, request.reference());
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private static void update(MessageDigest digest, String value) {
        if (value == null) {
            digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(-1).array());
            return;
        }

        var bytes = value.getBytes(StandardCharsets.UTF_8);
        digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
        digest.update(bytes);
    }
}
