package com.sham.missions

import kotlin.math.*

const val SEDAN = 0
const val TAXI = 1
const val SUV = 2
const val PICKUP = 3
const val VAN = 4
const val CLASSIC = 5
const val CAR_TYPES = 6

private const val GLASS_COLOR = 0x16232E
private const val CHROME = 0xC9CED4

/** هياكل سيارات ثلاثية الأبعاد بمقاطع ناعمة. المقدمة باتجاه +z */
object Cars {
    const val WHEEL_R = 0.39f
    fun axle(type: Int) = if (type == VAN) 1.6f else 1.45f
    fun half(type: Int) = if (type == SUV || type == VAN) 0.98f else 0.93f

    // محطات الجانب: z، أسفل، خط الشبابيك، السقف
    private fun profile(type: Int): Array<FloatArray> = when (type) {
        SUV -> arrayOf(s(-2.3f, .55f, 1.0f, 1.0f), s(-2.22f, .42f, 1.18f, 1.45f), s(-1.95f, .38f, 1.18f, 1.86f), s(-.3f, .38f, 1.15f, 1.9f),
            s(.55f, .38f, 1.14f, 1.82f), s(1.1f, .38f, 1.12f, 1.12f), s(2.05f, .4f, 1.02f, 1.02f), s(2.32f, .52f, .8f, .8f))
        PICKUP -> arrayOf(s(-2.55f, .55f, 1.05f, 1.05f), s(-2.45f, .45f, 1.1f, 1.1f), s(-.62f, .4f, 1.1f, 1.1f), s(-.55f, .4f, 1.12f, 1.82f),
            s(.55f, .4f, 1.1f, 1.8f), s(1.12f, .4f, 1.08f, 1.08f), s(2.05f, .42f, 1.0f, 1.0f), s(2.32f, .52f, .8f, .8f))
        VAN -> arrayOf(s(-2.45f, .55f, 1.2f, 1.5f), s(-2.38f, .4f, 1.25f, 2.12f), s(-1.0f, .38f, 1.25f, 2.2f), s(1.2f, .38f, 1.22f, 2.16f),
            s(1.75f, .38f, 1.18f, 1.9f), s(2.3f, .4f, 1.12f, 1.14f), s(2.45f, .55f, .85f, .85f))
        CLASSIC -> arrayOf(s(-2.35f, .5f, .92f, .92f), s(-2.2f, .38f, 1.02f, 1.02f), s(-1.25f, .34f, 1.04f, 1.04f), s(-.95f, .34f, 1.03f, 1.5f),
            s(.35f, .34f, 1.02f, 1.52f), s(.72f, .34f, 1.01f, 1.01f), s(2.15f, .36f, .98f, .98f), s(2.34f, .48f, .82f, .82f))
        else -> arrayOf(s(-2.3f, .5f, .84f, .84f), s(-2.18f, .36f, .99f, .99f), s(-1.5f, .32f, 1.03f, 1.03f), s(-1.35f, .32f, 1.03f, 1.05f),
            s(-.72f, .32f, 1.0f, 1.47f), s(-.15f, .32f, .99f, 1.52f), s(.45f, .32f, .98f, 1.45f), s(1.12f, .32f, .96f, .97f),
            s(1.9f, .34f, .88f, .88f), s(2.2f, .37f, .79f, .79f), s(2.32f, .47f, .66f, .66f))
    }

    private fun s(z: Float, b: Float, belt: Float, roof: Float) = floatArrayOf(z, b, belt, roof)

