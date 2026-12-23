package space.nullvector.afpuzzle

import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ManifestTest {
    // From API level 29 (ADR-0010), and installable on every later one.
    @Test
    fun `REQ-0031_theLowestApiLevelIs29AndNoHighestOneIsSet`() {
        val manifest = File(checkNotNull(System.getProperty("mergedManifest")))
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifest)
            .getElementsByTagName("uses-sdk")
        assertEquals(1, nodes.length)
        val usesSdk = nodes.item(0) as Element
        assertEquals("29", usesSdk.getAttribute("android:minSdkVersion"))
        assertEquals("", usesSdk.getAttribute("android:maxSdkVersion"))
    }
}
