import com.android.build.api.dsl.LibraryExtension
import com.worldvisionsoft.anotherplayer.build.configureAndroidDefaults
import com.worldvisionsoft.anotherplayer.build.configureTestDiscovery
import com.worldvisionsoft.anotherplayer.build.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        configureTestDiscovery()

        extensions.configure<LibraryExtension> {
            configureAndroidDefaults()

            defaultConfig {
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
        }

        dependencies {
            add("testImplementation", libs.findLibrary("junit").get())
            add("testImplementation", libs.findLibrary("kotlinx-coroutines-test").get())
            add("testImplementation", libs.findLibrary("turbine").get())
        }
    }
}
