package com.example.ui.viewer3d

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.domain.model.CubeColor
import com.example.domain.model.CubeColorPalette
import com.example.domain.model.Move
import com.example.domain.model.NxNCubeState
import com.example.domain.model.PyraminxState
import com.example.domain.model.SkewbState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun normalized(): Vec3 {
        val len = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-5f)
        return Vec3(x / len, y / len, z / len)
    }
}

private data class Quad3D(
    val p0: Vec3,
    val p1: Vec3,
    val p2: Vec3,
    val p3: Vec3,
    val color: Color,
    val borderColor: Color,
    val isHighlighted: Boolean = false,
    val faceIdx: Int = -1,
    val stickerIdx: Int = -1,
    val avgDepth: Float = 0f
)

private data class Tri3D(
    val p0: Vec3,
    val p1: Vec3,
    val p2: Vec3,
    val color: Color,
    val borderColor: Color,
    val avgDepth: Float = 0f
)

/**
 * Interactive 3D Rubik NxN Cube Renderer in Jetpack Compose Canvas.
 * Supports:
 * - Smooth drag-to-orbit camera rotation
 * - Pinch / external zoom scale
 * - True 3D animated layer turns for activeMove + activeProgress (0f..1f)
 * - Highlighting error stickers or active move face with directional arrow
 * - Optional sticker tap callback for 3D manual painting
 */
