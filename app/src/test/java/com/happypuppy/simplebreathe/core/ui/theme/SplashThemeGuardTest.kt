package com.happypuppy.simplebreathe.core.ui.theme

import androidx.compose.ui.graphics.toArgb
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashThemeGuardTest {

    private fun resolveAppPath(relativePath: String): File {
        val direct = File(relativePath)
        return if (direct.exists()) direct else File("app/$relativePath")
    }

    private fun parseColorHex(relativePath: String, name: String): Int {
        val file = resolveAppPath(relativePath)
        assertTrue("Missing ${file.path}", file.isFile)
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("color")
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            if (node.attributes.getNamedItem("name").nodeValue == name) {
                val hex = node.textContent.trim().removePrefix("#")
                val argbHex = if (hex.length == 6) "FF$hex" else hex
                return argbHex.toLong(16).toInt()
            }
        }
        error("Color $name not found in ${file.path}")
    }

    @Test
    fun `splash background colors match LightColorScheme and DarkColorScheme`() {
        assertEquals(
            LightColorScheme.background.toArgb(),
            parseColorHex("src/main/res/values/colors.xml", "splash_background"),
        )
        assertEquals(
            DarkColorScheme.background.toArgb(),
            parseColorHex("src/main/res/values-night/colors.xml", "splash_background"),
        )
    }

    @Test
    fun `starting theme and window backgrounds are configured in values and values-night`() {
        val themes = resolveAppPath("src/main/res/values/themes.xml").readText()
        assertTrue("Theme.SimpleBreathe must set windowBackground", "android:windowBackground" in themes)
        assertTrue("Theme.SimpleBreathe.Starting missing in values/themes.xml", "Theme.SimpleBreathe.Starting" in themes)
        assertTrue("parent Theme.SplashScreen missing", "Theme.SplashScreen" in themes)
        assertTrue("windowSplashScreenBackground missing", "windowSplashScreenBackground" in themes)
        assertTrue("windowSplashScreenAnimatedIcon missing", "@drawable/ic_launcher_foreground" in themes)
        assertTrue("postSplashScreenTheme missing", "@style/Theme.SimpleBreathe" in themes)

        val nightThemes = resolveAppPath("src/main/res/values-night/themes.xml").readText()
        assertTrue("Night theme must inherit Material.NoActionBar", "android:Theme.Material.NoActionBar" in nightThemes)
        assertTrue("Night theme must set windowBackground", "android:windowBackground" in nightThemes)
    }

    @Test
    fun `values-v31 starting theme defines windowSplashScreenBrandingImage`() {
        val v31File = resolveAppPath("src/main/res/values-v31/themes.xml")
        assertTrue("Missing values-v31/themes.xml", v31File.isFile)
        val v31Themes = v31File.readText()
        assertTrue("Theme.SimpleBreathe.Starting missing in values-v31/themes.xml", "Theme.SimpleBreathe.Starting" in v31Themes)
        assertTrue("windowSplashScreenBrandingImage missing in values-v31/themes.xml", "android:windowSplashScreenBrandingImage" in v31Themes)
        assertTrue("Branding image drawable reference missing", "@drawable/splash_branding_happy_puppy" in v31Themes)
    }

    @Test
    fun `manifest wires MainActivity to Theme_SimpleBreathe_Starting`() {
        val manifest = resolveAppPath("src/main/AndroidManifest.xml").readText()
        assertTrue("Application must use Theme.SimpleBreathe", "android:theme=\"@style/Theme.SimpleBreathe\"" in manifest)
        assertTrue("MainActivity must use Theme.SimpleBreathe.Starting", "android:theme=\"@style/Theme.SimpleBreathe.Starting\"" in manifest)
    }

    @Test
    fun `light and dark splash branding webp assets exist in xxxhdpi directories`() {
        val lightWebp = resolveAppPath("src/main/res/drawable-xxxhdpi/splash_branding_happy_puppy.webp")
        val darkWebp = resolveAppPath("src/main/res/drawable-night-xxxhdpi/splash_branding_happy_puppy.webp")
        val nodpiWebp = resolveAppPath("src/main/res/drawable-nodpi/splash_branding_happy_puppy.webp")

        assertTrue("Missing light xxxhdpi branding WebP", lightWebp.isFile && lightWebp.length() > 0)
        assertTrue("Missing dark xxxhdpi branding WebP", darkWebp.isFile && darkWebp.length() > 0)
        assertFalse("Splash branding WebP must not live in drawable-nodpi", nodpiWebp.exists())
    }
}
