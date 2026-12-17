package app.notchess.core.online

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JsonTest {
    @Test
    fun readsObjectsArraysAndValues() {
        val json = Json.parseObject(
            """ { "a": 1, "b": -2.5, "c": "x\"y\\z\n\u00e9", "d": [true, false, null, {"e": []}], "f": {}, "big": 1704300000123 } """,
        )!!
        assertEquals(1L, json["a"])
        assertEquals(-2.5, json["b"])
        assertEquals("x\"y\\z\né", json.string("c"))
        val list = json.array("d")!!
        assertEquals(listOf(true, false, null), list.take(3))
        assertTrue(list[3].asObject()!!.array("e")!!.isEmpty())
        assertTrue(json.obj("f")!!.isEmpty())
        assertEquals(1704300000123L, json.long("big"))
        assertEquals(1, json.int("a"))
        assertNull(json.string("missing"))
    }

    @Test
    fun rejectsBrokenText() {
        assertFailsWith<JsonException> { Json.parse("{\"a\": }") }
        assertFailsWith<JsonException> { Json.parse("[1, 2") }
        assertFailsWith<JsonException> { Json.parse("{} x") }
        assertNull(Json.parseObject("not json"))
        assertNull(Json.parseObject("[1]"))
    }
}
