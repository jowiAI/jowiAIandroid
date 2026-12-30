package ai.workis.jowi.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// Minimal line icons matching the iOS SF Symbols the app uses
// (globe, sparkles, grid, tray, building, bubble). Icon() tints them.

private fun stroked(
    name: String,
    width: Float = 1.8f,
    block: androidx.compose.ui.graphics.vector.ImageVector.Builder.() -> Unit,
): ImageVector = ImageVector.Builder(
    name = name, defaultWidth = 24.dp, defaultHeight = 24.dp,
    viewportWidth = 24f, viewportHeight = 24f,
).apply(block).build()

object WorkisIcons {

    val Photo: ImageVector = stroked("Photo") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
            moveTo(4f, 16f); lineTo(9f, 11f); lineTo(13f, 15f); lineTo(16f, 12f); lineTo(20f, 16f)
            moveTo(15f, 9f); arcToRelative(1f, 1f, 0f, true, false, 2f, 0f); arcToRelative(1f, 1f, 0f, true, false, -2f, 0f)
        }
    }

    val Camera: ImageVector = stroked("Camera") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3f, 8f); lineTo(7f, 8f); lineTo(9f, 5f); lineTo(15f, 5f); lineTo(17f, 8f); lineTo(21f, 8f); lineTo(21f, 19f); lineTo(3f, 19f); close()
            moveTo(8.5f, 13f); arcToRelative(3.5f, 3.5f, 0f, true, false, 7f, 0f); arcToRelative(3.5f, 3.5f, 0f, true, false, -7f, 0f)
        }
    }

    /** SF "qrcode.viewfinder" — the carrier's label scan. */
    val QrScan: ImageVector = stroked("QrScan") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3f, 8f); lineTo(3f, 3f); lineTo(8f, 3f)
            moveTo(16f, 3f); lineTo(21f, 3f); lineTo(21f, 8f)
            moveTo(21f, 16f); lineTo(21f, 21f); lineTo(16f, 21f)
            moveTo(8f, 21f); lineTo(3f, 21f); lineTo(3f, 16f)
            moveTo(7f, 7f); lineTo(11f, 7f); lineTo(11f, 11f); lineTo(7f, 11f); close()
            moveTo(13f, 13f); lineTo(17f, 13f); lineTo(17f, 17f); lineTo(13f, 17f); close()
            moveTo(14f, 7f); lineTo(17f, 7f); lineTo(17f, 10f)
            moveTo(7f, 14f); lineTo(7f, 17f); lineTo(10f, 17f)
        }
    }

    val Link: ImageVector = stroked("Link") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(10f, 14f); lineTo(14f, 10f)
            moveTo(8.5f, 17.5f); lineTo(6.5f, 19.5f); arcToRelative(3f, 3f, 0f, true, true, -4.2f, -4.2f); lineTo(6.5f, 11f)
            moveTo(15.5f, 6.5f); lineTo(17.5f, 4.5f); arcToRelative(3f, 3f, 0f, true, true, 4.2f, 4.2f); lineTo(17.5f, 13f)
        }
    }

    val ShippingBox: ImageVector = stroked("ShippingBox") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(12f, 3f); lineTo(20f, 7.5f); lineTo(20f, 16.5f); lineTo(12f, 21f); lineTo(4f, 16.5f); lineTo(4f, 7.5f); close()
            moveTo(4f, 7.5f); lineTo(12f, 12f); lineTo(20f, 7.5f)
            moveTo(12f, 12f); lineTo(12f, 21f)
        }
    }

    /** SF "truck.box" — the carrier seat's Kargo door. */
    val Truck: ImageVector = stroked("Truck") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(2f, 6f); lineTo(14f, 6f); lineTo(14f, 17f); lineTo(2f, 17f); close()
            moveTo(14f, 10f); lineTo(18.5f, 10f); lineTo(22f, 13.5f); lineTo(22f, 17f); lineTo(14f, 17f)
            moveTo(4.5f, 18.5f); arcToRelative(1.8f, 1.8f, 0f, true, false, 3.6f, 0f); arcToRelative(1.8f, 1.8f, 0f, true, false, -3.6f, 0f)
            moveTo(15.5f, 18.5f); arcToRelative(1.8f, 1.8f, 0f, true, false, 3.6f, 0f); arcToRelative(1.8f, 1.8f, 0f, true, false, -3.6f, 0f)
        }
    }

    /** SF "point.topleft.down.to.point.bottomright.curvepath" — Rotalar, a plan, a fitting route. */
    val Route: ImageVector = stroked("Route") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3f, 5f); arcToRelative(2f, 2f, 0f, true, false, 4f, 0f); arcToRelative(2f, 2f, 0f, true, false, -4f, 0f)
            moveTo(17f, 19f); arcToRelative(2f, 2f, 0f, true, false, 4f, 0f); arcToRelative(2f, 2f, 0f, true, false, -4f, 0f)
            moveTo(5f, 7f); curveTo(5f, 15f, 19f, 9f, 19f, 17f)
        }
    }

    /** SF "qrcode" — the receiver shows the delivery code as a QR (ledger 271). */
    val Qr: ImageVector = stroked("Qr") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
            moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
            moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
            moveTo(14f, 14f); lineTo(14f, 17f)
            moveTo(17f, 14f); lineTo(20f, 14f); lineTo(20f, 17f)
            moveTo(14f, 20f); lineTo(17f, 20f); lineTo(17f, 17f)
            moveTo(20f, 20f); lineTo(20f, 20.01f)
        }
    }

    /** SF "arrow.triangle.turn.up.right.diamond" — directions to an address in the maps app (ledger 270). */
    val Directions: ImageVector = stroked("Directions") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(12f, 2.5f); lineTo(21.5f, 12f); lineTo(12f, 21.5f); lineTo(2.5f, 12f); close()
            moveTo(9f, 15f); lineTo(9f, 12f); arcToRelative(1f, 1f, 0f, false, true, 1f, -1f); lineTo(15f, 11f)
            moveTo(13f, 8.8f); lineTo(15.2f, 11f); lineTo(13f, 13.2f)
        }
    }

    /** SF "ellipsis" — what is rarely needed, behind a round door (ledger 270). */
    val Dots: ImageVector = stroked("Dots") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(5.5f, 12f); lineTo(5.51f, 12f)
            moveTo(12f, 12f); lineTo(12.01f, 12f)
            moveTo(18.5f, 12f); lineTo(18.51f, 12f)
        }
    }

    /** SF "mappin" — a run's dropoff stop. */
    val MapPin: ImageVector = stroked("MapPin") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(12f, 21.5f); lineTo(6.06f, 13.2f); arcToRelative(7f, 7f, 0f, true, true, 11.88f, 0f); close()
            moveTo(9.5f, 9.5f); arcToRelative(2.5f, 2.5f, 0f, true, false, 5f, 0f); arcToRelative(2.5f, 2.5f, 0f, true, false, -5f, 0f)
        }
    }

    val PersonKey: ImageVector = stroked("PersonKey") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(6f, 8f); arcToRelative(4f, 4f, 0f, true, false, 8f, 0f); arcToRelative(4f, 4f, 0f, true, false, -8f, 0f)
            moveTo(3f, 20f); curveTo(3f, 16f, 6f, 14f, 10f, 14f); curveTo(11.5f, 14f, 12.5f, 14.2f, 13.5f, 14.6f)
            moveTo(16f, 17f); arcToRelative(2f, 2f, 0f, true, false, 4f, 0f); arcToRelative(2f, 2f, 0f, true, false, -4f, 0f)
            moveTo(20f, 17f); lineTo(23f, 17f)
        }
    }

    /** SF `person.badge.minus` — "Hesabımı sil", the last door of Güvenlik (ledger 166). */
    val PersonMinus: ImageVector = stroked("PersonMinus") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(6f, 8f); arcToRelative(4f, 4f, 0f, true, false, 8f, 0f); arcToRelative(4f, 4f, 0f, true, false, -8f, 0f)
            moveTo(3f, 20f); curveTo(3f, 16f, 6f, 14f, 10f, 14f); curveTo(11.5f, 14f, 12.5f, 14.2f, 13.5f, 14.6f)
            moveTo(16.5f, 18f); lineTo(22.5f, 18f)
        }
    }

    /** SF `person.2` — the team holds the question ("Ekibe iletildi"). */
    val People: ImageVector = stroked("People") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(5.5f, 8.5f); arcToRelative(3.5f, 3.5f, 0f, true, false, 7f, 0f); arcToRelative(3.5f, 3.5f, 0f, true, false, -7f, 0f)
            moveTo(2f, 19f); curveTo(2f, 15.5f, 5f, 13.5f, 9f, 13.5f); curveTo(13f, 13.5f, 16f, 15.5f, 16f, 19f)
            moveTo(15f, 5.2f); arcToRelative(3.2f, 3.2f, 0f, true, true, 1.5f, 6.1f)
            moveTo(17.5f, 13.6f); curveTo(20.5f, 14.2f, 22f, 16f, 22f, 19f)
        }
    }

    /** The receiver's delivery code on the order card (SF `key`). */
    val Key: ImageVector = stroked("Key") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3f, 12f); arcToRelative(4f, 4f, 0f, true, false, 8f, 0f); arcToRelative(4f, 4f, 0f, true, false, -8f, 0f)
            moveTo(11f, 12f); lineTo(21f, 12f); lineTo(21f, 15f)
            moveTo(17f, 12f); lineTo(17f, 14.5f)
        }
    }

    val DocText: ImageVector = stroked("DocText") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(6f, 3f); lineTo(14f, 3f); lineTo(19f, 8f); lineTo(19f, 21f); lineTo(6f, 21f); close()
            moveTo(14f, 3f); lineTo(14f, 8f); lineTo(19f, 8f)
            moveTo(9f, 12f); lineTo(16f, 12f); moveTo(9f, 15.5f); lineTo(16f, 15.5f); moveTo(9f, 19f); lineTo(13f, 19f)
        }
    }

    /** The shipment label (SF `printer`). */
    val Printer: ImageVector = stroked("Printer") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(7f, 8f); lineTo(7f, 3f); lineTo(17f, 3f); lineTo(17f, 8f)
            moveTo(7f, 17f); lineTo(4f, 17f); lineTo(4f, 8f); lineTo(20f, 8f); lineTo(20f, 17f); lineTo(17f, 17f)
            moveTo(7f, 14f); lineTo(17f, 14f); lineTo(17f, 21f); lineTo(7f, 21f); close()
        }
    }

    val Table: ImageVector = stroked("Table") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
            moveTo(3f, 10f); lineTo(21f, 10f); moveTo(3f, 14.5f); lineTo(21f, 14.5f); moveTo(10f, 5f); lineTo(10f, 19f)
        }
    }

    val Play: ImageVector = stroked("Play") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3f, 6f); lineTo(21f, 6f); lineTo(21f, 18f); lineTo(3f, 18f); close()
            moveTo(10f, 9f); lineTo(15f, 12f); lineTo(10f, 15f); close()
        }
    }

    val Globe: ImageVector = stroked("Globe") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3f, 12f)
            arcToRelative(9f, 9f, 0f, true, false, 18f, 0f)
            arcToRelative(9f, 9f, 0f, true, false, -18f, 0f)
            moveTo(7.5f, 12f)
            arcToRelative(4.5f, 9f, 0f, true, false, 9f, 0f)
            arcToRelative(4.5f, 9f, 0f, true, false, -9f, 0f)
            moveTo(3.5f, 12f)
            lineTo(20.5f, 12f)
        }
    }

    /** The Pazar tab: a shop front with its awning — iOS draws SF "storefront" there, never a shopping cart. */
    val Storefront: ImageVector = ImageVector.Builder(
        name = "Storefront", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black), pathFillType = androidx.compose.ui.graphics.PathFillType.EvenOdd) {
            // the sign over the awning
            moveTo(4f, 4f); lineTo(20f, 4f); lineTo(20f, 6f); lineTo(4f, 6f); close()
            // the awning and the shop under it, the door's opening on the right
            moveTo(4f, 7f); lineTo(20f, 7f); lineTo(21f, 12f); lineTo(21f, 14f); lineTo(20f, 14f); lineTo(20f, 20f)
            lineTo(18f, 20f); lineTo(18f, 14f); lineTo(14f, 14f); lineTo(14f, 20f); lineTo(4f, 20f); lineTo(4f, 14f)
            lineTo(3f, 14f); lineTo(3f, 12f); close()
            // the window
            moveTo(6f, 14f); lineTo(12f, 14f); lineTo(12f, 18f); lineTo(6f, 18f); close()
        }
    }.build()

    val Sparkle: ImageVector = ImageVector.Builder(
        name = "Sparkle", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(10f, 5f)
            quadTo(11.3f, 11.2f, 17.5f, 12.5f)
            quadTo(11.3f, 13.8f, 10f, 20f)
            quadTo(8.7f, 13.8f, 2.5f, 12.5f)
            quadTo(8.7f, 11.2f, 10f, 5f)
            close()
            moveTo(17.5f, 2.5f)
            quadTo(18.1f, 5.4f, 21f, 6f)
            quadTo(18.1f, 6.6f, 17.5f, 9.5f)
            quadTo(16.9f, 6.6f, 14f, 6f)
            quadTo(16.9f, 5.4f, 17.5f, 2.5f)
            close()
        }
    }.build()

    /** The console's Panel tab: four ROUNDED squares, as iOS's SF "square.grid.2x2" in the bar. */
    val Grid: ImageVector = ImageVector.Builder(
        name = "Grid", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(5.3f, 3.6f); lineTo(9.1f, 3.6f); quadTo(10.8f, 3.6f, 10.8f, 5.3f); lineTo(10.8f, 9.1f); quadTo(10.8f, 10.8f, 9.1f, 10.8f)
            lineTo(5.3f, 10.8f); quadTo(3.6f, 10.8f, 3.6f, 9.1f); lineTo(3.6f, 5.3f); quadTo(3.6f, 3.6f, 5.3f, 3.6f); close()
            moveTo(14.899999999999999f, 3.6f); lineTo(18.7f, 3.6f); quadTo(20.4f, 3.6f, 20.4f, 5.3f); lineTo(20.4f, 9.1f); quadTo(20.4f, 10.8f, 18.7f, 10.8f)
            lineTo(14.899999999999999f, 10.8f); quadTo(13.2f, 10.8f, 13.2f, 9.1f); lineTo(13.2f, 5.3f); quadTo(13.2f, 3.6f, 14.899999999999999f, 3.6f); close()
            moveTo(5.3f, 13.2f); lineTo(9.1f, 13.2f); quadTo(10.8f, 13.2f, 10.8f, 14.899999999999999f); lineTo(10.8f, 18.7f); quadTo(10.8f, 20.4f, 9.1f, 20.4f)
            lineTo(5.3f, 20.4f); quadTo(3.6f, 20.4f, 3.6f, 18.7f); lineTo(3.6f, 14.899999999999999f); quadTo(3.6f, 13.2f, 5.3f, 13.2f); close()
            moveTo(14.899999999999999f, 13.2f); lineTo(18.7f, 13.2f); quadTo(20.4f, 13.2f, 20.4f, 14.899999999999999f); lineTo(20.4f, 18.7f); quadTo(20.4f, 20.4f, 18.7f, 20.4f)
            lineTo(14.899999999999999f, 20.4f); quadTo(13.2f, 20.4f, 13.2f, 18.7f); lineTo(13.2f, 14.899999999999999f); quadTo(13.2f, 13.2f, 14.899999999999999f, 13.2f); close()
        }
    }.build()

    /** SF "bag" — "Sipariş ver" (ledger 201). */
    val Bag: ImageVector = stroked("Bag") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(5f, 8.5f); lineTo(19f, 8.5f); lineTo(20f, 20.5f); lineTo(4f, 20.5f); close()
            moveTo(8.5f, 11.5f); lineTo(8.5f, 7f); arcToRelative(3.5f, 3.5f, 0f, false, true, 7f, 0f); lineTo(15.5f, 11.5f)
        }
    }

    val Tray: ImageVector = stroked("Tray") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
            moveTo(4f, 13f); lineTo(9f, 13f); lineTo(10.5f, 15.5f); lineTo(13.5f, 15.5f)
            lineTo(15f, 13f); lineTo(20f, 13f)
        }
    }

    val Building: ImageVector = stroked("Building") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(5f, 20f); lineTo(5f, 4f); lineTo(14f, 4f); lineTo(14f, 20f)
            moveTo(14f, 9f); lineTo(19f, 9f); lineTo(19f, 20f)
            moveTo(3.5f, 20f); lineTo(20.5f, 20f)
            moveTo(8f, 7.5f); lineTo(11f, 7.5f)
            moveTo(8f, 11f); lineTo(11f, 11f)
            moveTo(8f, 14.5f); lineTo(11f, 14.5f)
        }
    }

    val Bubble: ImageVector = stroked("Bubble") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 16f); lineTo(11f, 16f)
            lineTo(7.5f, 19f); lineTo(7.5f, 16f); lineTo(4f, 16f); close()
        }
    }

    /** SF "graduationcap" — the expert door's icon. */
    val GraduationCap: ImageVector = stroked("GraduationCap") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(2.5f, 9.5f); lineTo(12f, 5f); lineTo(21.5f, 9.5f); lineTo(12f, 14f); close()
            moveTo(6.5f, 11.5f); lineTo(6.5f, 16f)
            quadTo(12f, 20.5f, 17.5f, 16f); lineTo(17.5f, 11.5f)
            moveTo(21.5f, 9.5f); lineTo(21.5f, 15f)
        }
    }

    /** SF "circle.lefthalf.filled" — appearance: system. */
    val HalfCircle: ImageVector = ImageVector.Builder(
        name = "HalfCircle", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
        ) {
            moveTo(3f, 12f)
            arcToRelative(9f, 9f, 0f, true, false, 18f, 0f)
            arcToRelative(9f, 9f, 0f, true, false, -18f, 0f)
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 3f)
            arcToRelative(9f, 9f, 0f, false, false, 0f, 18f)
            close()
        }
    }.build()

    /** SF "sun.max" — appearance: light. */
    val Sun: ImageVector = stroked("Sun") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(8f, 12f)
            arcToRelative(4f, 4f, 0f, true, false, 8f, 0f)
            arcToRelative(4f, 4f, 0f, true, false, -8f, 0f)
            moveTo(12f, 2.5f); lineTo(12f, 5f)
            moveTo(12f, 19f); lineTo(12f, 21.5f)
            moveTo(2.5f, 12f); lineTo(5f, 12f)
            moveTo(19f, 12f); lineTo(21.5f, 12f)
            moveTo(5.3f, 5.3f); lineTo(7f, 7f)
            moveTo(17f, 17f); lineTo(18.7f, 18.7f)
            moveTo(5.3f, 18.7f); lineTo(7f, 17f)
            moveTo(17f, 7f); lineTo(18.7f, 5.3f)
        }
    }

    /** SF "moon" — appearance: dark. */
    val Moon: ImageVector = stroked("Moon") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(20f, 14.5f)
            arcToRelative(8.5f, 8.5f, 0f, true, true, -10.5f, -10.5f)
            arcToRelative(7f, 7f, 0f, false, false, 10.5f, 10.5f)
            close()
        }
    }

    /** SF "questionmark.circle" — waiting questions tile. */
    val QuestionCircle: ImageVector = stroked("QuestionCircle") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3f, 12f)
            arcToRelative(9f, 9f, 0f, true, false, 18f, 0f)
            arcToRelative(9f, 9f, 0f, true, false, -18f, 0f)
            moveTo(9.2f, 9.5f)
            arcToRelative(2.8f, 2.8f, 0f, true, true, 4f, 2.5f)
            quadTo(12f, 12.6f, 12f, 14f)
            moveTo(12f, 17f); lineTo(12f, 17.2f)
        }
    }

    /** SF "play.circle" — the film button under a public Jowi answer (ledger 170). */
    val PlayCircle: ImageVector = stroked("PlayCircle") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3f, 12f)
            arcToRelative(9f, 9f, 0f, true, false, 18f, 0f)
            arcToRelative(9f, 9f, 0f, true, false, -18f, 0f)
            moveTo(10f, 8.5f); lineTo(15.5f, 12f); lineTo(10f, 15.5f); close()
        }
    }

    /** SF "arrow.right.circle" — Jowi's "Bir örnek daha" on a scene answer. */
    val ArrowRightCircle: ImageVector = stroked("ArrowRightCircle") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3f, 12f)
            arcToRelative(9f, 9f, 0f, true, false, 18f, 0f)
            arcToRelative(9f, 9f, 0f, true, false, -18f, 0f)
            moveTo(8f, 12f); lineTo(16f, 12f)
            moveTo(12.5f, 8.5f); lineTo(16f, 12f); lineTo(12.5f, 15.5f)
        }
    }

    /** SF "hand.thumbsdown" — reviews tile. */
    val ThumbsDown: ImageVector = stroked("ThumbsDown") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(7f, 4f); lineTo(16.5f, 4f); lineTo(16.5f, 14f); lineTo(12.5f, 20.5f)
            quadTo(10f, 20f, 10.5f, 17f); lineTo(11f, 14f); lineTo(5.5f, 14f)
            quadTo(3.5f, 14f, 4f, 12f); lineTo(5f, 6f); quadTo(5.3f, 4f, 7f, 4f); close()
            moveTo(16.5f, 4f); lineTo(20f, 4f); lineTo(20f, 14f); lineTo(16.5f, 14f)
        }
    }

    /** SF "eye" — a seat that reads and may not trade (Ekip, ledger 188); always beside its sentence. */
    val Eye: ImageVector = stroked("Eye") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(2.5f, 12f); curveTo(5f, 7.5f, 8.2f, 5.5f, 12f, 5.5f); curveTo(15.8f, 5.5f, 19f, 7.5f, 21.5f, 12f)
            curveTo(19f, 16.5f, 15.8f, 18.5f, 12f, 18.5f); curveTo(8.2f, 18.5f, 5f, 16.5f, 2.5f, 12f); close()
            moveTo(15f, 12f); arcToRelative(3f, 3f, 0f, true, true, -6f, 0f); arcToRelative(3f, 3f, 0f, true, true, 6f, 0f); close()
        }
    }

    /** SF "pencil.line" — knowledge tile. */
    val Pencil: ImageVector = stroked("Pencil") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4f, 16f); lineTo(14.5f, 5.5f); lineTo(18.5f, 9.5f); lineTo(8f, 20f); lineTo(4f, 20f); close()
            moveTo(12f, 20f); lineTo(20.5f, 20f)
        }
    }

    /** SF "chart.bar" — this month. */
    val ChartBars: ImageVector = stroked("ChartBars") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4f, 20f); lineTo(4f, 13f); lineTo(8f, 13f); lineTo(8f, 20f); close()
            moveTo(10f, 20f); lineTo(10f, 7f); lineTo(14f, 7f); lineTo(14f, 20f); close()
            moveTo(16f, 20f); lineTo(16f, 4f); lineTo(20f, 4f); lineTo(20f, 20f); close()
        }
    }

    /** SF "checklist" — setup. */
    val Checklist: ImageVector = stroked("Checklist") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3.5f, 7f); lineTo(5f, 8.5f); lineTo(8f, 5.5f)
            moveTo(11f, 7f); lineTo(20.5f, 7f)
            moveTo(3.5f, 15f); lineTo(5f, 16.5f); lineTo(8f, 13.5f)
            moveTo(11f, 15f); lineTo(20.5f, 15f)
        }
    }

    /** SF "ruler" — a list row's variant ("varyant seçin", "Varyant seç"). */
    val Ruler: ImageVector = stroked("Ruler") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3f, 8f); lineTo(21f, 8f); lineTo(21f, 16f); lineTo(3f, 16f); close()
            moveTo(7f, 8f); lineTo(7f, 11.5f)
            moveTo(11f, 8f); lineTo(11f, 13f)
            moveTo(15f, 8f); lineTo(15f, 11.5f)
            moveTo(19f, 8f); lineTo(19f, 13f)
        }
    }

    /** SF "hand.tap" — a list row waiting for its product ("ürünü seçin"). */
    val HandTap: ImageVector = stroked("HandTap") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(9f, 13f); lineTo(9f, 5.5f)
            arcToRelative(1.5f, 1.5f, 0f, false, true, 3f, 0f)
            lineTo(12f, 11f); lineTo(17.5f, 12f)
            arcToRelative(2f, 2f, 0f, false, true, 1.6f, 2.3f)
            lineTo(18.3f, 18.5f)
            arcToRelative(3f, 3f, 0f, false, true, -3f, 2.5f)
            lineTo(11.5f, 21f)
            arcToRelative(3f, 3f, 0f, false, true, -2.4f, -1.2f)
            lineTo(6f, 15.5f)
            arcToRelative(1.4f, 1.4f, 0f, false, true, 2.2f, -1.7f)
            lineTo(9f, 14.8f)
            moveTo(6f, 4f); lineTo(4.5f, 2.5f)
            moveTo(15f, 4f); lineTo(16.5f, 2.5f)
        }
    }

    /** SF "text.alignleft" — a free-text list row (no catalogue match). */
    val TextLeft: ImageVector = stroked("TextLeft") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4f, 6f); lineTo(20f, 6f)
            moveTo(4f, 10f); lineTo(14f, 10f)
            moveTo(4f, 14f); lineTo(20f, 14f)
            moveTo(4f, 18f); lineTo(12f, 18f)
        }
    }

    /** SF "doc.text.badge.plus" — agreement re-acceptance reminder. */
    val DocPlus: ImageVector = stroked("DocPlus") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(6f, 3.5f); lineTo(14f, 3.5f); lineTo(18.5f, 8f); lineTo(18.5f, 12f)
            moveTo(18.5f, 12f); lineTo(18.5f, 20.5f); lineTo(6f, 20.5f); close()
            moveTo(9f, 12f); lineTo(14f, 12f)
            moveTo(9f, 15.5f); lineTo(14f, 15.5f)
        }
    }

    /** SF "book" — the earnings guide door. */
    val Book: ImageVector = stroked("Book") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(12f, 6.5f)
            quadTo(9f, 4f, 3.5f, 5f); lineTo(3.5f, 18.5f); quadTo(9f, 17.5f, 12f, 20f)
            quadTo(15f, 17.5f, 20.5f, 18.5f); lineTo(20.5f, 5f); quadTo(15f, 4f, 12f, 6.5f)
            lineTo(12f, 20f)
        }
    }

    /** SF "keyboard" — the words as typed, behind the stamp row. */
    val Keyboard: ImageVector = stroked("Keyboard") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3f, 6.5f); lineTo(21f, 6.5f); lineTo(21f, 17.5f); lineTo(3f, 17.5f); close()
            moveTo(6.5f, 10f); lineTo(7f, 10f); moveTo(10f, 10f); lineTo(10.5f, 10f)
            moveTo(13.5f, 10f); lineTo(14f, 10f); moveTo(17f, 10f); lineTo(17.5f, 10f)
            moveTo(8f, 14f); lineTo(16f, 14f)
        }
    }

    /** SF "archivebox" — putting a draft away; never a bin. */
    val Archive: ImageVector = stroked("Archive") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 9f); lineTo(3f, 9f); close()
            moveTo(4.5f, 9f); lineTo(4.5f, 19.5f); lineTo(19.5f, 19.5f); lineTo(19.5f, 9f)
            moveTo(9.5f, 13f); lineTo(14.5f, 13f)
        }
    }

    /** SF "clock". */
    val Clock: ImageVector = stroked("Clock") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3.5f, 12f); arcToRelative(8.5f, 8.5f, 0f, true, false, 17f, 0f); arcToRelative(8.5f, 8.5f, 0f, true, false, -17f, 0f)
            moveTo(12f, 7.5f); lineTo(12f, 12f); lineTo(15f, 14f)
        }
    }

    /** SF "lightbulb" — a hint that starts a choice and locks nothing (ledger 196's vehicle hint). */
    val Lightbulb: ImageVector = stroked("Lightbulb") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            // the glass: a round top narrowing into the neck
            moveTo(9f, 17f); lineTo(9f, 15.2f)
            curveTo(7.2f, 14.1f, 6f, 12.2f, 6f, 10f)
            arcToRelative(6f, 6f, 0f, false, true, 12f, 0f)
            curveTo(18f, 12.2f, 16.8f, 14.1f, 15f, 15.2f)
            lineTo(15f, 17f); close()
            // the base
            moveTo(9.5f, 19.5f); lineTo(14.5f, 19.5f)
            moveTo(10.5f, 21.8f); lineTo(13.5f, 21.8f)
        }
    }

    /** SF "hourglass" — a proposed term card, waiting for the other seat. */
    val Hourglass: ImageVector = stroked("Hourglass") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(6f, 3.5f); lineTo(18f, 3.5f); moveTo(6f, 20.5f); lineTo(18f, 20.5f)
            moveTo(7.5f, 3.5f); lineTo(7.5f, 6.5f); quadTo(7.5f, 9.5f, 12f, 12f); quadTo(16.5f, 9.5f, 16.5f, 6.5f); lineTo(16.5f, 3.5f)
            moveTo(7.5f, 20.5f); lineTo(7.5f, 17.5f); quadTo(7.5f, 14.5f, 12f, 12f); quadTo(16.5f, 14.5f, 16.5f, 17.5f); lineTo(16.5f, 20.5f)
        }
    }

    /** SF "shield". */
    val Shield: ImageVector = stroked("Shield") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(12f, 3f); lineTo(19.5f, 6f); lineTo(19.5f, 11.5f)
            quadTo(19.5f, 17.5f, 12f, 21f); quadTo(4.5f, 17.5f, 4.5f, 11.5f); lineTo(4.5f, 6f); close()
        }
    }

    /** SF "list.clipboard" — a term proposal read from the correspondence. */
    val Clipboard: ImageVector = stroked("Clipboard") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(9f, 5f); lineTo(6f, 5f); lineTo(6f, 21f); lineTo(18f, 21f); lineTo(18f, 5f); lineTo(15f, 5f)
            moveTo(9f, 3.5f); lineTo(15f, 3.5f); lineTo(15f, 6.5f); lineTo(9f, 6.5f); close()
            moveTo(9f, 11f); lineTo(15f, 11f); moveTo(9f, 14.5f); lineTo(15f, 14.5f); moveTo(9f, 18f); lineTo(12.5f, 18f)
        }
    }

    /** SF "arrow.uturn.backward" — returned / withdrawn. */
    val Undo: ImageVector = stroked("Undo") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(8.5f, 5f); lineTo(4f, 9.5f); lineTo(8.5f, 14f)
            moveTo(4f, 9.5f); lineTo(14.5f, 9.5f); arcToRelative(5f, 5f, 0f, false, true, 0f, 10f); lineTo(9f, 19.5f)
        }
    }

    /** SF "creditcard" — Cari, the firm's current accounts. */
    val CreditCard: ImageVector = stroked("CreditCard") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3f, 6f); lineTo(21f, 6f); lineTo(21f, 18f); lineTo(3f, 18f); close()
            moveTo(3f, 10f); lineTo(21f, 10f)
            moveTo(6.5f, 14.5f); lineTo(10f, 14.5f)
        }
    }

    /** SF "calendar" — an open-account term runs on a date, not a lock. */
    val Calendar: ImageVector = stroked("Calendar") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 20f); lineTo(4f, 20f); close()
            moveTo(4f, 10.5f); lineTo(20f, 10.5f)
            moveTo(8.5f, 3.5f); lineTo(8.5f, 7.5f); moveTo(15.5f, 3.5f); lineTo(15.5f, 7.5f)
        }
    }

    /** SF "lock". */
    val Lock: ImageVector = stroked("Lock") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(5.5f, 10.5f); lineTo(18.5f, 10.5f); lineTo(18.5f, 20.5f); lineTo(5.5f, 20.5f); close()
            moveTo(8.5f, 10.5f); lineTo(8.5f, 7.5f); arcToRelative(3.5f, 3.5f, 0f, false, true, 7f, 0f); lineTo(15.5f, 10.5f)
        }
    }

    /** SF "exclamationmark.triangle" — stuck / objection; always beside a word. */
    val Warning: ImageVector = stroked("Warning") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(12f, 4f); lineTo(21f, 19.5f); lineTo(3f, 19.5f); close()
            moveTo(12f, 10f); lineTo(12f, 14.5f); moveTo(12f, 17f); lineTo(12f, 17.2f)
        }
    }

    /** SF "arrow.clockwise" — "Yeniden dene". */
    val Retry: ImageVector = stroked("Retry") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(19.5f, 12f); arcToRelative(7.5f, 7.5f, 0f, true, true, -2.6f, -5.7f)
            moveTo(17.5f, 3f); lineTo(17.5f, 7f); lineTo(13.5f, 7f)
        }
    }

    /** SF "checkmark" — one on the table, two side by side once every seat has seen it. */
    val Check: ImageVector = stroked("Check") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19.5f, 7f)
        }
    }

    /** SF "lock.open" — the money let go. */
    val LockOpen: ImageVector = stroked("LockOpen") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(5.5f, 10.5f); lineTo(18.5f, 10.5f); lineTo(18.5f, 20.5f); lineTo(5.5f, 20.5f); close()
            moveTo(8.5f, 10.5f); lineTo(8.5f, 7.5f); arcToRelative(3.5f, 3.5f, 0f, false, true, 7f, 0f)
        }
    }

    /** SF "xmark.circle" — a change not taken. */
    val Cross: ImageVector = stroked("Cross") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3.5f, 12f); arcToRelative(8.5f, 8.5f, 0f, true, false, 17f, 0f); arcToRelative(8.5f, 8.5f, 0f, true, false, -17f, 0f)
            moveTo(9f, 9f); lineTo(15f, 15f); moveTo(15f, 9f); lineTo(9f, 15f)
        }
    }

    /** The neutral mark for a system line whose kind we do not know. */
    val Dot: ImageVector = stroked("Dot") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4.5f, 12f); arcToRelative(7.5f, 7.5f, 0f, true, false, 15f, 0f); arcToRelative(7.5f, 7.5f, 0f, true, false, -15f, 0f)
            moveTo(9.5f, 12f); arcToRelative(2.5f, 2.5f, 0f, true, false, 5f, 0f); arcToRelative(2.5f, 2.5f, 0f, true, false, -5f, 0f)
        }
    }

    /** SF "magnifyingglass". */
    val Search: ImageVector = stroked("Search") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4f, 10.5f); arcToRelative(6.5f, 6.5f, 0f, true, false, 13f, 0f); arcToRelative(6.5f, 6.5f, 0f, true, false, -13f, 0f)
            moveTo(15.5f, 15.5f); lineTo(20.5f, 20.5f)
        }
    }

    /** SF "bed.double" — a reservation on a Kararlar chip. */
    val Bed: ImageVector = stroked("Bed") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3f, 19f); lineTo(3f, 6f)
            moveTo(3f, 15f); lineTo(21f, 15f); lineTo(21f, 19f)
            moveTo(3f, 12f); lineTo(21f, 12f); lineTo(21f, 15f)
            moveTo(21f, 12f); curveTo(21f, 10f, 19.5f, 9f, 17.5f, 9f); lineTo(11f, 9f); lineTo(11f, 12f)
            moveTo(5f, 10.5f); arcToRelative(1.5f, 1.5f, 0f, true, false, 3f, 0f); arcToRelative(1.5f, 1.5f, 0f, true, false, -3f, 0f)
        }
    }

    /** SF "percent" — a discount on a Kararlar chip (the text never repeats the sign). */
    val Percent: ImageVector = stroked("Percent") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(18.5f, 5.5f); lineTo(5.5f, 18.5f)
            moveTo(5f, 7.5f); arcToRelative(2.5f, 2.5f, 0f, true, false, 5f, 0f); arcToRelative(2.5f, 2.5f, 0f, true, false, -5f, 0f)
            moveTo(14f, 16.5f); arcToRelative(2.5f, 2.5f, 0f, true, false, 5f, 0f); arcToRelative(2.5f, 2.5f, 0f, true, false, -5f, 0f)
        }
    }

    /** SF "doc.on.doc" — Kopyala. */
    val Copy: ImageVector = stroked("Copy") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(8f, 7f); lineTo(19f, 7f); lineTo(19f, 21f); lineTo(8f, 21f); close()
            moveTo(5f, 17f); lineTo(5f, 3f); lineTo(15f, 3f)
        }
    }

    /** SF "arrowshape.turn.up.left" — Yanıtla. */
    val Reply: ImageVector = stroked("Reply") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(10f, 4.5f); lineTo(3f, 11f); lineTo(10f, 17.5f); lineTo(10f, 14f)
            curveTo(15f, 14f, 18.5f, 15.5f, 21f, 19.5f)
            curveTo(20.5f, 13f, 17f, 8.5f, 10f, 8f); close()
        }
    }

    /** SF "tag" — prices the sheet's own row corrected (ledger 81). */
    val Tag: ImageVector = stroked("Tag") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3.5f, 4.5f); lineTo(3.5f, 11f); lineTo(13f, 20.5f); lineTo(20.5f, 13f); lineTo(11f, 3.5f); lineTo(4.5f, 3.5f); close()
            moveTo(7f, 8f); arcToRelative(1.2f, 1.2f, 0f, true, false, 2.4f, 0f); arcToRelative(1.2f, 1.2f, 0f, true, false, -2.4f, 0f)
        }
    }

    /** SF "line.3.horizontal.decrease.circle" — the order search's filters (ledger 172). */
    val Filter: ImageVector = stroked("Filter") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3.5f, 12f); arcToRelative(8.5f, 8.5f, 0f, true, false, 17f, 0f); arcToRelative(8.5f, 8.5f, 0f, true, false, -17f, 0f)
            moveTo(8f, 9f); lineTo(16f, 9f); moveTo(9.5f, 12f); lineTo(14.5f, 12f); moveTo(11f, 15f); lineTo(13f, 15f)
        }
    }

    /** SF "checkmark.circle" — an order completed. */
    val CheckCircle: ImageVector = stroked("CheckCircle") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3.5f, 12f); arcToRelative(8.5f, 8.5f, 0f, true, false, 17f, 0f); arcToRelative(8.5f, 8.5f, 0f, true, false, -17f, 0f)
            moveTo(8f, 12.5f); lineTo(10.8f, 15.2f); lineTo(16f, 9.5f)
        }
    }

    /** SF "minus.circle" — "idare eder". */
    val MinusCircle: ImageVector = stroked("MinusCircle") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3.5f, 12f); arcToRelative(8.5f, 8.5f, 0f, true, false, 17f, 0f); arcToRelative(8.5f, 8.5f, 0f, true, false, -17f, 0f)
            moveTo(8f, 12f); lineTo(16f, 12f)
        }
    }

    /** SF "hand.thumbsup" — ThumbsDown upside down. */
    val ThumbsUp: ImageVector = stroked("ThumbsUp") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(7f, 20f); lineTo(16.5f, 20f); lineTo(16.5f, 10f); lineTo(12.5f, 3.5f)
            quadTo(10f, 4f, 10.5f, 7f); lineTo(11f, 10f); lineTo(5.5f, 10f)
            quadTo(3.5f, 10f, 4f, 12f); lineTo(5f, 18f); quadTo(5.3f, 20f, 7f, 20f); close()
            moveTo(16.5f, 20f); lineTo(20f, 20f); lineTo(20f, 10f); lineTo(16.5f, 10f)
        }
    }

    // --- ledger 187: the driver seat ---

    /** SF "steeringwheel" — Rotam, a driver, the carrier's inner correspondence. */
    val SteeringWheel: ImageVector = stroked("SteeringWheel") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3.5f, 12f); arcToRelative(8.5f, 8.5f, 0f, true, false, 17f, 0f); arcToRelative(8.5f, 8.5f, 0f, true, false, -17f, 0f)
            moveTo(10f, 12f); arcToRelative(2f, 2f, 0f, true, false, 4f, 0f); arcToRelative(2f, 2f, 0f, true, false, -4f, 0f)
            moveTo(3.8f, 10.5f); quadTo(12f, 7.5f, 20.2f, 10.5f)
            moveTo(10.2f, 13.2f); lineTo(6f, 18.5f)
            moveTo(13.8f, 13.2f); lineTo(18f, 18.5f)
        }
    }

    /** SF "pause.circle" — a driver who is busy. */
    val PauseCircle: ImageVector = stroked("PauseCircle") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3.5f, 12f); arcToRelative(8.5f, 8.5f, 0f, true, false, 17f, 0f); arcToRelative(8.5f, 8.5f, 0f, true, false, -17f, 0f)
            moveTo(10f, 9f); lineTo(10f, 15f)
            moveTo(14f, 9f); lineTo(14f, 15f)
        }
    }

    /** SF "arrow.left.arrow.right" — a switch between positions. */
    val Swap: ImageVector = stroked("Swap") {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4f, 8f); lineTo(20f, 8f)
            moveTo(16f, 4f); lineTo(20f, 8f); lineTo(16f, 12f)
            moveTo(20f, 16f); lineTo(4f, 16f)
            moveTo(8f, 12f); lineTo(4f, 16f); lineTo(8f, 20f)
        }
    }

    /** SF "envelope" — an invitation sent. */
    val Envelope: ImageVector = stroked("Envelope") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(3f, 6f); lineTo(21f, 6f); lineTo(21f, 18f); lineTo(3f, 18f); close()
            moveTo(3.5f, 6.5f); lineTo(12f, 13f); lineTo(20.5f, 6.5f)
        }
    }

    /** SF "phone" — call the driver. */
    val Phone: ImageVector = stroked("Phone") {
        path(fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
            moveTo(5f, 4f); lineTo(9f, 4f); lineTo(10.5f, 8.5f); lineTo(8.2f, 10f)
            quadTo(9.8f, 13.6f, 14f, 15.8f); lineTo(15.5f, 13.5f); lineTo(20f, 15f); lineTo(20f, 19f)
            quadTo(20f, 20f, 19f, 20f); quadTo(11f, 19.5f, 7.2f, 15.8f); quadTo(4.5f, 12.5f, 4f, 5f); quadTo(4f, 4f, 5f, 4f); close()
        }
    }
}
