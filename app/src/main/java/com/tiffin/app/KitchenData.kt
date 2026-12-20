package com.tiffin.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal data class Kitchen(
    val id: String,
    val name: String,
    val cuisine: String,
    val neighborhood: String,
    val price: Int,
    val vegetarian: Boolean,
    val rating: Double,
    val description: String,
    val deliveryWindow: String,
    val weeklyMenu: List<MenuDay>,
)

internal data class MenuDay(val day: String, val meal: String)

internal sealed interface KitchenListState {
    data object Loading : KitchenListState
    data object Empty : KitchenListState
    data object Error : KitchenListState
    data class Ready(val kitchens: List<Kitchen>) : KitchenListState
}

internal class KitchenRepository(private val context: Context) {
    fun load(): List<Kitchen> {
        val json = context.assets.open("kitchens.json").bufferedReader().use { reader ->
            JSONArray(reader.readText())
        }
        return json.objects().map { kitchen ->
            Kitchen(
                id = kitchen.getString("id"),
                name = kitchen.getString("name"),
                cuisine = kitchen.getString("cuisine"),
                neighborhood = kitchen.getString("neighborhood"),
                price = kitchen.getInt("price"),
                vegetarian = kitchen.getBoolean("vegetarian"),
                rating = kitchen.getDouble("rating"),
                description = kitchen.getString("description"),
                deliveryWindow = kitchen.getString("deliveryWindow"),
                weeklyMenu = kitchen.getJSONArray("weeklyMenu").objects().map { day ->
                    MenuDay(day.getString("day"), day.getString("meal"))
                },
            )
        }
    }
}

private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }
