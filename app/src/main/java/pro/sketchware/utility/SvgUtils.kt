package pro.sketchware.utility

import android.content.Context
import android.util.Log
import android.widget.ImageView
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.scale
import coil.ImageLoader
import coil.decode.SvgDecoder
import coil.load
import coil.request.ImageRequest
import coil.target.Target
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import org.xmlpull.v1.XmlSerializer
import java.io.File
import java.io.StringReader
import java.io.StringWriter
import java.nio.file.Files
import java.nio.file.Paths
import kotlin.math.roundToInt


const val SIZE_MULTIPLIER = 2

class SvgUtils(private val context: Context) {

    companion object {
        @Volatile
        private var sharedImageLoader: ImageLoader? = null

        fun getImageLoader(context: Context): ImageLoader {
            return sharedImageLoader ?: synchronized(this) {
                sharedImageLoader ?: ImageLoader.Builder(context.applicationContext)
                    .components {
                        add(SvgDecoder.Factory())
                    }
                    .build().also { sharedImageLoader = it }
            }
        }
    }

    private val imageLoader: ImageLoader
        get() = getImageLoader(context)

    fun initImageLoader() {
        // No-op for backwards compatibility, shared loader is lazily initialized
    }

    fun loadImage(imageView: ImageView, filePath: String) {
        val file = File(filePath)
        if (file.exists()) {
            val request: ImageRequest = ImageRequest.Builder(context)
                .data(file)
                .target(imageView)
                .build()

            imageLoader.enqueue(request)
        }
    }

    fun loadImage(imageView: ImageView, filePath: String, width: Int, height: Int) {
        val file = File(filePath)
        if (file.exists()) {
            val request: ImageRequest = ImageRequest.Builder(context)
                .allowConversionToBitmap(true)
                .data(file)
                .target(imageView)
                .build()

            imageLoader.enqueue(request)
        }
    }

    fun loadScaledSvgIntoImageView(
        imageView: ImageView,
        svgPath: String,
        scaleFactor: Float = 0.5f // Default scaling factor if none is provided
    ) {
        // Create an ImageLoader with SVG support
        val imageLoader = ImageLoader.Builder(context)
            .components {
                add(SvgDecoder.Factory())
            }
            .build()

        // Load the SVG image and apply scaling
        val request = ImageRequest.Builder(context)
            .data(svgPath)
            .target { drawable ->
                drawable.let {
                    // Get density scaling
                    val densityScale =
                        (context.resources.displayMetrics.density * scaleFactor).roundToInt()
                    val bitmap = drawable.toBitmap()
                    // Apply scaling to width and height
                    val scaledBitmap = bitmap.scale(48 * densityScale, 48 * densityScale)
                    // Set the scaled image on the ImageView
                    imageView.setImageBitmap(scaledBitmap)
                }
            }
            .build()

        imageLoader.enqueue(request)
    }

    fun loadWithoutQueue(imageView: ImageView, filePath: String) {
        imageView.load(filePath) {
            decoderFactory { result, options, _ -> SvgDecoder(result.source, options) }
        }
    }

    fun convert(inputFilePath: String, outputDir: String, fillColor: String?) {
        // Create output directory if it doesn't exist
        Files.createDirectories(Paths.get(outputDir))

        // Read and process the SVG file
        val inputData = String(Files.readAllBytes(Paths.get(inputFilePath)))

        // If fillColor is provided, create modified SVG in memory without overwriting input file
        if (fillColor != null) {
            val modifiedSvgData = createModifiedSvg(inputData, fillColor)
            val outputSvgPath = Paths.get(outputDir, File(inputFilePath).name).toAbsolutePath().normalize()
            val sourceSvgPath = Paths.get(inputFilePath).toAbsolutePath().normalize()
            if (outputSvgPath != sourceSvgPath) {
                Files.write(outputSvgPath, modifiedSvgData.toByteArray())
            }
            // Use the modified SVG as input for vector conversion
            convertToVector(inputFilePath, outputDir, fillColor, modifiedSvgData)
        } else {
            // Convert original SVG directly if no fill color specified
            convertToVector(inputFilePath, outputDir, null)
        }
    }

