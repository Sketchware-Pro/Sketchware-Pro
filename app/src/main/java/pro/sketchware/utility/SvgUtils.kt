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

        private val SVG_NAMED_COLORS = mapOf(
            "aliceblue" to "#F0F8FF", "antiquewhite" to "#FAEBD7", "aqua" to "#00FFFF",
            "aquamarine" to "#7FFFD4", "azure" to "#F0FFFF", "beige" to "#F5F5DC",
            "bisque" to "#FFE4C4", "black" to "#000000", "blanchedalmond" to "#FFEBCD",
            "blue" to "#0000FF", "blueviolet" to "#8A2BE2", "brown" to "#A52A2A",
            "burlywood" to "#DEB887", "cadetblue" to "#5F9EA0", "chartreuse" to "#7FFF00",
            "chocolate" to "#D2691E", "coral" to "#FF7F50", "cornflowerblue" to "#6495ED",
            "cornsilk" to "#FFF8DC", "crimson" to "#DC143C", "cyan" to "#00FFFF",
            "darkblue" to "#00008B", "darkcyan" to "#008B8B", "darkgoldenrod" to "#B8860B",
            "darkgray" to "#A9A9A9", "darkgreen" to "#006400", "darkgrey" to "#A9A9A9",
            "darkkhaki" to "#BDB76B", "darkmagenta" to "#8B008B", "darkolivegreen" to "#556B2F",
            "darkorange" to "#FF8C00", "darkorchid" to "#9932CC", "darkred" to "#8B0000",
            "darksalmon" to "#E9967A", "darkseagreen" to "#8FBC8F", "darkslateblue" to "#483D8B",
            "darkslategray" to "#2F4F4F", "darkslategrey" to "#2F4F4F", "darkturquoise" to "#00CED1",
            "darkviolet" to "#9400D3", "deeppink" to "#FF1493", "deepskyblue" to "#00BFFF",
            "dimgray" to "#696969", "dimgrey" to "#696969", "dodgerblue" to "#1E90FF",
            "firebrick" to "#B22222", "floralwhite" to "#FFFAF0", "forestgreen" to "#228B22",
            "fuchsia" to "#FF00FF", "gainsboro" to "#DCDCDC", "ghostwhite" to "#F8F8FF",
            "gold" to "#FFD700", "goldenrod" to "#DAA520", "gray" to "#808080",
            "green" to "#008000", "greenyellow" to "#ADFF2F", "grey" to "#808080",
            "honeydew" to "#F0FFF0", "hotpink" to "#FF69B4", "indianred" to "#CD5C5C",
            "indigo" to "#4B0082", "ivory" to "#FFFFF0", "khaki" to "#F0E68C",
            "lavender" to "#E6E6FA", "lavenderblush" to "#FFF0F5", "lawngreen" to "#7CFC00",
            "lemonchiffon" to "#FFFACD", "lightblue" to "#ADD8E6", "lightcoral" to "#F08080",
            "lightcyan" to "#E0FFFF", "lightgoldenrodyellow" to "#FAFAD2", "lightgray" to "#D3D3D3",
            "lightgreen" to "#90EE90", "lightgrey" to "#D3D3D3", "lightpink" to "#FFB6C1",
            "lightsalmon" to "#FFA07A", "lightseagreen" to "#20B2AA", "lightskyblue" to "#87CEFA",
            "lightslategray" to "#778899", "lightslategrey" to "#778899", "lightsteelblue" to "#B0C4DE",
            "lightyellow" to "#FFFFE0", "lime" to "#00FF00", "limegreen" to "#32CD32",
            "linen" to "#FAF0E6", "magenta" to "#FF00FF", "maroon" to "#800000",
            "mediumaquamarine" to "#66CDAA", "mediumblue" to "#0000CD", "mediumorchid" to "#BA55D3",
            "mediumpurple" to "#9370DB", "mediumseagreen" to "#3CB371", "mediumslateblue" to "#7B68EE",
            "mediumspringgreen" to "#00FA9A", "mediumturquoise" to "#48D1CC", "mediumvioletred" to "#C71585",
            "midnightblue" to "#191970", "mintcream" to "#F5FFFA", "mistyrose" to "#FFE4E1",
            "moccasin" to "#FFE4B5", "navajowhite" to "#FFDEAD", "navy" to "#000080",
            "oldlace" to "#FDF5E6", "olive" to "#808000", "olivedrab" to "#6B8E23",
            "orange" to "#FFA500", "orangered" to "#FF4500", "orchid" to "#DA70D6",
            "palegoldenrod" to "#EEE8AA", "palegreen" to "#98FB98", "paleturquoise" to "#AFEEEE",
            "palevioletred" to "#DB7093", "papayawhip" to "#FFEFD5", "peachpuff" to "#FFDAB9",
            "peru" to "#CD853F", "pink" to "#FFC0CB", "plum" to "#DDA0DD",
            "powderblue" to "#B0E0E6", "purple" to "#800080", "rebeccapurple" to "#663399",
            "red" to "#FF0000", "rosybrown" to "#BC8F8F", "royalblue" to "#4169E1",
            "saddlebrown" to "#8B4513", "salmon" to "#FA8072", "sandybrown" to "#F4A460",
            "seagreen" to "#2E8B57", "seashell" to "#FFF5EE", "sienna" to "#A0522D",
            "silver" to "#C0C0C0", "skyblue" to "#87CEEB", "slateblue" to "#6A5ACD",
            "slategray" to "#708090", "slategrey" to "#708090", "snow" to "#FFFAFA",
            "springgreen" to "#00FF7F", "steelblue" to "#4682B4", "tan" to "#D2B48C",
            "teal" to "#008080", "thistle" to "#D8BFD8", "tomato" to "#FF6347",
            "transparent" to "@android:color/transparent",
            "turquoise" to "#40E0D0", "violet" to "#EE82EE", "wheat" to "#F5DEB3",
            "white" to "#FFFFFF", "whitesmoke" to "#F5F5F5", "yellow" to "#FFFF00",
            "yellowgreen" to "#9ACD32"
        )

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
            val modifiedSvgData = applyFillColor(inputData, fillColor)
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

    /**
     * Recolors every fillable shape in [inputData] with [fillColor] and
     * returns the modified markup; the input file is never modified.
     */
    fun applyFillColor(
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
                                    elementStrokeWidth,
                                    isCustomFill = customFillColor != null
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
        strokeWidth: String? = null,
        isCustomFill: Boolean = false
    ) {
        serializer.startTag(null, "path")
        serializer.attribute(null, "android:pathData", pathData)
        val resolvedFill = when (fill) {
            null -> "#000000"
            "none" -> "@android:color/transparent"
            else -> if (isCustomFill) fill else resolveSvgColor(fill)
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
        if (trimmed.startsWith("@")) {
            return trimmed
        }
        if (trimmed.startsWith("#")) {
            val hex = trimmed.substring(1)
            return when {
                hex.length == 4 && hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' } -> {
                    val r = "${hex[0]}${hex[0]}"
                    val g = "${hex[1]}${hex[1]}"
                    val b = "${hex[2]}${hex[2]}"
                    val a = "${hex[3]}${hex[3]}"
                    "#$a$r$g$b".uppercase()
                }
                hex.length == 8 && hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' } -> {
                    "#${hex.substring(6, 8)}${hex.substring(0, 6)}".uppercase()
                }
                else -> trimmed
            }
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
        val rgbaMatch = Regex(
            "^rgba\\(\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*,\\s*([0-9]*\\.?[0-9]+)\\s*\\)$",
            RegexOption.IGNORE_CASE
        ).matchEntire(trimmed)
        if (rgbaMatch != null) {
            val r = rgbaMatch.groupValues[1].toInt().coerceIn(0, 255)
            val g = rgbaMatch.groupValues[2].toInt().coerceIn(0, 255)
            val b = rgbaMatch.groupValues[3].toInt().coerceIn(0, 255)
            val a = (rgbaMatch.groupValues[4].toFloat().coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
            return String.format("#%02X%02X%02X%02X", a, r, g, b)
        }
        return SVG_NAMED_COLORS[trimmed.lowercase()] ?: trimmed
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
