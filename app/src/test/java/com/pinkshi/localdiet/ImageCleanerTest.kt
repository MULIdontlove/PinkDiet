package com.pinkshi.localdiet

import com.pinkshi.localdiet.data.repository.ImageCleaner
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ImageCleanerTest {

    private lateinit var dir: File

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("meal_images_test").toFile()
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    private fun touch(name: String): File =
        File(dir, name).apply { writeText("fake-jpeg") }

    @Test
    fun keeps_referenced_files_and_deletes_orphans() {
        val kept = touch("meal_100.jpg")
        val orphan = touch("meal_200.jpg")
        touch("camera_300.jpg")

        val removed = ImageCleaner.cleanup(dir, listOf(kept.absolutePath))

        assertEquals(2, removed)
        assertTrue("被引用的文件必须保留", kept.exists())
        assertFalse("孤儿文件应被删除", orphan.exists())
        assertEquals(listOf("meal_100.jpg"), dir.list()!!.toList())
    }

    @Test
    fun deletes_everything_when_no_records_reference_images() {
        touch("a.jpg")
        touch("b.jpg")

        val removed = ImageCleaner.cleanup(dir, emptyList())

        assertEquals(2, removed)
        assertEquals(0, dir.list()!!.size)
    }

    @Test
    fun keeps_everything_when_all_files_are_referenced() {
        val a = touch("a.jpg")
        val b = touch("b.jpg")

        val removed = ImageCleaner.cleanup(dir, listOf(a.absolutePath, b.absolutePath))

        assertEquals(0, removed)
        assertEquals(2, dir.list()!!.size)
    }

    @Test
    fun matches_by_filename_even_if_stored_path_differs() {
        // 数据库里可能存着旧路径（换机、迁移后 filesDir 变了），只认文件名
        val file = touch("meal_777.jpg")

        val removed = ImageCleaner.cleanup(
            dir,
            listOf("/old/absolute/path/that/no/longer/exists/meal_777.jpg")
        )

        assertEquals(0, removed)
        assertTrue("同名文件即使路径不同也应保留", file.exists())
    }

    @Test
    fun ignores_blank_references() {
        val kept = touch("meal_1.jpg")
        touch("orphan.jpg")

        val removed = ImageCleaner.cleanup(dir, listOf("", "   ", kept.absolutePath))

        assertEquals(1, removed)
        assertTrue(kept.exists())
    }

    @Test
    fun returns_zero_for_missing_directory() {
        val missing = File(dir, "nope")
        assertEquals(0, ImageCleaner.cleanup(missing, emptyList()))
    }

    @Test
    fun returns_zero_for_null_directory() {
        assertEquals(0, ImageCleaner.cleanup(null, listOf("/x/a.jpg")))
    }

    @Test
    fun does_not_touch_subdirectories() {
        val sub = File(dir, "sub").apply { mkdirs() }
        val inner = File(sub, "inner.jpg").apply { writeText("x") }
        touch("orphan.jpg")

        val removed = ImageCleaner.cleanup(dir, emptyList())

        assertEquals(1, removed)
        assertTrue("子目录不参与清理", inner.exists())
    }
}
