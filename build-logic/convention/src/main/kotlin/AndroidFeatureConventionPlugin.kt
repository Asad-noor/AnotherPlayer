import com.worldvisionsoft.anotherplayer.build.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * Everything a feature module needs: an Android library with Compose, Hilt, and the
 * lifecycle and navigation dependencies that every screen uses. Feature modules should not
 * need to declare any of this individually.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        pluginManager.apply("anotherplayer.android.library")
        pluginManager.apply("anotherplayer.android.compose")
        pluginManager.apply("anotherplayer.android.hilt")

        dependencies {
            add("implementation", libs.findLibrary("androidx-compose-material3").get())
            add("implementation", libs.findLibrary("androidx-lifecycle-runtime-compose").get())
            add("implementation", libs.findLibrary("androidx-lifecycle-viewmodel-compose").get())
            add("implementation", libs.findLibrary("androidx-navigation-compose").get())
            add("implementation", libs.findLibrary("hilt-navigation-compose").get())
            add("implementation", libs.findLibrary("kotlinx-serialization-json").get())
        }
    }
}