    fun body(g: Geo, type: Int, color: Int) {
        val ctrl = profile(type)
        val axle = axle(type)
        val hw = half(type)
        // محطات كثيرة حتى تطلع أقواس العجلات مدورة
        val zs = ArrayList<Float>()
        ctrl.forEach { zs.add(it[0]) }
        for (side in intArrayOf(-1, 1)) for (k in -4..4) zs.add(side * axle + k * 0.11f)
        zs.sort()
        val z = zs.filterIndexed { i, v -> (i == 0 || v - zs[i - 1] > 0.02f) && v >= ctrl.first()[0] && v <= ctrl.last()[0] }
        val n = z.size
        val pts = 9
        val px = Array(n) { FloatArray(pts) }
        val py = Array(n) { FloatArray(pts) }
        val cabin = BooleanArray(n)
        val roofs = FloatArray(n)
        for (i in 0 until n) {
            var k = 0
            while (k < ctrl.size - 2 && z[i] > ctrl[k + 1][0]) k++
            val a = ctrl[k]; val b = ctrl[k + 1]
            val t = ((z[i] - a[0]) / (b[0] - a[0])).coerceIn(0f, 1f)
            var bottom = a[1] + (b[1] - a[1]) * t
            val belt = a[2] + (b[2] - a[2]) * t
            val roof = a[3] + (b[3] - a[3]) * t
            for (w in floatArrayOf(-axle, axle)) {
                val d = z[i] - w
                if (abs(d) < 0.43f) bottom = max(bottom, WHEEL_R + sqrt(0.43f * 0.43f - d * d))
            }
            // تضييق بسيط عند المقدمة والمؤخرة
            val e = abs(z[i]) / (ctrl.last()[0] + 0.15f)
            val w = hw * (1f - 0.16f * e * e * e * e)
            val top = max(belt, bottom + 0.1f)
            cabin[i] = roof > belt + 0.06f
            roofs[i] = roof
            val xs = floatArrayOf(0f, 0.86f, 0.98f, 1f, 0.97f, 0.9f)
            val ys = floatArrayOf(bottom, bottom, bottom + 0.12f, max((bottom + top) / 2 + 0.05f, bottom + 0.14f), max(top - 0.07f, bottom + 0.16f), top)
            for (p in 0..5) { px[i][p] = w * xs[p]; py[i][p] = ys[p] }
            if (cabin[i]) {
                val rw = if (type == VAN || type == SUV) 0.84f else 0.76f
                px[i][6] = w * rw; py[i][6] = roof - 0.08f
                px[i][7] = w * (rw - 0.13f); py[i][7] = roof
                px[i][8] = 0f; py[i][8] = roof + 0.03f
            } else {
                px[i][6] = w * 0.72f; py[i][6] = top + 0.025f
                px[i][7] = w * 0.42f; py[i][7] = top + 0.045f
                px[i][8] = 0f; py[i][8] = top + 0.052f
            }
        }
        // نواظم ناعمة من فروقات الشبكة
        val nx = Array(n) { FloatArray(pts) }; val ny = Array(n) { FloatArray(pts) }; val nz = Array(n) { FloatArray(pts) }
        for (i in 0 until n) for (p in 0 until pts) {
            val ax = px[i][min(p + 1, pts - 1)] - px[i][max(p - 1, 0)]
            val ay = py[i][min(p + 1, pts - 1)] - py[i][max(p - 1, 0)]
            val i0 = max(i - 1, 0); val i1 = min(i + 1, n - 1)
            val bx = px[i1][p] - px[i0][p]; val by = py[i1][p] - py[i0][p]; val bz = z[i1] - z[i0]
            var x = ay * bz
            var y = -ax * bz
            var w = ax * by - ay * bx
            if (p == pts - 1) x = 0f
            val l = sqrt(x * x + y * y + w * w).coerceAtLeast(1e-6f)
            nx[i][p] = x / l; ny[i][p] = y / l; nz[i][p] = w / l
        }
        fun v(i: Int, p: Int, side: Int, c: Int, f: Int) =
            g.vert(px[i][p] * side, py[i][p], z[i], nx[i][p] * side, ny[i][p], nz[i][p], 0.5f, 0.5f, c, WHITE, f)
        for (i in 0 until n - 1) for (p in 0 until pts - 1) {
            val inCab = cabin[i] && cabin[i + 1]
            val slope = abs(roofs[i + 1] - roofs[i]) / max(z[i + 1] - z[i], 0.01f)
            val mid = (z[i] + z[i + 1]) / 2
            val pillar = abs(mid + 0.18f) < 0.08f || (type == VAN && abs(mid + 1.25f) < 0.08f)
            val glass = (inCab && p == 5 && !pillar) || (p >= 6 && slope > 0.3f && slope < 4f && (cabin[i] || cabin[i + 1]) && mid > -1.6f)
            val c = when {
                p < 2 -> 0x0D0D0E
                glass -> GLASS_COLOR
                else -> color
            }
            val f = if (p < 2) 0 else GLOSS
            for (side in intArrayOf(-1, 1)) {
                val a = v(i, p, side, c, f); val b = v(i + 1, p, side, c, f)
                val d = v(i + 1, p + 1, side, c, f); val e = v(i, p + 1, side, c, f)
                if (side > 0) { g.tri(a, d, b); g.tri(a, e, d) } else { g.tri(a, b, d); g.tri(a, d, e) }
            }
        }
        // إغلاق المقدمة والمؤخرة
        for (end in intArrayOf(0, n - 1)) {
            val dir = if (end == 0) -1f else 1f
            val cy = (py[end][0] + py[end][8]) / 2
            val m = g.vert(0f, cy, z[end], 0f, 0f, dir, 0.5f, 0.5f, color, WHITE, GLOSS)
            for (side in intArrayOf(-1, 1)) for (p in 0 until pts - 1) {
                val a = g.vert(px[end][p] * side, py[end][p], z[end], 0f, 0f, dir, 0.5f, 0.5f, color, WHITE, GLOSS)
                val b = g.vert(px[end][p + 1] * side, py[end][p + 1], z[end], 0f, 0f, dir, 0.5f, 0.5f, color, WHITE, GLOSS)
                if (side * dir > 0) g.tri(m, a, b) else g.tri(m, b, a)
            }
        }
        details(g, type, color, z.first(), z.last(), hw, axle)
    }