@Composable
fun InteractiveNxN3DCube(
    state: NxNCubeState,
    palette: CubeColorPalette,
    modifier: Modifier = Modifier,
    activeMove: Move? = null,
    animationProgress: Float = 0f,
    zoomScale: Float = 1.0f,
    highlightedStickers: Set<Pair<Int, Int>> = emptySet(),
    resetTrigger: Int = 0,
    onStickerTap: ((faceIdx: Int, stickerIdx: Int) -> Unit)? = null
) {
    var yawDeg by remember { mutableFloatStateOf(-36f) }
    var pitchDeg by remember { mutableFloatStateOf(26f) }

    LaunchedEffect(resetTrigger) {
        if (resetTrigger > 0) {
            yawDeg = -36f
            pitchDeg = 26f
        }
    }

    val renderedQuads = remember { mutableListOf<Pair<List<Offset>, Quad3D>>() }
    val errorGlowColor = MaterialTheme.colorScheme.error
    val highlightCyan = MaterialTheme.colorScheme.primary

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        yawDeg += dragAmount.x * 0.45f
                        pitchDeg = (pitchDeg + dragAmount.y * 0.45f).coerceIn(-80f, 80f)
                    }
                }
                .pointerInput(onStickerTap, state) {
                    if (onStickerTap != null) {
                        detectTapGestures { offset ->
                            // Hit-test topmost drawn quad (reverse order of painter's algorithm)
                            for (i in renderedQuads.indices.reversed()) {
                                val (poly, quad) = renderedQuads[i]
                                if (quad.faceIdx >= 0 && pointInQuad(offset, poly)) {
                                    onStickerTap(quad.faceIdx, quad.stickerIdx)
                                    break
                                }
                            }
                        }
                    }
                }
        ) {
            val n = state.n
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseScale = min(size.width, size.height) * 0.28f * zoomScale

            val yawRad = (yawDeg * PI / 180.0).toFloat()
            val pitchRad = (pitchDeg * PI / 180.0).toFloat()

            // Determine animated move axis & angle
            val moveAngleRad = if (activeMove != null && animationProgress > 0f) {
                val quarterTurns = when (activeMove.turns % 4) {
                    1 -> 1f
                    2 -> 2f
                    3 -> -1f
                    else -> 0f
                }
                quarterTurns * (PI.toFloat() / 2f) * animationProgress
            } else 0f

            val quads = ArrayList<Quad3D>(6 * n * n * 2)
            val half = 1f
            val cellSize = 2f / n
            val gap = cellSize * 0.08f

            // Build all 6 faces of stickers + dark plastic backing tiles
            for (f in 0 until 6) {
                for (r in 0 until n) {
                    for (c in 0 until n) {
                        val stickerIdx = r * n + c
                        val cubeCol = state.faces[f][stickerIdx]
                        val fillColor = palette.colorFor(cubeCol)
                        val isErr = (f to stickerIdx) in highlightedStickers

                        val layerMoved = activeMove != null && isStickerInActiveMove(f, r, c, n, activeMove)

                        // Compute 4 corners of sticker in local [-1, 1]^3 space
                        val corners = stickerCorners3D(f, r, c, n, half, cellSize, gap)
                        val backing = stickerCorners3D(f, r, c, n, half - 0.015f, cellSize, 0f)

                        fun xform(v: Vec3): Vec3 {
                            val rotatedLayer = if (layerMoved && moveAngleRad != 0f) {
                                rotateByMoveAxis(v, activeMove!!, moveAngleRad)
                            } else v
                            return projectCamera(rotatedLayer, yawRad, pitchRad)
                        }

                        val b0 = xform(backing[0]); val b1 = xform(backing[1])
                        val b2 = xform(backing[2]); val b3 = xform(backing[3])
                        if (isFrontFacing(b0, b1, b2)) {
                            quads.add(
                                Quad3D(
                                    b0, b1, b2, b3,
                                    color = Color(0xFF14181F),
                                    borderColor = Color(0xFF0A0D12),
                                    avgDepth = (b0.z + b1.z + b2.z + b3.z) / 4f - 0.01f
                                )
                            )
                        }

                        val s0 = xform(corners[0]); val s1 = xform(corners[1])
                        val s2 = xform(corners[2]); val s3 = xform(corners[3])
                        if (isFrontFacing(s0, s1, s2)) {
                            quads.add(
                                Quad3D(
                                    s0, s1, s2, s3,
                                    color = fillColor,
                                    borderColor = when {
                                        isErr -> errorGlowColor
                                        layerMoved -> highlightCyan
                                        else -> Color(0xFF0D1117)
                                    },
                                    isHighlighted = isErr || layerMoved,
                                    faceIdx = f,
                                    stickerIdx = stickerIdx,
                                    avgDepth = (s0.z + s1.z + s2.z + s3.z) / 4f
                                )
                            )
                        }
                    }
                }
            }

            // Sort back-to-front (smaller z = further away)
            quads.sortBy { it.avgDepth }
            renderedQuads.clear()

            for (q in quads) {
                val p0 = toScreen(q.p0, cx, cy, baseScale)
                val p1 = toScreen(q.p1, cx, cy, baseScale)
                val p2 = toScreen(q.p2, cx, cy, baseScale)
                val p3 = toScreen(q.p3, cx, cy, baseScale)
                val poly = listOf(p0, p1, p2, p3)
                renderedQuads.add(poly to q)

                val path = Path().apply {
                    moveTo(p0.x, p0.y)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    close()
                }
                drawPath(path, color = q.color)
                drawPath(
                    path,
                    color = q.borderColor,
                    style = Stroke(width = if (q.isHighlighted) 3.2f else 1.4f)
                )
            }

            // Draw curved 3D directional rotation arrow when activeMove is shown
            if (activeMove != null && activeMove.baseFace in listOf('U', 'D', 'R', 'L', 'F', 'B')) {
                drawRotationArcHint(activeMove, yawRad, pitchRad, cx, cy, baseScale, highlightCyan)
            }
        }
    }
}

private fun DrawScope.drawRotationArcHint(
    move: Move,
    yawRad: Float,
    pitchRad: Float,
    cx: Float,
    cy: Float,
    scale: Float,
    arrowColor: Color
) {
    val axis = moveAxisVec(move.baseFace)
    val cwSign = when (move.turns % 4) {
        3 -> -1f
        else -> 1f
    }
    val tangentA = when (move.baseFace) {
        'U', 'D' -> Vec3(1f, 0f, 0f)
        'R', 'L' -> Vec3(0f, 1f, 0f)
        else -> Vec3(1f, 0f, 0f)
    }
    val tangentB = axis.cross(tangentA).normalized()
    val dist = 1.18f
    val radius = 0.56f
    val steps = 16
    val startAngle = -0.35f * PI.toFloat()
    val endAngle = 0.45f * PI.toFloat()

    val pts = (0..steps).map { i ->
        val t = i.toFloat() / steps
        val ang = (startAngle + (endAngle - startAngle) * t) * (-cwSign)
        val p3 = axis * dist + tangentA * (cos(ang) * radius) + tangentB * (sin(ang) * radius)
        val cam = projectCamera(p3, yawRad, pitchRad)
        toScreen(cam, cx, cy, scale)
    }

    val arcPath = Path().apply {
        moveTo(pts.first().x, pts.first().y)
        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
    }
    drawPath(arcPath, color = arrowColor, style = Stroke(width = 6f, cap = StrokeCap.Round))

    // Arrowhead at end
    val tip = pts.last()
    val prev = pts[pts.size - 2]
    val dir = (tip - prev)
    val len = sqrt(dir.x * dir.x + dir.y * dir.y).coerceAtLeast(1f)
    val ux = dir.x / len
    val uy = dir.y / len
    val px = -uy
    val py = ux
    val headSize = 16f
    drawLine(
        color = arrowColor,
        start = tip,
        end = Offset(tip.x - ux * headSize + px * headSize * 0.6f, tip.y - uy * headSize + py * headSize * 0.6f),
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = arrowColor,
        start = tip,
        end = Offset(tip.x - ux * headSize - px * headSize * 0.6f, tip.y - uy * headSize - py * headSize * 0.6f),
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )
}

