
package com.hirecentive.organization.service;

import org.springframework.stereotype.Service;

import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;

import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;

@Service
public class DnsVerificationService {

    private static final String DNS_CONTEXT_FACTORY =
            "com.sun.jndi.dns.DnsContextFactory";

    private static final int DNS_TIMEOUT_MS = 3000;

    private static final int DNS_RETRIES = 2;

    // Retrieve TXT records from DNS
    public List<String> lookupTxtRecords(String recordName) {

        if (recordName == null || recordName.isBlank()) {
            throw new IllegalArgumentException(
                    "DNS record name cannot be null or empty."
            );
        }

        List<String> txtRecords = new ArrayList<>();

        Hashtable<String, String> environment = new Hashtable<>();

        environment.put(
                "java.naming.factory.initial",
                DNS_CONTEXT_FACTORY
        );

        environment.put(
                "java.naming.provider.url",
                "dns:"
        );

        environment.put(
                "com.sun.jndi.dns.timeout.initial",
                String.valueOf(DNS_TIMEOUT_MS)
        );

        environment.put(
                "com.sun.jndi.dns.timeout.retries",
                String.valueOf(DNS_RETRIES)
        );

        try {
            DirContext context = createContext(environment);

            try {
                Attributes attributes = context.getAttributes(
                        recordName,
                        new String[]{"TXT"}
                );

                Attribute txtAttribute = attributes.get("TXT");

                if (txtAttribute == null) {
                    return txtRecords;
                }

                NamingEnumeration<?> records = txtAttribute.getAll();

                try {
                    while (records.hasMore()) {

                        Object record = records.next();

                        if (record != null) {
                            txtRecords.add(
                                    normalizeTxtRecord(record.toString())
                            );
                        }
                    }

                } finally {
                    records.close();
                }

            } finally {
                context.close();
            }

        } catch (NamingException exception) {

            throw new IllegalStateException(
                    "Unable to retrieve DNS TXT records for: " + recordName,
                    exception
            );
        }

        return txtRecords;
    }

    // Normalize TXT record representation
    private String normalizeTxtRecord(String record) {

        if (record == null) {
            return "";
        }

        String normalized = record.trim();

        // Preserve ordinary unquoted TXT records.
        if (!normalized.startsWith("\"")) {
            return normalized;
        }

        StringBuilder result = new StringBuilder();

        boolean insideQuotes = false;

        for (int i = 0; i < normalized.length(); i++) {

            char current = normalized.charAt(i);

            // Handle escaped characters.
            if (current == '\\' && insideQuotes) {

                if (i + 1 >= normalized.length()) {
                    throw new IllegalArgumentException(
                            "Invalid escape sequence in DNS TXT record."
                    );
                }

                // Handle DNS decimal escape sequences such as \065.
                if (i + 3 < normalized.length()
                        && Character.isDigit(normalized.charAt(i + 1))
                        && Character.isDigit(normalized.charAt(i + 2))
                        && Character.isDigit(normalized.charAt(i + 3))) {

                    int decimalValue = Integer.parseInt(
                            normalized.substring(i + 1, i + 4)
                    );

                    if (decimalValue > 255) {
                        throw new IllegalArgumentException(
                                "Invalid DNS decimal escape sequence."
                        );
                    }

                    result.append((char) decimalValue);
                    i += 3;

                } else {
                    result.append(normalized.charAt(++i));
                }

                continue;
            }

            // Toggle quotation state.
            if (current == '"') {
                insideQuotes = !insideQuotes;
                continue;
            }

            // Append characters only inside quoted strings.
            if (insideQuotes) {
                result.append(current);
            } else if (!Character.isWhitespace(current)) {
                throw new IllegalArgumentException(
                        "Unexpected character outside quoted DNS TXT string."
                );
            }
        }

        if (insideQuotes) {
            throw new IllegalArgumentException(
                    "Unclosed quotation in DNS TXT record."
            );
        }

        return result.toString();
    }

    // Create DNS context
    protected DirContext createContext(
            Hashtable<String, String> environment
    ) throws NamingException {

        return new InitialDirContext(environment);
    }
}
