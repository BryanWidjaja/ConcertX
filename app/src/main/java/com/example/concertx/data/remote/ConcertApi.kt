package com.example.concertx.data.remote

import android.content.Context
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import com.example.concertx.data.model.Concert
import org.json.JSONArray
import org.json.JSONObject

class ConcertApi(context: Context) {

    private val requestQueue: RequestQueue = Volley.newRequestQueue(context.applicationContext)

    companion object {
        const val GIST_URL =
            "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
        const val REQUEST_TAG = "fetch_concerts_request"
        const val TIMEOUT_MS = 10_000
        const val MAX_RETRIES = 1
    }

    fun fetchConcerts(
        onSuccess: (List<Concert>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val request = JsonArrayRequest(
            Request.Method.GET,
            GIST_URL,
            null,
            { response: JSONArray ->
                try {
                    val list = parseConcerts(response)
                    onSuccess(list)
                } catch (e: Exception) {
                    onError(e)
                }
            },
            { volleyError ->
                onError(volleyError)
            }
        ).apply {
            tag = REQUEST_TAG
            retryPolicy = DefaultRetryPolicy(
                TIMEOUT_MS,
                MAX_RETRIES,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
            )
        }

        requestQueue.add(request)
    }

    fun cancelAll() {
        requestQueue.cancelAll(REQUEST_TAG)
    }

    private fun parseConcerts(array: JSONArray): List<Concert> {
        val list = mutableListOf<Concert>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val concert = parseItem(obj)
            if (concert != null) {
                list.add(concert)
            }
        }
        return list
    }

    private fun parseItem(obj: JSONObject): Concert? {
        return try {
            val concertId = obj.getInt("concertId")
            val title = obj.getString("title")
            val artist = obj.optString("artist", "")
            val venue = obj.getString("venue")
            val city = obj.getString("city")
            val latitude = obj.getDouble("latitude")
            val longitude = obj.getDouble("longitude")
            val date = obj.getString("date")
            val price = obj.getInt("price")
            val stock = obj.getInt("stock")
            val image = obj.getString("image")
            val description = obj.optString("description", "")

            Concert(
                concertId = concertId,
                title = title,
                artist = artist,
                venue = venue,
                city = city,
                latitude = latitude,
                longitude = longitude,
                date = date,
                price = price,
                stock = stock,
                image = image,
                description = description
            )
        } catch (e: Exception) {
            null
        }
    }
}