private fun stickerCorners3D(
    face: Int,
    r: Int,
    c: Int,
    n: Int,
    dist: Float,
    cellSize: Float,
    gap: Float
): Array<Vec3> {
    val u0 = -1f + c * cellSize + gap
    val u1 = -1f + (c + 1) * cellSize - gap
    val v0 = -1f + r * cellSize + gap
    val v1 = -1f + (r + 1) * cellSize - gap

    // Right-handed cube space: +X = Right, +Y = Up, +Z = Front
    return when (face) {
        0 -> arrayOf( // U (+Y): row 0 is B(-Z), row n-1 is F(+Z), col 0 is L(-X)
            Vec3(u0, dist, v0), Vec3(u0, dist, v1), Vec3(u1, dist, v1), Vec3(u1, dist, v0)
        )
        1 -> arrayOf( // R (+X): row 0 is U(+Y), col 0 is F(+Z), col n-1 is B(-Z)
            Vec3(dist, -v0, -u0), Vec3(dist, -v1, -u0), Vec3(dist, -v1, -u1), Vec3(dist, -v0, -u1)
        )
        2 -> arrayOf( // F (+Z): row 0 is U(+Y), col 0 is L(-X), col n-1 is R(+X)
            Vec3(u0, -v0, dist), Vec3(u0, -v1, dist), Vec3(u1, -v1, dist), Vec3(u1, -v0, dist)
        )
        3 -> arrayOf( // D (-Y): row 0 is F(+Z), row n-1 is B(-Z), col 0 is L(-X)
            Vec3(u0, -dist, -v0), Vec3(u0, -dist, -v1), Vec3(u1, -dist, -v1), Vec3(u1, -dist, -v0)
        )
        4 -> arrayOf( // L (-X): row 0 is U(+Y), col 0 is B(-Z), col n-1 is F(+Z)
            Vec3(-dist, -v0, u0), Vec3(-dist, -v1, u0), Vec3(-dist, -v1, u1), Vec3(-dist, -v0, u1)
        )
        else -> arrayOf( // B (-Z): row 0 is U(+Y), col 0 is R(+X), col n-1 is L(-X)
            Vec3(-u0, -v0, -dist), Vec3(-u0, -v1, -dist), Vec3(-u1, -v1, -dist), Vec3(-u1, -v0, -dist)
        )
    }
}

private fun isStickerInActiveMove(f: Int, r: Int, c: Int, n: Int, move: Move): Boolean {
    val startLayer = if (move.isSliceOnly) move.layerDepth - 1 else 0
    val endLayer = (move.layerDepth - 1).coerceIn(0, n - 1)
    val layers = startLayer..endLayer

    return when (move.baseFace) {
        'x', 'y', 'z' -> true
        'M' -> if (n >= 3) isStickerInLayerL(f, r, c, n, 1) else false
        'E' -> if (n >= 3) isStickerInLayerD(f, r, c, n, 1) else false
        'S' -> if (n >= 3) isStickerInLayerF(f, r, c, n, 1) else false
        'U' -> layers.any { layer ->
            (f == 0 && layer == 0) || (f == 3 && layer == n - 1) ||
                (f in listOf(1, 2, 4, 5) && r == layer)
        }
        'D' -> layers.any { layer -> isStickerInLayerD(f, r, c, n, layer) }
        'R' -> layers.any { layer ->
            (f == 1 && layer == 0) || (f == 4 && layer == n - 1) ||
                (f in listOf(0, 2, 3) && c == n - 1 - layer) ||
                (f == 5 && c == layer)
        }
        'L' -> layers.any { layer -> isStickerInLayerL(f, r, c, n, layer) }
        'F' -> layers.any { layer -> isStickerInLayerF(f, r, c, n, layer) }
        'B' -> layers.any { layer ->
            (f == 5 && layer == 0) || (f == 2 && layer == n - 1) ||
                (f == 0 && r == layer) || (f == 3 && r == n - 1 - layer) ||
                (f == 1 && c == n - 1 - layer) || (f == 4 && c == layer)
        }
        else -> false
    }
}

