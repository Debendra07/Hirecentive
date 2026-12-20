package com.hirecentive.organization.service;

import org.junit.jupiter.api.Test;

import javax.naming.directory.DirContext;
import javax.naming.NamingException;
import javax.naming.directory.Attributes;
import javax.naming.directory.BasicAttribute;
import javax.naming.directory.BasicAttributes;

import java.util.Hashtable;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class DnsVerificationServiceTest {

    private final DnsVerificationService dnsVerificationService =
            new DnsVerificationService();

    @Test
    void lookupTxtRecords_shouldThrowExceptionWhenRecordNameIsNull() {

        assertThrows(
                IllegalArgumentException.class,
                () -> dnsVerificationService.lookupTxtRecords(null)
        );
    }

    @Test
    void lookupTxtRecords_shouldThrowExceptionWhenRecordNameIsBlank() {

        assertThrows(
                IllegalArgumentException.class,
                () -> dnsVerificationService.lookupTxtRecords("   ")
        );
    }


    @Test
    void lookupTxtRecords_shouldReturnTxtRecordsWhenDnsLookupSucceeds() {

        // Arrange
        String recordName = "google.com";

        // Act
        var result = dnsVerificationService.lookupTxtRecords(recordName);

        // Assert
        assertNotNull(result);
        assertFalse(result.isEmpty());
    }


    @Test
    void lookupTxtRecords_shouldReturnEmptyListWhenNoTxtRecordsExist()
            throws Exception {

        // Arrange: Mock DNS context
        DirContext mockContext = mock(DirContext.class);

        Attributes mockAttributes = mock(Attributes.class);

        when(mockContext.getAttributes(
                "example.com",
                new String[]{"TXT"}
        )).thenReturn(mockAttributes);

        // DNS response contains no TXT attribute
        when(mockAttributes.get("TXT")).thenReturn(null);

        // Create service with mocked DNS context
        DnsVerificationService testService =
                new DnsVerificationService() {

                    @Override
                    protected DirContext createContext(
                            Hashtable<String, String> environment
                    ) {
                        return mockContext;
                    }
                };

        // Act
        var result = testService.lookupTxtRecords("example.com");

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(mockContext).close();
    }


    @Test
    void lookupTxtRecords_shouldThrowIllegalStateExceptionWhenDnsLookupFails()
            throws Exception {

        // Arrange: Mock DNS context
        DirContext mockContext = mock(DirContext.class);

        when(mockContext.getAttributes(
                "test.example.com",
                new String[]{"TXT"}
        )).thenThrow(new NamingException("DNS server unavailable"));

        DnsVerificationService testService =
                new DnsVerificationService() {

                    @Override
                    protected DirContext createContext(
                            Hashtable<String, String> environment
                    ) {
                        return mockContext;
                    }
                };

        // Act and Assert
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> testService.lookupTxtRecords("test.example.com")
        );

        assertTrue(
                exception.getMessage().contains("Unable to retrieve DNS TXT records")
        );

        verify(mockContext).close();
    }

    @Test
    void lookupTxtRecords_shouldReconstructSplitTxtStrings()
            throws Exception {

        // Arrange
        DirContext mockContext = mock(DirContext.class);

        BasicAttribute txtAttribute = new BasicAttribute("TXT");

        txtAttribute.add(
                "\"hirecentive-verification=abc123\" \"xyz789\""
        );

        Attributes attributes = new BasicAttributes();
        attributes.put(txtAttribute);

        when(mockContext.getAttributes(
                "example.com",
                new String[]{"TXT"}
        )).thenReturn(attributes);

        DnsVerificationService testService =
                new DnsVerificationService() {

                    @Override
                    protected DirContext createContext(
                            Hashtable<String, String> environment
                    ) {
                        return mockContext;
                    }
                };

        // Act
        List<String> result =
                testService.lookupTxtRecords("example.com");

        // Assert
        assertEquals(
                List.of("hirecentive-verification=abc123xyz789"),
                result
        );

        verify(mockContext).close();
    }

    @Test
    void lookupTxtRecords_shouldKeepSeparateTxtRecordsIndependent()
            throws Exception {

        // Arrange
        DirContext mockContext = mock(DirContext.class);

        BasicAttribute txtAttribute = new BasicAttribute("TXT");

        txtAttribute.add("\"hirecentive-verification=token123\"");
        txtAttribute.add("\"google-site-verification=abc456\"");

        Attributes attributes = new BasicAttributes();
        attributes.put(txtAttribute);

        when(mockContext.getAttributes(
                "example.com",
                new String[]{"TXT"}
        )).thenReturn(attributes);

        DnsVerificationService testService =
                new DnsVerificationService() {

                    @Override
                    protected DirContext createContext(
                            Hashtable<String, String> environment
                    ) {
                        return mockContext;
                    }
                };

        // Act
        List<String> result =
                testService.lookupTxtRecords("example.com");

        // Assert
        assertEquals(2, result.size());

        assertEquals(
                "hirecentive-verification=token123",
                result.get(0)
        );

        assertEquals(
                "google-site-verification=abc456",
                result.get(1)
        );

        verify(mockContext).close();
    }

    @Test
    void lookupTxtRecords_shouldDecodeDecimalEscapeSequences()
            throws Exception {

        // Arrange
        DirContext mockContext = mock(DirContext.class);

        BasicAttribute txtAttribute = new BasicAttribute("TXT");

        txtAttribute.add("\"hello\\032world\"");

        Attributes attributes = new BasicAttributes();
        attributes.put(txtAttribute);

        when(mockContext.getAttributes(
                "example.com",
                new String[]{"TXT"}
        )).thenReturn(attributes);

        DnsVerificationService testService =
                new DnsVerificationService() {

                    @Override
                    protected DirContext createContext(
                            Hashtable<String, String> environment
                    ) {
                        return mockContext;
                    }
                };

        // Act
        List<String> result =
                testService.lookupTxtRecords("example.com");

        // Assert
        assertEquals(List.of("hello world"), result);

        verify(mockContext).close();
    }

    @Test
    void lookupTxtRecords_shouldRejectUnclosedQuotation()
            throws Exception {

        // Arrange
        DirContext mockContext = mock(DirContext.class);

        BasicAttribute txtAttribute = new BasicAttribute("TXT");

        txtAttribute.add("\"hirecentive-verification=abc123");

        Attributes attributes = new BasicAttributes();
        attributes.put(txtAttribute);

        when(mockContext.getAttributes(
                "example.com",
                new String[]{"TXT"}
        )).thenReturn(attributes);

        DnsVerificationService testService =
                new DnsVerificationService() {

                    @Override
                    protected DirContext createContext(
                            Hashtable<String, String> environment
                    ) {
                        return mockContext;
                    }
                };

        // Act and Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> testService.lookupTxtRecords("example.com")
        );

        verify(mockContext).close();
    }

    @Test
    void lookupTxtRecords_shouldPreserveEscapedQuotationMarks()
            throws Exception {

        // Arrange
        DirContext mockContext = mock(DirContext.class);

        BasicAttribute txtAttribute = new BasicAttribute("TXT");

        txtAttribute.add("\"hello\\\"world\"");

        Attributes attributes = new BasicAttributes();
        attributes.put(txtAttribute);

        when(mockContext.getAttributes(
                "example.com",
                new String[]{"TXT"}
        )).thenReturn(attributes);

        DnsVerificationService testService =
                new DnsVerificationService() {

                    @Override
                    protected DirContext createContext(
                            Hashtable<String, String> environment
                    ) {
                        return mockContext;
                    }
                };

        // Act
        List<String> result =
                testService.lookupTxtRecords("example.com");

        // Assert
        assertEquals(List.of("hello\"world"), result);

        verify(mockContext).close();
    }

    @Test
    void lookupTxtRecords_shouldRejectCharactersOutsideQuotedChunks()
            throws Exception {

        // Arrange
        DirContext mockContext = mock(DirContext.class);

        BasicAttribute txtAttribute = new BasicAttribute("TXT");

        txtAttribute.add(
                "\"hirecentive-verification=abc123\"XYZ"
        );

        Attributes attributes = new BasicAttributes();
        attributes.put(txtAttribute);

        when(mockContext.getAttributes(
                "example.com",
                new String[]{"TXT"}
        )).thenReturn(attributes);

        DnsVerificationService testService =
                new DnsVerificationService() {

                    @Override
                    protected DirContext createContext(
                            Hashtable<String, String> environment
                    ) {
                        return mockContext;
                    }
                };

        // Act and Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> testService.lookupTxtRecords("example.com")
        );

        verify(mockContext).close();
    }
}
