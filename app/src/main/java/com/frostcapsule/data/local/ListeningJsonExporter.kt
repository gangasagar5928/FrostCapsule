package com.frostcapsule.data.local

import com.frostcapsule.data.model.ListeningSessionEntity
import org.json.JSONArray
import org.json.JSONObject

object ListeningJsonExporter {

    fun toJson(sessions: List<ListeningSessionEntity>, exportedAtIso: String): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAt", exportedAtIso)
        root.put("sessionCount", sessions.size)

        val array = JSONArray()
        for (s in sessions) {
            val item = JSONObject()
            item.put("clientSessionUuid", s.clientSessionUuid)
            item.put("trackTitle", s.trackTitle)
            item.put("artistName", s.artistName)
            item.put("albumName", s.albumName)
            item.put("packageName", s.packageName)
            item.put("sourceType", s.sourceType.name)
            item.put("startedAtEpochMs", s.startedAtEpochMs)
            item.put("endedAtEpochMs", s.endedAtEpochMs)
            item.put("listenedMs", s.listenedMs)
            item.put("trackDurationMs", s.trackDurationMs)
            item.put("countedAsPlay", s.countedAsPlay)
            item.put("dayKey", s.dayKey)
            item.put("hourOfDay", s.hourOfDay)
            array.put(item)
        }
        root.put("sessions", array)
        return root.toString(2)
    }
}
