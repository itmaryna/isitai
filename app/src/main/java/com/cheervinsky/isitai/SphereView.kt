package com.cheervinsky.isitai

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.*

/**
 * Represents a sphere with 1000 divisions (25x40 grid).
 * Each division can have its own color.
 */
data class SphereDivision(
    val row: Int,      // 0-24 (latitude)
    val col: Int,      // 0-39 (longitude)
    val color: Color = Color.White
) {
    fun copy(color: Color = this.color) = SphereDivision(row, col, color)
}

@Composable
fun SphereView(
    modifier: Modifier = Modifier,
    divisions: List<SphereDivision> = createDefaultDivisions(),
    onDivisionClick: ((Int, Int) -> Unit)? = null,
    rotationSpeed: Float = 1f // Rotation speed multiplier
) {
    // Base rotation offset (manual rotation from user)
    var baseRotationOffset by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragStartRotation by remember { mutableStateOf(0f) }
    var cumulativeDragRotation by remember { mutableStateOf(0f) }
    
    // Animate rotation continuously
    val infiniteTransition = rememberInfiniteTransition(label = "sphere_rotation")
    val autoRotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (30000 / rotationSpeed).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    // Always trigger popup on tap, regardless of which division
                    if (onDivisionClick != null) {
                        // Just pass any valid row/col to trigger the popup
                        onDivisionClick(0, 0)
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        // Capture the current total rotation when drag starts
                        dragStartRotation = (autoRotationAngle + baseRotationOffset) % 360f
                        cumulativeDragRotation = 0f
                    },
                    onDrag = { change, dragAmount ->
                        // Calculate rotation based on horizontal drag (left/right)
                        // Sensitivity: pixels to degrees conversion
                        val sensitivity = 1.2f // Adjust this to make rotation faster/slower
                        val rotationDelta = dragAmount.x * sensitivity
                        cumulativeDragRotation += rotationDelta
                    },
                    onDragEnd = {
                        isDragging = false
                        // Update base offset to include the drag rotation
                        baseRotationOffset = (dragStartRotation + cumulativeDragRotation) % 360f
                        cumulativeDragRotation = 0f
                    }
                )
            }
    ) {
        val centerX = size.width / 2f
        // Position sphere at the top - start from top with radius offset
        val radius = minOf(size.width, size.height) * 0.45f // Slightly smaller
        val centerY = radius - 80f // Move even higher, closer to the icon
        
        // Calculate total rotation
        val totalRotation = if (isDragging) {
            // When dragging, use start rotation + cumulative drag
            (dragStartRotation + cumulativeDragRotation) % 360f
        } else {
            // When not dragging, combine auto rotation with base offset
            (autoRotationAngle + baseRotationOffset) % 360f
        }
        
        drawSphereWithDivisions(
            centerX = centerX,
            centerY = centerY,
            radius = radius,
            divisions = divisions,
            rotationZ = Math.toRadians(totalRotation.toDouble()) // Rotate around vertical Z axis
        )
    }
}

/**
 * Creates default 1000 divisions (25 rows × 40 columns)
 * All divisions start with white color for wireframe appearance
 */
fun createDefaultDivisions(): List<SphereDivision> {
    return (0 until 25).flatMap { row ->
        (0 until 40).map { col ->
            SphereDivision(row = row, col = col, color = Color.White)
        }
    }
}

/**
 * Draws a sphere with divisions on the canvas
 */
