package com.explorenext.place.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SlugUtilsTest {
    @Test
    void slugify() {
        assertEquals("hadimba-temple", SlugUtils.toSlug("Hadimba Temple"));
    }
}