    private fun details(g: Geo, type: Int, color: Int, back: Float, front: Float, hw: Float, axle: Float) {
        val nose = front + 0.02f
        // شبك أمامي وإطار كروم
        g.box(0f, 0.62f, nose, 0.72f, 0.2f, 0.04f, 0x0B0B0C)
        for (k in 0..2) g.box(0f, 0.56f + k * 0.06f, nose + 0.025f, 0.7f, 0.014f, 0.01f, CHROME, flags = GLOSS)
        g.box(0f, 0.45f, nose - 0.01f, hw * 1.7f, 0.13f, 0.08f, 0x141416, flags = GLOSS)
        g.box(0f, 0.55f, back - 0.02f, hw * 1.75f, 0.16f, 0.08f, 0x141416, flags = GLOSS)
        g.box(0f, 0.46f, nose + 0.04f, 0.46f, 0.11f, 0.02f, 0xF2F2F2)
        g.box(0f, 0.72f, back - 0.03f, 0.46f, 0.11f, 0.02f, 0xF2F2F2)
        for (side in intArrayOf(-1, 1)) {
            val x = side * hw * 0.62f
            g.ball(x, 0.67f, front - 0.01f, 0.17f, 0.075f, 0.06f, 0xE8F0F6, flags = GLOSS)
            g.ball(x, 0.67f, front + 0.02f, 0.11f, 0.05f, 0.05f, 0xFFF2C8, flags = LIT_NIGHT or GLOSS)
            g.box(x, 0.82f, back - 0.01f, 0.3f, 0.13f, 0.06f, 0x8E0A0A, flags = GLOSS)
            g.box(x, 0.82f, back - 0.045f, 0.22f, 0.07f, 0.01f, 0xD01818, flags = LIT_NIGHT)
            // المرايا ومسكات الأبواب
            val mz = if (type == VAN) 1.75f else if (type == CLASSIC) 0.62f else 0.95f
            g.box(side * (hw + 0.1f), if (type == SUV || type == PICKUP) 1.22f else if (type == VAN) 1.3f else 1.06f, mz, 0.16f, 0.11f, 0.09f, color, flags = GLOSS)
            g.box(side * hw, 0.86f, 0.05f, 0.025f, 0.03f, 0.16f, CHROME, flags = GLOSS)
            g.box(side * hw, 0.86f, -0.9f, 0.025f, 0.03f, 0.16f, CHROME, flags = GLOSS)
            g.box(side * hw * 0.99f, 0.42f, 0f, 0.05f, 0.12f, axle * 2 - 1.0f, 0x111112)
            for (wz in floatArrayOf(-axle, axle)) g.box(side * (hw - 0.34f), 0.52f, wz, 0.34f, 0.5f, 0.86f, 0x060606)
        }
        when (type) {
            TAXI -> {
                g.box(0f, 1.63f, -0.15f, 0.52f, 0.17f, 0.22f, 0xFFD028, flags = LIT_NIGHT or GLOSS)
                for (side in intArrayOf(-1, 1)) for (k in -6..6) if (k % 2 == 0) g.box(side * (hw + 0.002f), 0.7f, k * 0.17f, 0.008f, 0.07f, 0.16f, 0x101010)
            }
            PICKUP -> {
                for (side in intArrayOf(-1, 1)) g.box(side * (hw - 0.06f), 1.24f, -1.55f, 0.09f, 0.24f, 1.85f, color, flags = GLOSS)
                g.box(0f, 1.24f, -2.45f, hw * 1.9f, 0.24f, 0.09f, color, flags = GLOSS)
                for (k in 0..2) g.box(-0.4f + k * 0.4f, 1.3f, -1.4f - (k % 2) * 0.4f, 0.36f, 0.36f, 0.42f, 0xA47A48, WOOD, 1f)
            }
            SUV, VAN -> for (side in intArrayOf(-1, 1)) g.box(side * 0.55f, if (type == SUV) 1.95f else 2.26f, -0.5f, 0.05f, 0.05f, 1.7f, 0x202022, flags = GLOSS)
            CLASSIC -> {
                g.box(0f, 0.82f, front - 0.05f, 0.5f, 0.22f, 0.06f, CHROME, flags = GLOSS)
                g.ball(0f, 1.04f, front - 0.2f, 0.03f, 0.07f, 0.03f, CHROME, flags = GLOSS)
            }
        }
    }

