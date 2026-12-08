package com.vex.motion.data

import android.content.Context

/** Satu hasil ekspor yang tampil di "Your Projects". */
data class Project(val uri: String, val w: Int, val h: Int, val time: Long, val name: String)

/** Daftar proyek (hasil yang sudah disimpan ke Galeri). Aman terhadap data rusak. */
class ProjectStore(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("vex_projects", Context.MODE_PRIVATE)

    fun all(): List<Project> = (sp.getString("list", "") ?: "").split("\n").mapNotNull { line ->
        val p = line.split("|", limit = 5)
        if (p.size < 5) null else {
            val t = p[0].toLongOrNull(); val w = p[1].toIntOrNull(); val h = p[2].toIntOrNull()
            if (t == null || w == null || h == null || p[4].isBlank()) null else Project(p[4], w, h, t, p[3])
        }
    }

    fun add(uri: String, w: Int, h: Int, name: String? = null): Project {
        val n = sp.getInt("counter", 0) + 1
        val pr = Project(uri, w, h, System.currentTimeMillis(), name?.trim()?.takeIf { it.isNotEmpty() } ?: "Project $n")
        save(listOf(pr) + all().filter { it.uri != uri }.take(199))
        sp.edit().putInt("counter", n).apply()
        return pr
    }

    fun remove(uri: String) { save(all().filter { it.uri != uri }) }
    fun clear() { save(emptyList()) }

    private fun save(list: List<Project>) {
        val s = list.joinToString("\n") { "${it.time}|${it.w}|${it.h}|${it.name.replace('|', ' ').replace('\n', ' ')}|${it.uri}" }
        sp.edit().putString("list", s).apply()
    }
}
