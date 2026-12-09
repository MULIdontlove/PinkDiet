// 仓库镜像策略：
// 国内网络下走阿里云镜像更快，但 GitHub Actions 的海外构建机访问 maven.aliyun.com
// 会返回 502，而 Gradle 对 5xx 是硬失败、不会自动回退到后面的仓库。
// 因此这里按运行环境切换：CI（GitHub Actions）只走官方源，本地默认走镜像。
// 本地想强制用官方源：加 -PuseMirror=false
pluginManagement {
    val useMirror: Boolean = when {
        providers.gradleProperty("useMirror").isPresent ->
            providers.gradleProperty("useMirror").get().toBoolean()
        System.getenv("CI").equals("true", ignoreCase = true) -> false
        System.getenv("GITHUB_ACTIONS").equals("true", ignoreCase = true) -> false
        else -> true
    }
    repositories {
        if (useMirror) {
            maven("https://maven.aliyun.com/repository/gradle-plugin")
            maven("https://maven.aliyun.com/repository/google")
        }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    val useMirror: Boolean = when {
        providers.gradleProperty("useMirror").isPresent ->
            providers.gradleProperty("useMirror").get().toBoolean()
        System.getenv("CI").equals("true", ignoreCase = true) -> false
        System.getenv("GITHUB_ACTIONS").equals("true", ignoreCase = true) -> false
        else -> true
    }
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (useMirror) {
            maven("https://maven.aliyun.com/repository/google")
            maven("https://maven.aliyun.com/repository/public")
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "粉食记"
include(":app")
