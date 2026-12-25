package com.example.lumossense.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [UpdateRepository] 版本比较与缓存逻辑单元测试
 */
class UpdateVersionCheckerTest {

    @Test
    fun `支持剥离v前缀并正确比较主次与修订号`() {
        assertTrue(UpdateRepository.compareVersions("v1.2", "1.1") > 0)
        assertTrue(UpdateRepository.compareVersions("V1.1.1", "v1.1") > 0)
        assertTrue(UpdateRepository.compareVersions("v2.0", "v1.9.9") > 0)
        assertEquals(0, UpdateRepository.compareVersions("v1.1", "1.1"))
        assertEquals(0, UpdateRepository.compareVersions("v1.1.0", "1.1"))
        assertTrue(UpdateRepository.compareVersions("v1.0", "1.1") < 0)
    }

    @Test
    fun `非数字后缀安全提取前置数值段`() {
        assertTrue(UpdateRepository.compareVersions("v1.2-beta", "1.1") > 0)
        assertEquals(0, UpdateRepository.compareVersions("v1.1-rc1", "1.1.0"))
    }

    @Test
    fun `缓存清空后回读为空`() {
        UpdateRepository.clearCache()
        assertNull(UpdateRepository.getLastCachedResult())
    }
}
