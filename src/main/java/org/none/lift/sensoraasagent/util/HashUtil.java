// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package org.none.lift.sensoraasagent.util;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.SerializationFeature;

import java.lang.reflect.Field;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

public final class HashUtil {
    private HashUtil() {
    }

    private static final ObjectMapper objectMapper = JsonMapper.builder()
                           .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS).build();
    // List of field names to ignore during hashing
    public static final List<String> IGNORED_FIELDS = List.of("systemDateAndTimeResponse", "isProcessed", "hash", "deviceAddress", "ipAddress", "macAddress", "hostMACAddress");

    public static String generateHash(Object obj) {
        if (obj == null) {
            throw new IllegalArgumentException("Object cannot be null");
        }

        StringBuilder sb = new StringBuilder();
        try {
            // Include class name in hash
            sb.append(obj.getClass().getName());
            sb.append(":");

            // Get all fields (including inherited fields) of the object's class
            List<Field> fields = new ArrayList<>();
            Class<?> clazz = obj.getClass();
            while (clazz != null) {
                Collections.addAll(fields, clazz.getDeclaredFields());
                clazz = clazz.getSuperclass();
            }

            // Sort fields by name for consistent ordering
            fields.sort((f1, f2) -> f1.getName().compareTo(f2.getName()));

            // Append each field name and value to the hash
            for (Field field : fields) {
                field.setAccessible(true);

                // Check if the field should be ignored
                if (IGNORED_FIELDS.contains(field.getName())) {
                    continue; // Skip hashing this field
                }

                Object value = field.get(obj);
                if (value != null) {
                    sb.append(field.getName());
                    sb.append(":");
                    sb.append(value.toString());
                }
            }
        } catch (IllegalAccessException e) {
            throw new RuntimeException("Error accessing field", e);
        }

        // Generate hash from the concatenated string
        return generateSHA256Hash(sb.toString());
    }

    private static String generateSHA256Hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes());

            // Convert byte array to hex string representation
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    public static String generateHash(Object object, String jsonString) throws JacksonException, NoSuchAlgorithmException {
        // Convert object to JSON string
//        String jsonString = objectMapper.writeValueAsString(object);

        // Parse JSON string to JSON object
        JsonNode jsonNode = objectMapper.readTree(jsonString);

        // Remove ignored fields from JSON object
        for (String ignoredField : IGNORED_FIELDS) {
            jsonNode = removeField(jsonNode, ignoredField);
        }

        // Sort JSON fields alphabetically
        jsonNode = sortJsonFields(jsonNode);

        // Convert modified JSON object back to string
        jsonString = objectMapper.writeValueAsString(jsonNode);

        // Generate SHA-256 hash of modified JSON string
       return createMD5Hash(jsonString);

//        return hexString.toString();
    }

    private static JsonNode removeField(JsonNode jsonNode, String fieldName) {
        if (jsonNode.isObject()) {
            Map<String, JsonNode> updatedFields = new HashMap<>();
            jsonNode.properties().forEach(entry -> {
                if (!entry.getKey().equals(fieldName)) {
                    updatedFields.put(entry.getKey(), entry.getValue());
                }
            });
            return objectMapper.valueToTree(updatedFields);
        }
        return jsonNode;
    }

    private static JsonNode sortJsonFields(JsonNode jsonNode) {
        if (jsonNode.isObject()) {
            Map<String, JsonNode> sortedFields = new TreeMap<>();
            jsonNode.properties().forEach(entry -> {
                sortedFields.put(entry.getKey(), entry.getValue());
            });
            return objectMapper.valueToTree(sortedFields);
        }
        return jsonNode;
    }

    public static String createMD5Hash(final String input)
            throws NoSuchAlgorithmException {

        String hashtext = null;
        MessageDigest md = MessageDigest.getInstance("MD5");

        // Compute message digest of the input
        byte[] messageDigest = md.digest(input.getBytes());

        hashtext = convertToHex(messageDigest);

        return hashtext;
    }

    private static  String convertToHex(final byte[] messageDigest) {
        BigInteger bigint = new BigInteger(1, messageDigest);
        String hexText = bigint.toString(16);
        while (hexText.length() < 32) {
            hexText = "0".concat(hexText);
        }
        return hexText;
    }

}
