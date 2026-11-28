package com.digitaldiscipline.coach.data.local.privacy

import org.junit.Assert.assertEquals
import org.junit.Test

class DomainSanitizerTest {

    @Test
    fun `extractHostOnly strips scheme credentials port path query and fragment`() {
        val raw = "https://user:secret@WWW.Example.COM:8443/private/path?token=abc&x=1#section"
        assertEquals("example.com", DomainSanitizer.extractHostOnly(raw))
    }

    @Test
    fun `extractHostOnly handles bare domains and subdomains`() {
        assertEquals("sub.example.org", DomainSanitizer.extractHostOnly("http://sub.example.org/video/42"))
        assertEquals("example.net", DomainSanitizer.extractHostOnly("example.net/page?ref=1"))
        assertEquals("calm.io", DomainSanitizer.extractHostOnly("  www.Calm.IO.  "))
    }

    @Test
    fun `extractHostOnly returns unknown for blank input`() {
        assertEquals("unknown", DomainSanitizer.extractHostOnly(""))
        assertEquals("unknown", DomainSanitizer.extractHostOnly("   "))
    }
}
