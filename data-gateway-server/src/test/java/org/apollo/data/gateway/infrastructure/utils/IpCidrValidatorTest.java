package org.apollo.data.gateway.infrastructure.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IpCidrValidatorTest {

    @Test
    void acceptsExactIpAndCidrForIpv4AndIpv6() {
        assertTrue(IpCidrValidator.isValidIpOrCidr("192.168.1.10"));
        assertTrue(IpCidrValidator.isValidIpOrCidr("10.0.0.0/8"));
        assertTrue(IpCidrValidator.isValidIpOrCidr("0.0.0.0/0"));
        assertTrue(IpCidrValidator.isValidIpOrCidr("192.168.1.1/32"));
        assertTrue(IpCidrValidator.isValidIpOrCidr("::1"));
        assertTrue(IpCidrValidator.isValidIpOrCidr("2001:db8::/32"));
    }

    @Test
    void rejectsInvalidIpPrefixOrCidrFormat() {
        assertFalse(IpCidrValidator.isValidIpOrCidr("999.999.999.999/33"));
        assertFalse(IpCidrValidator.isValidIpOrCidr("10.0.0.0/33"));
        assertFalse(IpCidrValidator.isValidIpOrCidr("10.0.0.1/24/2"));
        assertFalse(IpCidrValidator.isValidIpOrCidr("not-an-ip"));
        assertFalse(IpCidrValidator.isValidIpOrCidr(""));
        assertFalse(IpCidrValidator.isValidIpOrCidr(null));
    }
}