    private fun createModifiedSvg(
        inputData: String,
        fillColor: String
    ): String {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true

        val inputParser = factory.newPullParser()
        inputParser.setInput(StringReader(inputData))

        val writer = StringWriter()
        val serializer = factory.newSerializer()
        serializer.setOutput(writer)

        // Start document
        serializer.startDocument("UTF-8", true)

        var depth = 0
        while (inputParser.eventType != XmlPullParser.END_DOCUMENT) {
            when (inputParser.eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = inputParser.name
                    serializer.startTag(inputParser.namespace, tag)

                    // Copy all attributes
                    for (i in 0 until inputParser.attributeCount) {
                        val attrName = inputParser.getAttributeName(i)
                        val attrValue = inputParser.getAttributeValue(i)

                        // Replace fill color if this is a path, circle, rect, or ellipse
                        if (attrName == "fill" && shouldApplyFillColor(tag)) {
                            serializer.attribute(null, attrName, fillColor)
                        } else {
                            serializer.attribute(null, attrName, attrValue)
                        }
                    }

                    // Add fill attribute if it doesn't exist for relevant tags
                    if (shouldApplyFillColor(tag) && !hasFillAttribute(inputParser)) {
                        serializer.attribute(null, "fill", fillColor)
                    }

                    depth++
                }

                XmlPullParser.END_TAG -> {
                    serializer.endTag(inputParser.namespace, inputParser.name)
                    depth--
                }

                XmlPullParser.TEXT -> {
                    serializer.text(inputParser.text)
                }
            }
            inputParser.next()
        }

        serializer.endDocument()