private fun DrawScope.drawSphereWithDivisions(
    centerX: Float,
    centerY: Float,
    radius: Float,
    divisions: List<SphereDivision>,
    rotationZ: Double = 0.0
) {
    val rows = 25
    val cols = 40
    
    // Create list of divisions with their 3D positions for depth sorting
    data class DivisionWithDepth(
        val division: SphereDivision,
        val depth: Float,
        val path: Path
    )
    
    val divisionsWithDepth = mutableListOf<DivisionWithDepth>()
    
    // Calculate paths and depths for all divisions
    for (division in divisions) {
        if (division.row >= rows || division.col >= cols) continue
        
        val pathData = createDivisionPathWithDepth(
            centerX = centerX,
            centerY = centerY,
            radius = radius,
            row = division.row,
            col = division.col,
            totalRows = rows,
            totalCols = cols,
            rotationZ = rotationZ
        )
        
        if (pathData != null) {
            divisionsWithDepth.add(
                DivisionWithDepth(
                    division = division,
                    depth = pathData.depth,
                    path = pathData.path
                )
            )
        }
    }
    
    // Sort by depth (back to front) for proper rendering
    divisionsWithDepth.sortBy { it.depth }
    
    // Draw divisions from back to front
    for (item in divisionsWithDepth) {
        // Only draw if facing forward (z > 0 means it's visible)
        if (item.depth > -radius * 0.5f) {
            // Draw filled division with its color (semi-transparent for wireframe visibility)
            // If color is white, make it more transparent to show wireframe
            val alpha = if (item.division.color == Color.White) 0.3f else 0.7f
            drawPath(
                path = item.path,
                color = item.division.color.copy(alpha = alpha)
            )
            
            // Draw border (only if not white to avoid overdrawing wireframe)
            if (item.division.color != Color.White) {
                drawPath(
                    path = item.path,
                    color = item.division.color,
                    style = Stroke(width = 3f)
                )
            }
        }
    }
    
    // Draw the wireframe lines for better visibility
    drawWireframe(
        centerX = centerX,
        centerY = centerY,
        radius = radius,
        rows = rows,
        cols = cols,
        rotationZ = rotationZ
    )
}

/**
 * Data class to hold path and depth information
 */
private data class PathWithDepth(val path: Path, val depth: Float)

/**
 * Creates a path for a single division on the sphere with rotation and depth calculation
 */
private fun createDivisionPathWithDepth(
    centerX: Float,
    centerY: Float,
    radius: Float,
    row: Int,
    col: Int,
    totalRows: Int,
    totalCols: Int,
    rotationZ: Double
): PathWithDepth? {
    val path = Path()
    
    // Calculate angles for this division
    val latStart = PI * (row.toDouble() / totalRows - 0.5)  // -π/2 to π/2
    val latEnd = PI * ((row + 1).toDouble() / totalRows - 0.5)
    val lonStart = 2 * PI * (col.toDouble() / totalCols)     // 0 to 2π
    val lonEnd = 2 * PI * ((col + 1).toDouble() / totalCols)
    
    // Project 3D sphere coordinates to 2D screen coordinates with rotation
    fun projectTo2D(lat: Double, lon: Double): Pair<Offset, Float> {
        // Calculate 3D position on sphere
        val x3d = radius * cos(lat) * cos(lon)
        val y3d = radius * cos(lat) * sin(lon)
        val z3d = radius * sin(lat)
        
        // Apply rotation around Z axis (vertical rotation like a globe)
        val cosZ = cos(rotationZ)
        val sinZ = sin(rotationZ)
        val xAfterZ = x3d * cosZ - y3d * sinZ
        val yAfterZ = x3d * sinZ + y3d * cosZ
        val zAfterZ = z3d
        
        // Apply tilt to view from the side (rotate around X axis by -90 degrees)
        val tiltAngle = -PI / 2.0  // -90 degrees to view from side
        val cosX = cos(tiltAngle)
        val sinX = sin(tiltAngle)
        val xRotated = xAfterZ
        val yRotated = yAfterZ * cosX - zAfterZ * sinX
        val zRotated = yAfterZ * sinX + zAfterZ * cosX
        
        // Perspective projection for more realistic 3D look
        val perspective = 1000f
        val scale = (perspective / (perspective + zRotated.toFloat())).toFloat()
        
        val x2d = centerX + xRotated.toFloat() * scale
        val y2d = centerY + yRotated.toFloat() * scale
        
        return Pair(Offset(x2d, y2d), zRotated.toFloat())
    }
    
    // Create the four corners of the division with depth
    val corners = listOf(
        projectTo2D(latStart, lonStart),
        projectTo2D(latStart, lonEnd),
        projectTo2D(latEnd, lonEnd),
        projectTo2D(latEnd, lonStart)
    )
    
    // Calculate average depth for sorting
    val avgDepth = corners.map { it.second }.average().toFloat()
    
    // Draw the division as a quadrilateral
    val offsets = corners.map { it.first }
    path.moveTo(offsets[0].x, offsets[0].y)
    for (i in 1 until offsets.size) {
        path.lineTo(offsets[i].x, offsets[i].y)
    }
    path.close()
    
    return PathWithDepth(path, avgDepth)
}

