package com.music.bitchord.desktop

import java.awt.Color as AwtColor
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DesktopPlaylistArtworkCropTest {

    @Test
    fun `square crop centers on a wide image and clamps its position`() {
        val centered = calculateDesktopSquareCrop(
            width = 400,
            height = 200,
            zoom = 1f,
            horizontalCenter = 0.5f,
            verticalCenter = 0.5f,
        )
        assertEquals(DesktopSquareCropBounds(left = 100, top = 0, size = 200), centered)

        val left = calculateDesktopSquareCrop(400, 200, 1f, 0f, 0f)
        val right = calculateDesktopSquareCrop(400, 200, 1f, 1f, 1f)
        assertEquals(0, left.left)
        assertEquals(200, right.left)
        assertEquals(0, right.top)
    }

    @Test
    fun `zoom selects a smaller square while out of range values are clamped`() {
        val zoomed = calculateDesktopSquareCrop(800, 400, 2f, 0.5f, 0.5f)
        assertEquals(200, zoomed.size)
        assertEquals(300, zoomed.left)
        assertEquals(100, zoomed.top)

        val clamped = calculateDesktopSquareCrop(800, 400, 20f, -2f, 4f)
        assertEquals(133, clamped.size)
        assertEquals(0, clamped.left)
        assertEquals(267, clamped.top)
    }

    @Test
    fun `JPEG crop is square and respects the requested maximum edge`() {
        val bytes = createImage(600, 300, BufferedImage.TYPE_INT_RGB, "jpg")
        val cropped = cropDesktopPlaylistArtwork(
            imageBytes = bytes,
            mimeType = "image/jpeg",
            zoom = 1f,
            horizontalCenter = 0.5f,
            verticalCenter = 0.5f,
            outputMaxEdge = 256,
        )
        val result = ImageIO.read(ByteArrayInputStream(cropped))
        assertEquals(256, result.width)
        assertEquals(256, result.height)
    }

    @Test
    fun `PNG crop preserves transparent pixels`() {
        val source = BufferedImage(300, 200, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until source.height) {
            for (x in 0 until source.width) {
                source.setRGB(x, y, if (x in 50..249 && y in 0..199) AwtColor(40, 90, 160, 0).rgb else AwtColor(40, 90, 160, 255).rgb)
            }
        }
        val bytes = ByteArrayOutputStream().use { output ->
            ImageIO.write(source, "png", output)
            output.toByteArray()
        }
        source.flush()

        val cropped = cropDesktopPlaylistArtwork(bytes, "image/png", 1f, 0.5f, 0.5f, 192)
        val result = ImageIO.read(ByteArrayInputStream(cropped))
        assertEquals(192, result.width)
        assertEquals(192, result.height)
        assertEquals(0, result.getRGB(96, 96) ushr 24)
    }

    @Test
    fun `crop rejects mismatched MIME types and unsupported formats`() {
        val jpeg = createImage(240, 240, BufferedImage.TYPE_INT_RGB, "jpg")
        assertFailsWith<IllegalArgumentException> {
            cropDesktopPlaylistArtwork(jpeg, "image/png", 1f, 0.5f, 0.5f)
        }
        assertFailsWith<IllegalArgumentException> {
            cropDesktopPlaylistArtwork(jpeg, "image/gif", 1f, 0.5f, 0.5f)
        }
        assertTrue(jpeg.isNotEmpty())
    }

    private fun createImage(width: Int, height: Int, type: Int, format: String): ByteArray {
        val image = BufferedImage(width, height, type)
        val graphics = image.createGraphics()
        try {
            graphics.color = AwtColor(28, 100, 190)
            graphics.fillRect(0, 0, width, height)
            graphics.color = AwtColor(190, 70, 45)
            graphics.fillRect(width / 3, 0, width / 3, height)
        } finally {
            graphics.dispose()
        }
        return ByteArrayOutputStream().use { output ->
            ImageIO.write(image, format, output)
            image.flush()
            output.toByteArray()
        }
    }
}
