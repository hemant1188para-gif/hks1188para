package com.example

import com.example.security.UrlSecurityValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun validPublicHttpsUrlsAreAccepted() {
    assertTrue(UrlSecurityValidator.isSafeHttpsUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
    assertTrue(UrlSecurityValidator.isSafeHttpsUrl("https://drive.google.com/file/d/123/view"))
    assertTrue(UrlSecurityValidator.isSafeHttpsUrl("https://ncert.nic.in/textbook/pdf/kebo101.pdf"))
  }

  @Test
  fun unsafeSchemesCleartextPhishingAndInternalHostsAreRejected() {
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl("http://example.com/lesson.mp4"))
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl("javascript:alert(1)"))
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl("file:///etc/passwd"))
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl("intent://scan/#Intent;end"))
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl("https://google.com@evil.example.com/login"))
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl("https://localhost/admin"))
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl("https://127.0.0.1/secret"))
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl("https://169.254.169.254/latest/meta-data/"))
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl("https://192.168.1.1/router"))
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl("https://10.0.2.2/local"))
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl("https://example.com/bad url"))
    assertFalse(UrlSecurityValidator.isSafeHttpsUrl(""))
  }
}
