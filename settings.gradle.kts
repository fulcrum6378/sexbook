pluginManagement {
    repositories {
        maven { url = uri("https://mirrors.cloud.tencent.com/nexus/repository/maven-public") }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {

        //maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://mirrors.cloud.tencent.com/nexus/repository/maven-public") }
        //maven { url = uri("https://mirrors.tuna.tsinghua.edu.cn/maven/google") }
        /*maven {
            url = uri("http://maven.xdja.com:8081/nexus3/repository/public")
            isAllowInsecureProtocol = true
        }*/

        mavenCentral()
        //google()

        maven {
            url = uri("https://maven.pkg.github.com/fulcrum6378/HelloCharts")
            credentials {
                username = "fulcrum6378"
                password = System.getenv("GITHUB_TOKEN")
            }
        }
        maven {
            url = uri("https://maven.pkg.github.com/fulcrum6378/mcdtp")
            credentials {
                username = "fulcrum6378"
                password = System.getenv("GITHUB_TOKEN")
            }
        }
    }
}

rootProject.name = "Sexbook"
include(":app")
