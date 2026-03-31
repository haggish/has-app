package com.has.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class LineProductTest {
    @Test
    fun from_knownLowercaseValues_returnCorrectProduct() {
        assertEquals(LineProduct.BUS, LineProduct.from("bus"))
        assertEquals(LineProduct.SUBURBAN, LineProduct.from("suburban"))
        assertEquals(LineProduct.SUBWAY, LineProduct.from("subway"))
        assertEquals(LineProduct.TRAM, LineProduct.from("tram"))
        assertEquals(LineProduct.FERRY, LineProduct.from("ferry"))
        assertEquals(LineProduct.REGIONAL, LineProduct.from("regional"))
    }

    @Test
    fun from_upperCase_returnCorrectProduct() {
        assertEquals(LineProduct.BUS, LineProduct.from("BUS"))
        assertEquals(LineProduct.SUBURBAN, LineProduct.from("SUBURBAN"))
        assertEquals(LineProduct.TRAM, LineProduct.from("TRAM"))
    }

    @Test
    fun from_mixedCase_returnCorrectProduct() {
        assertEquals(LineProduct.BUS, LineProduct.from("Bus"))
        assertEquals(LineProduct.TRAM, LineProduct.from("Tram"))
        assertEquals(LineProduct.FERRY, LineProduct.from("Ferry"))
    }

    @Test
    fun from_null_returnUnknown() {
        assertEquals(LineProduct.UNKNOWN, LineProduct.from(null))
    }

    @Test
    fun from_unrecognisedString_returnUnknown() {
        assertEquals(LineProduct.UNKNOWN, LineProduct.from("spaceship"))
        assertEquals(LineProduct.UNKNOWN, LineProduct.from(""))
        assertEquals(LineProduct.UNKNOWN, LineProduct.from("TRAIN"))
    }
}