private fun isStickerInLayerD(f: Int, r: Int, c: Int, n: Int, layer: Int): Boolean =
    (f == 3 && layer == 0) || (f == 0 && layer == n - 1) ||
        (f in listOf(1, 2, 4, 5) && r == n - 1 - layer)

private fun isStickerInLayerL(f: Int, r: Int, c: Int, n: Int, layer: Int): Boolean =
    (f == 4 && layer == 0) || (f == 1 && layer == n - 1) ||
        (f in listOf(0, 2, 3) && c == layer) ||
        (f == 5 && c == n - 1 - layer)

private fun isStickerInLayerF(f: Int, r: Int, c: Int, n: Int, layer: Int): Boolean =
    (f == 2 && layer == 0) || (f == 5 && layer == n - 1) ||
        (f == 0 && r == n - 1 - layer) || (f == 3 && r == layer) ||
        (f == 4 && c == n - 1 - layer) || (f == 1 && c == layer)

private fun moveAxisVec(baseFace: Char): Vec3 = when (baseFace) {
    'U', 'y' -> Vec3(0f, 1f, 0f)
    'D', 'E' -> Vec3(0f, -1f, 0f)
    'R', 'x' -> Vec3(1f, 0f, 0f)
    'L', 'M' -> Vec3(-1f, 0f, 0f)
    'F', 'S', 'z' -> Vec3(0f, 0f, 1f)
    'B' -> Vec3(0f, 0f, -1f)
    else -> Vec3(0f, 1f, 0f)
}

private fun rotateByMoveAxis(v: Vec3, move: Move, angleRad: Float): Vec3 {
    val k = moveAxisVec(move.baseFace)
    // Rodrigues rotation formula around axis k by -angleRad (CW looking at +k)
    val theta = -angleRad
    val cosT = cos(theta)
    val sinT = sin(theta)
    return v * cosT + k.cross(v) * sinT + k * (k.dot(v) * (1f - cosT))
}

private fun projectCamera(v: Vec3, yaw: Float, pitch: Float): Vec3 {
    val x1 = v.x * cos(yaw) + v.z * sin(yaw)
    val z1 = -v.x * sin(yaw) + v.z * cos(yaw)
    val y2 = v.y * cos(pitch) - z1 * sin(pitch)
    val z2 = v.y * sin(pitch) + z1 * cos(pitch)
    return Vec3(x1, y2, z2)
}

private fun toScreen(v: Vec3, cx: Float, cy: Float, scale: Float): Offset {
    val persp = 4.6f / (4.6f - v.z)
    return Offset(cx + v.x * scale * persp, cy - v.y * scale * persp)
}

private fun isFrontFacing(a: Vec3, b: Vec3, c: Vec3): Boolean {
    val ab = b - a
    val ac = c - a
    return ab.cross(ac).z > 0f
}

