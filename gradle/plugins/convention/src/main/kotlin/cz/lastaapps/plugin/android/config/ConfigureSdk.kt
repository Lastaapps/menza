/*
 *    Copyright 2026, Petr Laštovička as Lasta apps, All rights reserved
 *
 *     This file is part of Menza.
 *
 *     Menza is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     Menza is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with Menza.  If not, see <https://www.gnu.org/licenses/>.
 */

package cz.lastaapps.plugin.android.config

import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.CompileSdkSpec
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import cz.lastaapps.plugin.extensions.coreLibraryDesugaring
import cz.lastaapps.plugin.extensions.libs
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

context(p: Project)
internal fun CommonExtension.configureAndroidOnlyModule() {
    compileSdk { this.configure() }

    compileOptions.isCoreLibraryDesugaringEnabled = true
    defaultConfig.minSdk = p.getMinSdk()
    defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    p.dependencies {
        coreLibraryDesugaring(p.libs.android.desugaring)
    }
}

context(p: Project)
internal fun KotlinMultiplatformAndroidLibraryExtension.configureAndroidKMPModule() {
    compileSdk { this.configure() }

    minSdk = p.getMinSdk()

    // minification is not enabled as it's the responsibility of the app module

    enableCoreLibraryDesugaring = true
    p.dependencies {
        coreLibraryDesugaring(p.libs.android.desugaring)
    }
}

context(p: Project)
private fun CompileSdkSpec.configure() {
    val major =
        p.libs.versions.sdk.compile.major
            .get()
            .toInt()
    val minor =
        p.libs.versions.sdk.compile.minor
            .get()
            .toInt()
    this.version =
        this.release(major) {
            this.minorApiLevel = minor
        }
}

private fun Project.getMinSdk() =
    libs.versions.sdk.min
        .get()
        .toInt()
