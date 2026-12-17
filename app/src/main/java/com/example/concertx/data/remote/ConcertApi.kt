package com.example.concertx.data.remote

import android.content.Context
import android.util.Log
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

import com.example.concertx.data.model.Concert

private const val TAG = "ConcertApi"
private const val REQUEST_TAG = "fetch_concerts_request"
private const val GIST_URL =
    "https://gist.githubusercontent.com/axelkrnwn/" +
        "31139c9cfee4aca4acee3a36907a8c7e/raw/" +
        "f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"

class ConcertApi(context: Context) {

    private val requestQueue: RequestQueue = getRequestQueue(context)

    companion object {
        @Volatile
        private var sharedQueue: RequestQueue? = null

        private fun getRequestQueue(context: Context): RequestQueue {
            return sharedQueue ?: synchronized(this) {
                sharedQueue ?: Volley.newRequestQueue(context.applicationContext).also {
                    sharedQueue = it
                }
            }
        }
    }

    fun fetchConcerts(onSuccess: (List<Concert>) -> Unit, onError: (Exception) -> Unit) {
        val request = JsonArrayRequest(
            Request.Method.GET,
            GIST_URL,
            null,
            { response ->
                onSuccess(parseConcerts(response))
            },
            { volleyError ->
                onError(volleyError)
            },
        )
        request.tag = REQUEST_TAG
        requestQueue.add(request)
    }

    fun cancelAll() {
        requestQueue.cancelAll(REQUEST_TAG)
    }

    private fun parseConcerts(jsonArray: JSONArray): List<Concert> {
        val concerts = mutableListOf<Concert>()
        for (i in 0 until jsonArray.length()) {
            val jsonObject = jsonArray.optJSONObject(i) ?: continue
            val concert = parseConcert(jsonObject)
            if (concert != null) {
                concerts.add(concert)
            }
        }
        return concerts
    }

    private fun parseConcert(jsonObject: JSONObject): Concert? {
        return try {
            Concert(
                concertId = jsonObject.getInt("concertId"),
                title = jsonObject.getString("title"),
                artist = jsonObject.optString("artist", ""),
                venue = jsonObject.getString("venue"),
                city = jsonObject.getString("city"),
                latitude = jsonObject.getDouble("latitude"),
                longitude = jsonObject.getDouble("longitude"),
                date = jsonObject.getString("date"),
                price = jsonObject.getInt("price"),
                stock = jsonObject.getInt("stock"),
                image = jsonObject.getString("image"),
                description = jsonObject.optString("description", ""),
            )
        } catch (error: JSONException) {
            Log.w(TAG, "Skipped invalid concert item", error)
            null
        }
    }
}