private fun pointInQuad(pt: Offset, poly: List<Offset>): Boolean {
    var inside = false
    var j = poly.size - 1
    for (i in poly.indices) {
        val xi = poly[i].x; val yi = poly[i].y
        val xj = poly[j].x; val yj = poly[j].y
        val intersect = ((yi > pt.y) != (yj > pt.y)) &&
            (pt.x < (xj - xi) * (pt.y - yi) / ((yj - yi).let { if (abs(it) < 1e-5f) 1e-5f else it }) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}

/**
 * Interactive 3D Tetrahedron renderer for PyraminxState.
 */
@Composable
fun InteractivePyraminx3DView(
    state: PyraminxState,
    palette: CubeColorPalette,
    modifier: Modifier = Modifier,
    zoomScale: Float = 1.0f
) {
    var yawDeg by remember { mutableFloatStateOf(-28f) }
    var pitchDeg by remember { mutableFloatStateOf(18f) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    yawDeg += drag.x * 0.45f
                    pitchDeg = (pitchDeg + drag.y * 0.45f).coerceIn(-80f, 80f)
                }
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f + 16f
        val scale = min(size.width, size.height) * 0.30f * zoomScale
        val yawRad = (yawDeg * PI / 180.0).toFloat()
        val pitchRad = (pitchDeg * PI / 180.0).toFloat()

        // Regular tetrahedron vertices: Top (U), Front-Left (L), Front-Right (R), Back (B)
        val vTop = Vec3(0f, 1.05f, 0f)
        val vFL = Vec3(-0.95f, -0.60f, 0.72f)
        val vFR = Vec3(0.95f, -0.60f, 0.72f)
        val vBack = Vec3(0f, -0.60f, -0.95f)

        // Face definitions: (apex, bottomLeft, bottomRight)
        val faceVerts = arrayOf(
            Triple(vTop, vFL, vFR),   // 0: Front
            Triple(vTop, vBack, vFL), // 1: Left
            Triple(vTop, vFR, vBack), // 2: Right
            Triple(vBack, vFL, vFR)   // 3: Bottom
        )

        val tris = ArrayList<Tri3D>(36)
        for (f in 0 until 4) {
            val (a, b, c) = faceVerts[f]
            fun interp(u: Float, v: Float): Vec3 =
                a * (1f - u) + (b * (1f - v) + c * v) * u

            // 9 sub-triangles per face in row-major order 0..8
            val subVerts = listOf(
                Triple(interp(0f, 0f), interp(1f / 3f, 0f), interp(1f / 3f, 1f)), // 0
                Triple(interp(1f / 3f, 0f), interp(2f / 3f, 0f), interp(2f / 3f, 0.5f)), // 1
                Triple(interp(2f / 3f, 0.5f), interp(1f / 3f, 1f), interp(1f / 3f, 0f)), // 2
                Triple(interp(1f / 3f, 1f), interp(2f / 3f, 0.5f), interp(2f / 3f, 1f)), // 3
                Triple(interp(2f / 3f, 0f), interp(1f, 0f), interp(1f, 1f / 3f)), // 4
                Triple(interp(1f, 1f / 3f), interp(2f / 3f, 0.5f), interp(2f / 3f, 0f)), // 5
                Triple(interp(2f / 3f, 0.5f), interp(1f, 1f / 3f), interp(1f, 2f / 3f)), // 6
                Triple(interp(1f, 2f / 3f), interp(2f / 3f, 1f), interp(2f / 3f, 0.5f)), // 7
                Triple(interp(2f / 3f, 1f), interp(1f, 2f / 3f), interp(1f, 1f)) // 8
            )

            subVerts.forEachIndexed { idx, (p0, p1, p2) ->
                val center = (p0 + p1 + p2) * (1f / 3f)
                val q0 = projectCamera(center + (p0 - center) * 0.90f, yawRad, pitchRad)
                val q1 = projectCamera(center + (p1 - center) * 0.90f, yawRad, pitchRad)
                val q2 = projectCamera(center + (p2 - center) * 0.90f, yawRad, pitchRad)
                tris.add(
                    Tri3D(
                        q0, q1, q2,
                        color = palette.colorFor(state.faces[f][idx]),
                        borderColor = Color(0xFF0D1117),
                        avgDepth = (q0.z + q1.z + q2.z) / 3f
                    )
                )
            }
        }
        tris.sortBy { it.avgDepth }
        for (tri in tris) {
            val s0 = toScreen(tri.p0, cx, cy, scale)
            val s1 = toScreen(tri.p1, cx, cy, scale)
            val s2 = toScreen(tri.p2, cx, cy, scale)
            val path = Path().apply {
                moveTo(s0.x, s0.y)
                lineTo(s1.x, s1.y)
                lineTo(s2.x, s2.y)
                close()
            }
            drawPath(path, color = tri.color)
            drawPath(path, color = tri.borderColor, style = Stroke(width = 2f))
        }
    }
}

/**
 * Interactive 3D Skewb Renderer with diagonal diamond centers and corner triangles.
 */
@Composable
fun InteractiveSkewb3DView(
    state: SkewbState,
    palette: CubeColorPalette,
    modifier: Modifier = Modifier,
    zoomScale: Float = 1.0f
) {
    var yawDeg by remember { mutableFloatStateOf(-36f) }
    var pitchDeg by remember { mutableFloatStateOf(26f) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    yawDeg += drag.x * 0.45f
                    pitchDeg = (pitchDeg + drag.y * 0.45f).coerceIn(-80f, 80f)
                }
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val scale = min(size.width, size.height) * 0.28f * zoomScale
        val yawRad = (yawDeg * PI / 180.0).toFloat()
        val pitchRad = (pitchDeg * PI / 180.0).toFloat()

        // For each of the 6 faces, draw 1 center diamond + 4 corner triangles
        val tris = ArrayList<Tri3D>(48)
        for (f in 0 until 6) {
            val (tl, tr, br, bl) = when (f) {
                0 -> listOf(Vec3(-1f, 1f, -1f), Vec3(1f, 1f, -1f), Vec3(1f, 1f, 1f), Vec3(-1f, 1f, 1f))
                1 -> listOf(Vec3(1f, 1f, 1f), Vec3(1f, 1f, -1f), Vec3(1f, -1f, -1f), Vec3(1f, -1f, 1f))
                2 -> listOf(Vec3(-1f, 1f, 1f), Vec3(1f, 1f, 1f), Vec3(1f, -1f, 1f), Vec3(-1f, -1f, 1f))
                3 -> listOf(Vec3(-1f, -1f, 1f), Vec3(1f, -1f, 1f), Vec3(1f, -1f, -1f), Vec3(-1f, -1f, -1f))
                4 -> listOf(Vec3(-1f, 1f, -1f), Vec3(-1f, 1f, 1f), Vec3(-1f, -1f, 1f), Vec3(-1f, -1f, -1f))
                else -> listOf(Vec3(1f, 1f, -1f), Vec3(-1f, 1f, -1f), Vec3(-1f, -1f, -1f), Vec3(1f, -1f, -1f))
            }
            val topMid = (tl + tr) * 0.5f
            val rightMid = (tr + br) * 0.5f
            val botMid = (br + bl) * 0.5f
            val leftMid = (bl + tl) * 0.5f

            val centerColor = palette.colorFor(state.faces[f][0])
            val centerTris = listOf(
                Triple(topMid, rightMid, botMid),
                Triple(topMid, botMid, leftMid)
            )
            for ((a, b, c) in centerTris) {
                val qa = projectCamera(a, yawRad, pitchRad)
                val qb = projectCamera(b, yawRad, pitchRad)
                val qc = projectCamera(c, yawRad, pitchRad)
                if (isFrontFacing(qa, qb, qc)) {
                    tris.add(Tri3D(qa, qb, qc, centerColor, Color(0xFF0D1117), (qa.z + qb.z + qc.z) / 3f))
                }
            }
            val cornerPieces = listOf(
                Triple(tl, topMid, leftMid) to state.faces[f][1],
                Triple(topMid, tr, rightMid) to state.faces[f][2],
                Triple(rightMid, br, botMid) to state.faces[f][3],
                Triple(leftMid, botMid, bl) to state.faces[f][4]
            )
            for ((pts, col) in cornerPieces) {
                val qa = projectCamera(pts.first, yawRad, pitchRad)
                val qb = projectCamera(pts.second, yawRad, pitchRad)
                val qc = projectCamera(pts.third, yawRad, pitchRad)
                if (isFrontFacing(qa, qb, qc)) {
                    tris.add(
                        Tri3D(
                            qa, qb, qc,
                            palette.colorFor(col),
                            Color(0xFF0D1117),
                            (qa.z + qb.z + qc.z) / 3f
                        )
                    )
                }
            }
        }
        tris.sortBy { it.avgDepth }
        for (tri in tris) {
            val s0 = toScreen(tri.p0, cx, cy, scale)
            val s1 = toScreen(tri.p1, cx, cy, scale)
            val s2 = toScreen(tri.p2, cx, cy, scale)
            val path = Path().apply {
                moveTo(s0.x, s0.y); lineTo(s1.x, s1.y); lineTo(s2.x, s2.y); close()
            }
            drawPath(path, color = tri.color)
            drawPath(path, color = tri.borderColor, style = Stroke(width = 2.2f))
        }
    }
}
