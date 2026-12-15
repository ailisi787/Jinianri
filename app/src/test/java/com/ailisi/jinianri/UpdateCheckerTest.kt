package com.ailisi.jinianri

import com.ailisi.jinianri.domain.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun `版本号去掉 v 前缀`() {
        assertEquals("1.10", UpdateChecker.normalizeVersion("v1.10"))
        assertEquals("1.9", UpdateChecker.normalizeVersion("V1.9"))
        assertEquals("2", UpdateChecker.normalizeVersion("2"))
        assertEquals("1.9.0", UpdateChecker.normalizeVersion("v1.9.0"))
    }

    @Test
    fun `非版本 tag 返回 null`() {
        assertNull(UpdateChecker.normalizeVersion("release-2026"))
        assertNull(UpdateChecker.normalizeVersion("v1.9-beta"))
        assertNull(UpdateChecker.normalizeVersion(""))
    }

    @Test
    fun `次版本号按数字比较而不是字符串`() {
        assertTrue(UpdateChecker.isNewer("1.10", "1.9"))
        assertFalse(UpdateChecker.isNewer("1.9", "1.10"))
        assertTrue(UpdateChecker.isNewer("1.9.1", "1.9"))
        assertTrue(UpdateChecker.isNewer("2", "1.99"))
    }

    @Test
    fun `相同版本不算更新`() {
        assertFalse(UpdateChecker.isNewer("1.9", "1.9"))
        assertFalse(UpdateChecker.isNewer("v1.10", "1.10.0"))
        assertFalse(UpdateChecker.isNewer("1.10.0", "1.10"))
    }

    @Test
    fun `非法版本不触发更新`() {
        assertFalse(UpdateChecker.isNewer("nightly", "1.9"))
        assertFalse(UpdateChecker.isNewer("1.10", "dev"))
    }

    @Test
    fun `大版本号数字段不会整数溢出崩溃`() {
        assertTrue(UpdateChecker.isNewer("v202612150123456789", "1.12"))
        assertFalse(UpdateChecker.isNewer("1.12", "202612150123456789"))
    }
}