    /** عجلة حول المحور x، وجهها الخارجي باتجاه +x */
    fun wheel(g: Geo) {
        val seg = 18
        fun revolve(profile: FloatArray, color: Int, flags: Int) {
            val rows = profile.size / 2
            val base = g.verts
            for (r in 0 until rows) {
                val a = max(r - 1, 0); val b = min(r + 1, rows - 1)
                val dx = profile[b * 2] - profile[a * 2]; val dr = profile[b * 2 + 1] - profile[a * 2 + 1]
                val l = sqrt(dx * dx + dr * dr).coerceAtLeast(1e-6f)
                for (k in 0..seg) {
                    val t = k * 2 * PI.toFloat() / seg
                    val c = cos(t); val s = sin(t)
                    g.vert(profile[r * 2], c * profile[r * 2 + 1], s * profile[r * 2 + 1], -dr / l, c * dx / l, s * dx / l, 0.5f, 0.5f, color, WHITE, flags)
                }
            }
            for (r in 0 until rows - 1) for (k in 0 until seg) {
                val a = base + r * (seg + 1) + k
                val b = a + seg + 1
                g.tri(a, b + 1, b); g.tri(a, a + 1, b + 1)
            }
        }
        revolve(floatArrayOf(-0.11f, 0.22f, -0.135f, 0.33f, -0.1f, WHEEL_R, 0.1f, WHEEL_R, 0.135f, 0.33f, 0.11f, 0.245f), 0x121214, 0)
        revolve(floatArrayOf(0.1f, 0.25f, 0.125f, 0.24f, 0.07f, 0.215f, 0.035f, 0.19f, 0.035f, 0.001f), 0x8E959C, GLOSS)
        for (k in 0 until 5) {
            val a = k * 2 * PI.toFloat() / 5
            val c = cos(a); val s = sin(a)
            fun p(r: Float, t: Float) = floatArrayOf(c * r - s * t, s * r + c * t)
            val q = arrayOf(p(0.04f, -0.035f), p(0.23f, -0.022f), p(0.23f, 0.022f), p(0.04f, 0.035f))
            val ids = IntArray(4) { g.vert(0.11f, q[it][0], q[it][1], 1f, 0f, 0f, 0.5f, 0.5f, CHROME, WHITE, GLOSS) }
            g.tri(ids[0], ids[1], ids[2]); g.tri(ids[0], ids[2], ids[3])
        }
        g.ball(0.115f, 0f, 0f, 0.03f, 0.065f, 0.065f, 0x3A3F45, flags = GLOSS, seg = 8, rings = 5)
    }

    /** سيارة كاملة ثابتة (مركونة) داخل المخزن [g] */
    fun parked(g: Geo, x: Float, z: Float, yaw: Float, type: Int, color: Int) {
        g.frame(x, 0f, z, yaw)
        body(g, type, color)
        val a = yaw * PI.toFloat() / 180
        val axle = axle(type)
        val hw = half(type) - 0.14f
        for (side in intArrayOf(-1, 1)) for (end in intArrayOf(-1, 1)) {
            val lx = side * hw; val lz = end * axle
            g.frame(x + lx * cos(a) + lz * sin(a), WHEEL_R, z - lx * sin(a) + lz * cos(a), yaw + if (side < 0) 180f else 0f)
            wheel(g)
        }
    }
}
