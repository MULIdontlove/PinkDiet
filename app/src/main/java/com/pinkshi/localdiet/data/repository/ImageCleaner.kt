package com.pinkshi.localdiet.data.repository

import java.io.File

/**
 * 孤儿图片清理。
 *
 * 从 [DietRepository] 抽出来是为了能在 JVM 单元测试里用真实文件跑，
 * 不依赖 Android 的 Context。
 */
object ImageCleaner {

    /**
     * 删掉 [imageDir] 下所有文件名不在 [referencedPaths] 里的文件。
     *
     * 比对用文件名而不是完整路径：数据库里存的是绝对路径，而 Android 的
     * filesDir 在升级、迁移后可能变化，用文件名更稳。
     *
     * 目录不存在、不是目录、没有读权限时都安全返回 0。
     *
     * @return 实际删除的文件数
     */
    fun cleanup(imageDir: File?, referencedPaths: List<String>): Int {
        if (imageDir == null || !imageDir.exists() || !imageDir.isDirectory) return 0

        val referencedNames = referencedPaths
            .asSequence()
            .filter { it.isNotBlank() }
            .map { runCatching { File(it).name }.getOrDefault(it) }
            .toSet()

        val files = runCatching { imageDir.listFiles()?.filter { it.isFile }.orEmpty() }
            .getOrDefault(emptyList())

        var removed = 0
        files.forEach { file ->
            if (file.name !in referencedNames) {
                if (runCatching { file.delete() }.getOrDefault(false)) removed++
            }
        }
        return removed
    }
}
