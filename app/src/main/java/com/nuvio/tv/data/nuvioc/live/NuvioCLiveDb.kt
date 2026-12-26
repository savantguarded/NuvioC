package com.nuvio.tv.data.nuvioc.live

// [fork] Nuvio C round 111 LIVE_TV_111: channels, groups and the guide on the TV's storage. Screens read only the part they show.

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.nuvio.tv.core.nuvioc.live.LiveChannel
import com.nuvio.tv.core.nuvioc.live.LiveGroup
import com.nuvio.tv.core.nuvioc.live.LiveProgram
import com.nuvio.tv.core.nuvioc.live.LiveRaw
import com.nuvio.tv.core.nuvioc.live.NuvioCLiveRules

class NuvioCLiveDb(context: Context) : SQLiteOpenHelper(context, "nuvio_c_live.db", null, 1) {
    override fun onConfigure(db: SQLiteDatabase) { db.enableWriteAheadLogging() }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE ch (id INTEGER PRIMARY KEY, pid TEXT NOT NULL, k TEXT NOT NULL, num INTEGER, name TEXT, q INTEGER, grp TEXT, logo TEXT, link TEXT, hdr TEXT, epg TEXT, gid TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE INDEX ch_grp ON ch(pid, grp)")
        db.execSQL("CREATE INDEX ch_key ON ch(pid, k)")
        db.execSQL("CREATE INDEX ch_gid ON ch(gid)")
        db.execSQL("CREATE TABLE grp (pid TEXT, name TEXT, ord INTEGER, cnt INTEGER, kept INTEGER, PRIMARY KEY(pid, name))")
        db.execSQL("CREATE TABLE prog (gid TEXT NOT NULL, s INTEGER, e INTEGER, t TEXT, d TEXT, c TEXT, i TEXT)")
        db.execSQL("CREATE INDEX prog_gid ON prog(gid, s)")
        db.execSQL("CREATE INDEX prog_time ON prog(s)")
        db.execSQL("CREATE TABLE inbox (gid TEXT, s INTEGER, e INTEGER, t TEXT, d TEXT, c TEXT, i TEXT)")
        db.execSQL("CREATE TABLE fix (ckey TEXT PRIMARY KEY, gid TEXT)")
        db.execSQL("CREATE TABLE guide_ch (src TEXT, xid TEXT, name TEXT, PRIMARY KEY(src, xid))")
        db.execSQL("CREATE TABLE art (t TEXT PRIMARY KEY, back TEXT, logo TEXT, txt TEXT, meta TEXT, at INTEGER)")
    }

    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) = Unit

    // ---- channels ----

    /** Replaces a provider's channels in one go; if reading fails, what was there before stays. Returns how many came in. */
    fun importChannels(pid: String, read: (add: (LiveRaw) -> Unit) -> Unit): Int {
        val db = writableDatabase
        val kept = HashSet<String>(); var known = false
        db.rawQuery("SELECT name, kept FROM grp WHERE pid = ?", arrayOf(pid)).use { while (it.moveToNext()) { known = true; if (it.getInt(1) == 1) kept += it.getString(0) } }
        val guide = HashMap<String, String>() // the guide a channel already had stays until the next guide update
        db.rawQuery("SELECT k, gid FROM ch WHERE pid = ? AND gid <> ''", arrayOf(pid)).use { while (it.moveToNext()) guide[it.getString(0)] = it.getString(1) }
        val counts = LinkedHashMap<String, Int>()
        var n = 0
        db.beginTransactionNonExclusive()
        try {
            db.delete("ch", "pid = ?", arrayOf(pid))
            db.compileStatement("INSERT INTO ch (pid, k, num, name, q, grp, logo, link, hdr, epg, gid) VALUES (?,?,?,?,?,?,?,?,?,?,?)").use { st ->
                read { r ->
                    val m = NuvioCLiveRules.name(r.name)
                    st.bindString(1, pid); st.bindString(2, m.key); st.bindLong(3, r.num.toLong()); st.bindString(4, m.base); st.bindLong(5, m.quality.toLong())
                    st.bindString(6, r.group); st.bindString(7, r.logo); st.bindString(8, r.link)
                    st.bindString(9, r.headers.entries.joinToString("\n") { "${it.key}: ${it.value}" }); st.bindString(10, r.epg); st.bindString(11, guide[m.key].orEmpty())
                    st.executeInsert()
                    counts[r.group] = (counts[r.group] ?: 0) + 1
                    n++
                }
            }
            if (n == 0) throw com.nuvio.tv.core.nuvioc.live.LiveFailure(com.nuvio.tv.core.nuvioc.live.LiveFail.EMPTY)
            db.delete("grp", "pid = ?", arrayOf(pid))
            // a small list needs no choosing; a big one starts with nothing kept until groups are picked
            val all = !known && n <= 1_500 && counts.size <= 14
            counts.entries.forEachIndexed { i, (g, c) ->
                db.insert("grp", null, ContentValues().apply { put("pid", pid); put("name", g); put("ord", i); put("cnt", c); put("kept", if (all || g in kept) 1 else 0) })
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
        return n
    }

    fun groups(pid: String?, keptOnly: Boolean): List<LiveGroup> {
        val where = listOfNotNull(pid?.let { "pid = ?" }, if (keptOnly) "kept = 1" else null).joinToString(" AND ").ifEmpty { "1" }
        return readableDatabase.rawQuery("SELECT name, SUM(cnt), MAX(kept) FROM grp WHERE $where GROUP BY name ORDER BY MIN(ord)", listOfNotNull(pid).toTypedArray())
            .use { c -> buildList { while (c.moveToNext()) add(LiveGroup(c.getString(0), c.getInt(1), c.getInt(2) == 1)) } }
    }

    fun keep(names: Set<String>) {
        val db = writableDatabase
        db.beginTransactionNonExclusive()
        try {
            db.execSQL("UPDATE grp SET kept = 0")
            db.compileStatement("UPDATE grp SET kept = 1 WHERE name = ?").use { st -> names.forEach { st.bindString(1, it); st.executeUpdateDelete() } }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    private fun row(c: Cursor) = NuvioCLiveRules.Row(c.getString(1), c.getInt(2), c.getString(3), c.getInt(4), c.getString(6), c.getString(7), c.getString(8), c.getString(9))

    private fun channels(where: String, args: Array<String>, limit: Int = Int.MAX_VALUE): List<LiveChannel> =
        readableDatabase.rawQuery("SELECT pid, k, num, name, q, grp, logo, link, hdr, gid FROM ch WHERE $where ORDER BY id LIMIT $limit", args).use { c ->
            val by = LinkedHashMap<Pair<String, String>, MutableList<NuvioCLiveRules.Row>>()
            while (c.moveToNext()) by.getOrPut(c.getString(0) to c.getString(5)) { ArrayList() }.add(row(c))
            by.flatMap { (k, rows) -> NuvioCLiveRules.merge(k.first, k.second, rows) }
        }

    fun inGroup(group: String, pid: String? = null): List<LiveChannel> = if (pid == null) channels("grp = ?", arrayOf(group)) else channels("grp = ? AND pid = ?", arrayOf(group, pid))

    /** By key, in the order asked for; a channel listed in several groups comes back once. */
    fun byKeys(keys: List<String>): List<LiveChannel> {
        if (keys.isEmpty()) return emptyList()
        val found = HashMap<String, LiveChannel>()
        keys.chunked(150).forEach { part ->
            val q = part.joinToString(" OR ") { "(pid = ? AND k = ?)" }
            val args = part.flatMap { listOf(it.substringBefore('|'), it.substringAfter('|')) }.toTypedArray()
            channels(q, args).forEach { ch -> found.putIfAbsent(ch.key, ch) }
        }
        return keys.mapNotNull { found[it] }
    }

    fun byGid(gids: Collection<String>): List<LiveChannel> = gids.chunked(300).flatMap { p -> channels("gid IN (${p.joinToString(",") { "?" }})", p.toTypedArray()) }
        .let { byKeys(it.map { c -> c.key }.distinct()) }

    private val kept = "(SELECT 1 FROM grp WHERE grp.pid = ch.pid AND grp.name = ch.grp AND grp.kept = 1)"

    fun searchChannels(text: String, limit: Int): List<LiveChannel> =
        channels("name LIKE ? ESCAPE '\\' AND EXISTS $kept", arrayOf("%" + like(text) + "%"), limit * 3).distinctBy { it.key }.take(limit)

    fun searchPrograms(text: String, now: Long, limit: Int): List<Pair<String, LiveProgram>> = readableDatabase.rawQuery(
        "SELECT s, e, t, d, c, i, gid FROM prog WHERE t LIKE ? ESCAPE '\\' AND e > ? AND s < ? ORDER BY s LIMIT $limit",
        arrayOf("%" + like(text) + "%", now.toString(), (now + 3 * 86_400_000L).toString())
    ).use { c -> buildList { while (c.moveToNext()) add(c.getString(6) to program(c)) } }

    private fun like(t: String) = t.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    fun removeProvider(pid: String) {
        val db = writableDatabase
        db.beginTransactionNonExclusive()
        try {
            db.delete("ch", "pid = ?", arrayOf(pid)); db.delete("grp", "pid = ?", arrayOf(pid))
            db.delete("prog", "gid >= ? AND gid < ?", arrayOf("$pid|", "$pid}")); db.delete("guide_ch", "src = ?", arrayOf(pid))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    // ---- the guide ----

    private fun program(c: Cursor) = LiveProgram(c.getLong(0), c.getLong(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5))

    /** Full listings for these guide ids. */
    fun programs(gids: Collection<String>, from: Long, to: Long): Map<String, List<LiveProgram>> {
        val out = HashMap<String, MutableList<LiveProgram>>()
        gids.filter { it.isNotEmpty() }.distinct().chunked(300).forEach { p ->
            readableDatabase.rawQuery(
                "SELECT s, e, t, d, c, i, gid FROM prog WHERE gid IN (${p.joinToString(",") { "?" }}) AND s < $to AND e > $from ORDER BY gid, s", p.toTypedArray()
            ).use { c -> while (c.moveToNext()) out.getOrPut(c.getString(6)) { ArrayList() }.add(program(c)) }
        }
        return out
    }

    /** Walks everything on between two times, one row in memory at a time; for finding games. */
    fun eachOn(from: Long, to: Long, on: (gid: String, start: Long, end: Long, title: String, text: String) -> Unit) = readableDatabase.rawQuery(
        "SELECT gid, s, e, t, d FROM prog WHERE s > ? AND s < ? AND e > ?", arrayOf((from - 6 * 3_600_000L).toString(), to.toString(), from.toString())
    ).use { c -> while (c.moveToNext()) on(c.getString(0), c.getLong(1), c.getLong(2), c.getString(3), c.getString(4)) }

    /** Round 125: only what starts in [window], so finding one evening's games does not read the whole day. */
    fun eachStarting(window: LongRange, on: (gid: String, start: Long, end: Long, title: String, text: String) -> Unit) = readableDatabase.rawQuery(
        "SELECT gid, s, e, t, substr(d, 1, 220) FROM prog WHERE s >= ? AND s <= ?", arrayOf(window.first.toString(), window.last.toString())
    ).use { c -> while (c.moveToNext()) on(c.getString(0), c.getLong(1), c.getLong(2), c.getString(3).orEmpty(), c.getString(4).orEmpty()) }

    /** Every kept channel's key and name. */
    fun eachKept(on: (key: String, name: String) -> Unit) = readableDatabase.rawQuery("SELECT DISTINCT pid, k, name FROM ch WHERE EXISTS $kept", null)
        .use { c -> while (c.moveToNext()) on("${c.getString(0)}|${c.getString(1)}", c.getString(2)) }

    /** Kept channels as (key, provider guide id, name key, fixed guide id); used to decide which listings to store. */
    fun keptForGuide(pid: String, each: (id: Long, epg: String, nameKey: String, fixed: String?) -> Unit) {
        val fixes = HashMap<String, String>()
        readableDatabase.rawQuery("SELECT ckey, gid FROM fix", null).use { while (it.moveToNext()) fixes[it.getString(0)] = it.getString(1) }
        readableDatabase.rawQuery("SELECT id, epg, k FROM ch WHERE pid = ? AND EXISTS $kept", arrayOf(pid)).use { while (it.moveToNext()) each(it.getLong(0), it.getString(1), it.getString(2), fixes["$pid|${it.getString(2)}"]) }
    }

    /**
     * Programmes go to a side table in small batches while the guide downloads, so nothing else that saves has to wait minutes
     * for it; links and names are held and written at the end.
     */
    class GuideWriter internal constructor(private val db: SQLiteDatabase, private val src: String) {
        private val st = db.compileStatement("INSERT INTO inbox (gid, s, e, t, d, c, i) VALUES (?,?,?,?,?,?,?)")
        private val batch = ArrayList<Pair<String, LiveProgram>>(BATCH)
        internal val links = LinkedHashMap<Long, String>()
        internal val names = LinkedHashMap<String, String>()
        fun add(xid: String, p: LiveProgram) { batch.add(xid to p); if (batch.size >= BATCH) flush() }
        fun link(channel: Long, xid: String) { links[channel] = if (xid.isEmpty()) "" else "$src|$xid" }
        fun name(xid: String, name: String) { names[xid] = name }
        internal fun flush() {
            if (batch.isEmpty()) return
            db.beginTransactionNonExclusive()
            try {
                batch.forEach { (xid, p) ->
                    st.bindString(1, "$src|$xid"); st.bindLong(2, p.start); st.bindLong(3, p.end); st.bindString(4, p.title); st.bindString(5, p.text); st.bindString(6, p.kind); st.bindString(7, p.icon)
                    st.executeInsert()
                }
                db.setTransactionSuccessful()
            } finally { db.endTransaction(); batch.clear() }
        }
        internal fun close() = st.close()
        private companion object { const val BATCH = 1_000 }
    }

    /** Replaces one source's guide in one go; a failed read keeps the old one. */
    fun importGuide(src: String, write: (GuideWriter) -> Int): Int {
        val db = writableDatabase
        db.delete("inbox", null, null)
        val w = GuideWriter(db, src)
        try {
            val n = write(w)
            w.flush()
            if (n > 0) {
                db.beginTransactionNonExclusive()
                try {
                    db.delete("prog", "gid >= ? AND gid < ?", arrayOf("$src|", "$src}"))
                    db.delete("guide_ch", "src = ?", arrayOf(src))
                    db.execSQL("INSERT INTO prog (gid, s, e, t, d, c, i) SELECT gid, s, e, t, d, c, i FROM inbox")
                    db.compileStatement("UPDATE ch SET gid = ? WHERE id = ?").use { st -> w.links.forEach { (id, gid) -> st.bindString(1, gid); st.bindLong(2, id); st.executeUpdateDelete() } }
                    db.compileStatement("INSERT OR REPLACE INTO guide_ch (src, xid, name) VALUES (?,?,?)").use { st -> w.names.forEach { (xid, name) -> st.bindString(1, src); st.bindString(2, xid); st.bindString(3, name); st.executeInsert() } }
                    db.setTransactionSuccessful()
                } finally { db.endTransaction() }
            }
            return n
        } finally { w.close(); db.delete("inbox", null, null) }
    }

    fun guideNames(text: String, limit: Int): List<Pair<String, String>> = readableDatabase.rawQuery(
        "SELECT src, xid, name FROM guide_ch WHERE name LIKE ? ESCAPE '\\' ORDER BY name LIMIT $limit", arrayOf("%" + like(text) + "%")
    ).use { c -> buildList { while (c.moveToNext()) add("${c.getString(0)}|${c.getString(1)}" to c.getString(2)) } }

    fun fixGuide(channelKey: String, gid: String) {
        writableDatabase.insertWithOnConflict("fix", null, ContentValues().apply { put("ckey", channelKey); put("gid", gid) }, SQLiteDatabase.CONFLICT_REPLACE)
        writableDatabase.execSQL("UPDATE ch SET gid = ? WHERE pid = ? AND k = ?", arrayOf(gid, channelKey.substringBefore('|'), channelKey.substringAfter('|')))
    }

    // ---- artwork found for programme titles ----

    fun art(title: String): NuvioCLiveArt? = readableDatabase.rawQuery("SELECT back, logo, txt, meta, at FROM art WHERE t = ?", arrayOf(title)).use { c ->
        if (!c.moveToFirst() || System.currentTimeMillis() - c.getLong(4) > 30 * 86_400_000L) null else NuvioCLiveArt(c.getString(0), c.getString(1), c.getString(2), c.getString(3))
    }

    fun putArt(title: String, a: NuvioCLiveArt) {
        writableDatabase.insertWithOnConflict("art", null, ContentValues().apply { put("t", title); put("back", a.backdrop); put("logo", a.logo); put("txt", a.text); put("meta", a.meta); put("at", System.currentTimeMillis()) }, SQLiteDatabase.CONFLICT_REPLACE)
    }
}

/** All blank = looked for, nothing found. */
data class NuvioCLiveArt(val backdrop: String = "", val logo: String = "", val text: String = "", val meta: String = "")