/**
 * Draws wireframe lines for the sphere with rotation
 */
private fun DrawScope.drawWireframe(
    centerX: Float,
    centerY: Float,
    radius: Float,
    rows: Int,
    cols: Int,
    rotationZ: Double
) {
    val perspective = 1000f
    
    // Helper function to project 3D to 2D with rotation
    fun projectTo2D(x3d: Double, y3d: Double, z3d: Double): Offset {
        // Apply rotation around Z axis (vertical rotation like a globe)
        val cosZ = cos(rotationZ)
        val sinZ = sin(rotationZ)
        val xAfterZ = x3d * cosZ - y3d * sinZ
        val yAfterZ = x3d * sinZ + y3d * cosZ
        val zAfterZ = z3d
        
        // Apply tilt to view from the side (rotate around X axis by -90 degrees)
        val tiltAngle = -PI / 2.0  // -90 degrees to view from side
        val cosX = cos(tiltAngle)
        val sinX = sin(tiltAngle)
        val xRotated = xAfterZ
        val yRotated = yAfterZ * cosX - zAfterZ * sinX
        val zRotated = yAfterZ * sinX + zAfterZ * cosX
        
        // Perspective projection
        val scale = (perspective / (perspective + zRotated.toFloat())).toFloat()
        
        val x2d = centerX + xRotated.toFloat() * scale
        val y2d = centerY + yRotated.toFloat() * scale
        
        return Offset(x2d, y2d)
    }
    
    // Draw latitude lines (horizontal circles)
    for (row in 0..rows) {
        val lat = PI * (row.toDouble() / rows - 0.5)
        val path = Path()
        var first = true
        
        for (col in 0..cols) {
            val lon = 2 * PI * (col.toDouble() / cols)
            val x3d = radius * cos(lat) * cos(lon)
            val y3d = radius * cos(lat) * sin(lon)
            val z3d = radius * sin(lat)
            
            val offset = projectTo2D(x3d, y3d, z3d)
            
            if (first) {
                path.moveTo(offset.x, offset.y)
                first = false
            } else {
                path.lineTo(offset.x, offset.y)
            }
        }
        
        drawPath(path, Color.White.copy(alpha = 0.4f), style = Stroke(width = 2.5f))
    }
    
    // Draw longitude lines (vertical circles)
    for (col in 0 until cols) {
        val lon = 2 * PI * (col.toDouble() / cols)
        val path = Path()
        var first = true
        
        for (row in 0..rows) {
            val lat = PI * (row.toDouble() / rows - 0.5)
            val x3d = radius * cos(lat) * cos(lon)
            val y3d = radius * cos(lat) * sin(lon)
            val z3d = radius * sin(lat)
            
            val offset = projectTo2D(x3d, y3d, z3d)
            
            if (first) {
                path.moveTo(offset.x, offset.y)
                first = false
            } else {
                path.lineTo(offset.x, offset.y)
            }
        }
        
        drawPath(path, Color.White.copy(alpha = 0.4f), style = Stroke(width = 2.5f))
    }
}

/**
 * Helper function to update division color by row and column
 */
fun List<SphereDivision>.updateDivisionColor(row: Int, col: Int, color: Color): List<SphereDivision> {
    return map { division ->
        if (division.row == row && division.col == col) {
            division.copy(color = color)
        } else {
            division
        }
    }
}

/**
 * Helper function to get a division by row and column
 */
fun List<SphereDivision>.getDivision(row: Int, col: Int): SphereDivision? {
    return firstOrNull { it.row == row && it.col == col }
}

/**
 * Helper function to color a percentage of divisions with a specific color
 * @param percentage The percentage of divisions to color (0.0 to 1.0, e.g., 0.3 for 30%)
 * @param color The color to apply
 * @return A new list with the specified percentage of divisions colored
 */
