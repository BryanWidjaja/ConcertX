package com.example.concertx.data.remote

import android.content.Context
import android.util.Log
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import com.example.concertx.data.model.Concert
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class ConcertApi(context: Context) {

    private val requestQueue: RequestQueue = getRequestQueue(context)

    companion object {
        private const val TAG = "ConcertApi"

        @Volatile
        private var sharedQueue: RequestQueue? = null

        private fun getRequestQueue(context: Context): RequestQueue {
            return sharedQueue ?: synchronized(this) {
                sharedQueue ?: Volley.newRequestQueue(context.applicationContext).also {
                    sharedQueue = it
                }
            }
        }

        const val GIST_URL =
            "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
        const val REQUEST_TAG = "fetch_concerts_request"
        const val TIMEOUT_MS = 10_000
        const val MAX_RETRIES = 1
    }

    fun fetchConcerts(
        onSuccess: (List<Concert>) -> Unit,
        onError: (Exception) -> Unit,
    ) {
        val request = JsonArrayRequest(
            Request.Method.GET,
            GIST_URL,
            null,
            { response: JSONArray ->
                val concerts = parseConcerts(response)
                onSuccess(concerts)
            },
            { volleyError ->
                onError(volleyError)
            },
        ).apply {
            tag = REQUEST_TAG
            retryPolicy = DefaultRetryPolicy(
                TIMEOUT_MS,
                MAX_RETRIES,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT,
            )
        }

        requestQueue.add(request)
    }

    fun cancelAll() {
        requestQueue.cancelAll(REQUEST_TAG)
    }

    private fun parseConcerts(jsonArray: JSONArray): List<Concert> {
        val concerts = mutableListOf<Concert>()
        for (i in 0 until jsonArray.length()) {
            val jsonObject = jsonArray.optJSONObject(i) ?: continue
            val concert = parseItem(jsonObject)
            if (concert != null) {
                concerts.add(concert)
            }
        }
        return concerts
    }

    private fun parseItem(jsonObject: JSONObject): Concert? {
        return try {
            val concertId = jsonObject.getInt("concertId")
            val title = jsonObject.getString("title")
            val artist = jsonObject.optString("artist", "")
            val venue = jsonObject.getString("venue")
            val city = jsonObject.getString("city")
            val latitude = jsonObject.getDouble("latitude")
            val longitude = jsonObject.getDouble("longitude")
            val date = jsonObject.getString("date")
            val price = jsonObject.getInt("price")
            val stock = jsonObject.getInt("stock")
            val image = jsonObject.getString("image")
            val description = jsonObject.optString("description", "")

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
                description = description,
            )
        } catch (error: JSONException) {
            Log.w(TAG, "Skipped concert item", error)
            null
        }
    }
}