        return writer.toString()
    }

    private fun convertToVector(
        inputFilePath: String,
        outputDir: String,
        fillColor: String?,
        svgData: String? = null
    ) {
        // Read the SVG file
        val data = svgData ?: String(Files.readAllBytes(Paths.get(inputFilePath)))

        // Create XML parser factory
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true

        // Parse the input SVG
        val inputParser = factory.newPullParser()
        inputParser.setInput(StringReader(data))

        // Extract SVG attributes
        val svgAttributes = extractSvgAttributes(inputParser)

        // Create output XML
        val writer = StringWriter()
        val serializer = factory.newSerializer()
        serializer.setOutput(writer)

        // Write the vector drawable
        writeVectorDrawable(serializer, svgAttributes, inputParser, fillColor)

        // Save the output file
        val outputFilePath = "$outputDir/${File(inputFilePath).nameWithoutExtension}.xml"
        Files.write(Paths.get(outputFilePath), writer.toString().toByteArray())

        Log.d("svgConverter", "Converted files saved to: $outputDir")
    }

    private fun shouldApplyFillColor(tag: String): Boolean {
        return tag in setOf("path", "circle", "rect", "ellipse", "polygon", "polyline")
    }

    private fun hasFillAttribute(parser: XmlPullParser): Boolean {
        return (0 until parser.attributeCount).any {
            parser.getAttributeName(it) == "fill"
        }
    }


    data class SvgAttributes(
        val width: Int = 24,
        val height: Int = 24,
        val viewportWidth: Float = 24f,
        val viewportHeight: Float = 24f
    )

    private fun extractSvgAttributes(parser: XmlPullParser): SvgAttributes {
        while (parser.eventType != XmlPullParser.START_TAG || parser.name != "svg") {
            parser.next()
        }

        // Get viewBox attributes
        val viewBox = parser.getAttributeValue(null, "viewBox")?.split(" ")
        val viewportWidth = viewBox?.getOrNull(2)?.toFloatOrNull() ?: 24f
        val viewportHeight = viewBox?.getOrNull(3)?.toFloatOrNull() ?: 24f

        // Get width and height
        val width = parser.getAttributeValue(null, "width")?.removeSuffix("px")?.toIntOrNull() ?: 24
        val height =
            parser.getAttributeValue(null, "height")?.removeSuffix("px")?.toIntOrNull() ?: 24

        return SvgAttributes(width, height, viewportWidth, viewportHeight)
    }

    private fun writeVectorDrawable(
        serializer: XmlSerializer,
        attributes: SvgAttributes,
        parser: XmlPullParser,
        customFillColor: String?
    ) {


        serializer.startDocument("UTF-8", true)

        // Write vector tag
        serializer.startTag(null, "vector")
        serializer.attribute(null, "xmlns:android", "http://schemas.android.com/apk/res/android")
        serializer.attribute(null, "android:width", "${attributes.width * SIZE_MULTIPLIER}dp")
        serializer.attribute(null, "android:height", "${attributes.height * SIZE_MULTIPLIER}dp")
        serializer.attribute(null, "android:viewportWidth", attributes.viewportWidth.toString())
        serializer.attribute(null, "android:viewportHeight", attributes.viewportHeight.toString())

        // Process all SVG elements
        var depth = 0
        var groupFillColor: String? = null

        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> {
                    depth++
                    when (parser.name) {
                        "g" -> {
                            groupFillColor = parser.getAttributeValue(null, "fill")
                        }

                        "path" -> {
                            writePath(serializer, parser, customFillColor ?: groupFillColor)
                        }

                        "circle", "rect", "ellipse", "polygon", "polyline" -> {
                            val pathData = convertShapeToPath(parser)
                            if (pathData.isNotEmpty()) {
                                val elementFill = parser.getAttributeValue(null, "fill")
                                val elementStroke = parser.getAttributeValue(null, "stroke")
                                val elementStrokeWidth = parser.getAttributeValue(null, "stroke-width")
                                writePathFromData(
                                    serializer,
                                    pathData,
                                    customFillColor ?: elementFill ?: groupFillColor,
                                    elementStroke,
                                    elementStrokeWidth
                                )
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    depth--
                    if (parser.name == "g") {
                        groupFillColor = null
                    }
                }
            }
            parser.next()
        }

        serializer.endTag(null, "vector")
        serializer.endDocument()
    }

    private fun writePath(
        serializer: XmlSerializer,
        parser: XmlPullParser,
        inheritedFill: String?
    ) {
        val pathData = parser.getAttributeValue(null, "d")
        val fill = parser.getAttributeValue(null, "fill") ?: inheritedFill ?: "#000000"

        if (pathData != null) {
            serializer.startTag(null, "path")
            serializer.attribute(null, "android:pathData", pathData)
            serializer.attribute(null, "android:fillColor", fill)

            // Handle opacity if present
            parser.getAttributeValue(null, "opacity")?.toFloatOrNull()?.let { opacity ->
                if (opacity < 1.0f) {
                    serializer.attribute(null, "android:fillAlpha", opacity.toString())
                }
            }

            serializer.endTag(null, "path")
        }
    }

    private fun writePathFromData(
        serializer: XmlSerializer,
        pathData: String,
        fill: String?,
        stroke: String? = null,
        strokeWidth: String? = null
    ) {
        serializer.startTag(null, "path")
        serializer.attribute(null, "android:pathData", pathData)
        val resolvedFill = when (fill) {
            null -> "#000000"
            "none" -> "@android:color/transparent"
            else -> resolveSvgColor(fill)
        }
        serializer.attribute(null, "android:fillColor", resolvedFill)
        if (!stroke.isNullOrBlank() && stroke != "none") {
            serializer.attribute(null, "android:strokeColor", resolveSvgColor(stroke))
            serializer.attribute(
                null,
                "android:strokeWidth",
                resolveStrokeWidth(strokeWidth)
            )
        }
        serializer.endTag(null, "path")
    }

    private fun resolveSvgColor(color: String): String {
        val trimmed = color.trim()
        if (trimmed.startsWith("#") || trimmed.startsWith("@")) {
            return trimmed
        }
        val rgbMatch = Regex(
            "^rgb\\(\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*\\)$",
            RegexOption.IGNORE_CASE
        ).matchEntire(trimmed)
        if (rgbMatch != null) {
            val r = rgbMatch.groupValues[1].toInt().coerceIn(0, 255)
            val g = rgbMatch.groupValues[2].toInt().coerceIn(0, 255)
            val b = rgbMatch.groupValues[3].toInt().coerceIn(0, 255)
            return String.format("#%02X%02X%02X", r, g, b)
        }
        return when (trimmed.lowercase()) {
            "black" -> "#000000"
            "white" -> "#FFFFFF"
            "red" -> "#FF0000"
            "green" -> "#008000"
            "blue" -> "#0000FF"
            "transparent" -> "@android:color/transparent"
            else -> trimmed
        }
    }

    private fun resolveStrokeWidth(strokeWidth: String?): String {
        val trimmed = strokeWidth?.trim().orEmpty()
        if (trimmed.isEmpty()) return "1"
        val numeric = trimmed.replace(Regex("[^0-9.]"), "")
        return numeric.toFloatOrNull()?.toString() ?: "1"
    }

    private fun convertShapeToPath(parser: XmlPullParser): String {
        return when (parser.name) {
            "circle" -> {
                val cx = parser.getAttributeValue(null, "cx")?.toFloatOrNull() ?: 0f
                val cy = parser.getAttributeValue(null, "cy")?.toFloatOrNull() ?: 0f
                val r = parser.getAttributeValue(null, "r")?.toFloatOrNull() ?: 0f
                createCirclePath(cx, cy, r)
            }

            "rect" -> {
                val x = parser.getAttributeValue(null, "x")?.toFloatOrNull() ?: 0f
                val y = parser.getAttributeValue(null, "y")?.toFloatOrNull() ?: 0f
                val width = parser.getAttributeValue(null, "width")?.toFloatOrNull() ?: 0f
                val height = parser.getAttributeValue(null, "height")?.toFloatOrNull() ?: 0f
                val rx = parser.getAttributeValue(null, "rx")?.toFloatOrNull() ?: 0f
                val ry = parser.getAttributeValue(null, "ry")?.toFloatOrNull() ?: 0f
                createRectPath(x, y, width, height, rx, ry)
            }

            "ellipse" -> {
                val cx = parser.getAttributeValue(null, "cx")?.toFloatOrNull() ?: 0f
                val cy = parser.getAttributeValue(null, "cy")?.toFloatOrNull() ?: 0f
                val rx = parser.getAttributeValue(null, "rx")?.toFloatOrNull() ?: 0f
                val ry = parser.getAttributeValue(null, "ry")?.toFloatOrNull() ?: 0f
                createEllipsePath(cx, cy, rx, ry)
            }

            "polygon" -> {
                createPolygonOrPolylinePath(parser.getAttributeValue(null, "points"), close = true)
            }

            "polyline" -> {
                createPolygonOrPolylinePath(parser.getAttributeValue(null, "points"), close = false)
            }

            else -> ""
        }
    }

    private fun createPolygonOrPolylinePath(points: String?, close: Boolean): String {
        if (points.isNullOrBlank()) return ""
        val coords = points.trim().split(Regex("[\\s,]+"))
            .mapNotNull { it.toFloatOrNull() }
        if (coords.size < 2) return ""
        val sb = StringBuilder("M ${coords[0]},${coords[1]}")
        for (i in 2 until coords.size - 1 step 2) {
            sb.append(" L ${coords[i]},${coords[i + 1]}")
        }
        if (close) {
            sb.append(" Z")
        }
        return sb.toString()
    }

    private fun createCirclePath(cx: Float, cy: Float, r: Float): String {
        return "M ${cx - r},$cy " +
                "A $r,$r 0 0 1 ${cx + r},$cy " +
                "A $r,$r 0 0 1 ${cx - r},$cy Z"
    }

    private fun createRectPath(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        rx: Float,
        ry: Float
    ): String {
        return if (rx <= 0f && ry <= 0f) {
            "M $x,$y h $width v $height h ${-width} Z"
        } else {
            val effectiveRx = rx.coerceAtMost(width / 2)
            val effectiveRy = ry.coerceAtMost(height / 2)
            "M ${x + effectiveRx},$y " +
                    "h ${width - 2 * effectiveRx} " +
                    "a $effectiveRx,$effectiveRy 0 0 1 $effectiveRx,$effectiveRy " +
                    "v ${height - 2 * effectiveRy} " +
                    "a $effectiveRx,$effectiveRy 0 0 1 ${-effectiveRx},$effectiveRy " +
                    "h ${-(width - 2 * effectiveRx)} " +
                    "a $effectiveRx,$effectiveRy 0 0 1 ${-effectiveRx},${-effectiveRy} " +
                    "v ${-(height - 2 * effectiveRy)} " +
                    "a $effectiveRx,$effectiveRy 0 0 1 $effectiveRx,${-effectiveRy} Z"
        }
    }

    private fun createEllipsePath(cx: Float, cy: Float, rx: Float, ry: Float): String {
        return "M ${cx - rx},$cy " +
                "A $rx,$ry 0 0 1 ${cx + rx},$cy " +
                "A $rx,$ry 0 0 1 ${cx - rx},$cy Z"
    }

}