fun List<SphereDivision>.colorPercentage(percentage: Float, color: Color): List<SphereDivision> {
    require(percentage in 0f..1f) { "Percentage must be between 0.0 and 1.0" }
    
    val totalDivisions = this.size
    val divisionsToColor = (totalDivisions * percentage).toInt()
    
    // Create a shuffled list of indices
    val indices = this.indices.shuffled().take(divisionsToColor).toSet()
    
    return mapIndexed { index, division ->
        if (indices.contains(index)) {
            division.copy(color = color)
        } else {
            division
        }
    }
}

/**
 * Finds which division contains the given tap point
 * Returns (row, col) if found, null otherwise
 */
private fun findDivisionAtPoint(
    tapX: Float,
    tapY: Float,
    centerX: Float,
    centerY: Float,
    radius: Float,
    divisions: List<SphereDivision>,
    rotationZ: Double
): Pair<Int, Int>? {
    val rows = 25
    val cols = 40
    
    // Helper to project 3D to 2D (same as in createDivisionPathWithDepth)
    fun projectTo2D(lat: Double, lon: Double): Pair<Offset, Float> {
        val x3d = radius * cos(lat) * cos(lon)
        val y3d = radius * cos(lat) * sin(lon)
        val z3d = radius * sin(lat)
        
        val cosZ = cos(rotationZ)
        val sinZ = sin(rotationZ)
        val xAfterZ = x3d * cosZ - y3d * sinZ
        val yAfterZ = x3d * sinZ + y3d * cosZ
        val zAfterZ = z3d
        
        val tiltAngle = -PI / 2.0
        val cosX = cos(tiltAngle)
        val sinX = sin(tiltAngle)
        val xRotated = xAfterZ
        val yRotated = yAfterZ * cosX - zAfterZ * sinX
        val zRotated = yAfterZ * sinX + zAfterZ * cosX
        
        val perspective = 1000f
        val scale = (perspective / (perspective + zRotated.toFloat())).toFloat()
        
        val x2d = centerX + xRotated.toFloat() * scale
        val y2d = centerY + yRotated.toFloat() * scale
        
        return Pair(Offset(x2d, y2d), zRotated.toFloat())
    }
    
    // Check divisions from front to back (reverse depth order)
    // We want to find the frontmost division that contains the point
    val divisionsWithDepth = divisions.mapNotNull { division ->
        if (division.row >= rows || division.col >= cols) return@mapNotNull null
        
        val latStart = PI * (division.row.toDouble() / rows - 0.5)
        val latEnd = PI * ((division.row + 1).toDouble() / rows - 0.5)
        val lonStart = 2 * PI * (division.col.toDouble() / cols)
        val lonEnd = 2 * PI * ((division.col + 1).toDouble() / cols)
        
        val corners = listOf(
            projectTo2D(latStart, lonStart),
            projectTo2D(latStart, lonEnd),
            projectTo2D(latEnd, lonEnd),
            projectTo2D(latEnd, lonStart)
        )
        
        val avgDepth = corners.map { it.second }.average().toFloat()
        val offsets = corners.map { it.first }
        
        // Check if tap point is inside this division (using point-in-polygon test)
        if (isPointInPolygon(Offset(tapX, tapY), offsets) && avgDepth > -radius * 0.5f) {
            Pair(division, avgDepth)
        } else {
            null
        }
    }
    
    // Return the frontmost division (highest depth)
    return divisionsWithDepth.maxByOrNull { it.second }?.first?.let { 
        Pair(it.row, it.col) 
    }
}

/**
 * Point-in-polygon test using ray casting algorithm
 */
private fun isPointInPolygon(point: Offset, polygon: List<Offset>): Boolean {
    if (polygon.size < 3) return false
    
    var inside = false
    var j = polygon.size - 1
    
    for (i in polygon.indices) {
        val xi = polygon[i].x
        val yi = polygon[i].y
        val xj = polygon[j].x
        val yj = polygon[j].y
        
        val intersect = ((yi > point.y) != (yj > point.y)) &&
                (point.x < (xj - xi) * (point.y - yi) / (yj - yi) + xi)
        
        if (intersect) inside = !inside
        j = i
    }
    
    return inside
}

